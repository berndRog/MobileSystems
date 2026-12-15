@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package de.rogallab.mobile.ui.people.create_detail

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.usecases.PersonUcCreate
import de.rogallab.mobile.domain.usecases.PersonUcUpdate
import de.rogallab.mobile.shared.domain.images.IImageEditDelegate
import de.rogallab.mobile.shared.domain.images.ImageChange
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakeImageEdit
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PersonEditorIntentMatrixTest(
   private val context: ModeContext,
   private val action: IntentCase,
   private val outcome: Outcome,
) {
   @get:Rule val dispatcherRule = MainDispatcherRule()

   @Test
   fun dispatchesIntent() = runTest(dispatcherRule.testDispatcher) {
      val editor = EditorFixture(this)
      try {
         enterContext(editor)
         val before = editor.observe()
         assertContext(before.state.mode)
         val intent = action.intent()
         val expected = expectedAfter(before, intent)

         editor.viewModel.onIntent(intent)
         assertEquals(expected.state.mode, editor.viewModel.stateFlow.value.mode)
         runCurrent()
         assertEquals(expected, editor.observe())
         editor.finishOperations()
      }
      finally {
         editor.clear()
      }
   }

   private fun enterContext(editor: EditorFixture) {
      editor.read = {
         when (context) {
            ModeContext.LOADING, ModeContext.CLOSING_LOADING ->
               editor.pendingRead.await()
            ModeContext.FAILED, ModeContext.CLOSING_FAILED ->
               Result.failure(IllegalStateException("offline"))
            ModeContext.NOT_FOUND, ModeContext.CLOSING_NOT_FOUND ->
               Result.success(null)
            else -> Result.success(existingPerson)
         }
      }
      editor.open()
      // A retry must issue a new read and remain observable in Loading.
      editor.read = { editor.pendingRead.await() }
      when (context) {
         ModeContext.EDITING_IMAGE ->
            editor.viewModel.onIntent(IntentCase.GALLERY.intent())
         ModeContext.SAVING -> editor.viewModel.onIntent(PersonIntent.Save)
         ModeContext.CLOSING_LOADING,
         ModeContext.CLOSING_FAILED,
         ModeContext.CLOSING_NOT_FOUND,
         ModeContext.CLOSING_READY_CANCEL ->
            editor.viewModel.onIntent(PersonIntent.Cancel)
         ModeContext.CLOSING_READY_SAVE -> {
            editor.viewModel.onIntent(PersonIntent.Save)
            editor.pendingWrite.complete(Result.success(Unit))
         }
         else -> Unit
      }
      editor.settle()
   }

   private fun assertContext(mode: EditorMode) {
      val closingFrom = (mode as? EditorMode.Closing)?.from
      when (context) {
         ModeContext.LOADING -> assertEquals(EditorMode.Loading, mode)
         ModeContext.FAILED -> assertTrue(mode is EditorMode.LoadFailed &&
            mode.failure is PersonLoadFailure.Failed)
         ModeContext.NOT_FOUND -> assertTrue(mode is EditorMode.LoadFailed &&
            mode.failure is PersonLoadFailure.NotFound)
         ModeContext.READY -> assertEquals(EditorMode.Ready, mode)
         ModeContext.EDITING_IMAGE -> assertEquals(EditorMode.EditingImage, mode)
         ModeContext.SAVING -> assertEquals(EditorMode.Saving, mode)
         ModeContext.CLOSING_LOADING ->
            assertEquals(EditorMode.Closing(EditorMode.Loading), mode)
         ModeContext.CLOSING_FAILED -> assertTrue(closingFrom is EditorMode.LoadFailed &&
            closingFrom.failure is PersonLoadFailure.Failed)
         ModeContext.CLOSING_NOT_FOUND -> assertTrue(closingFrom is EditorMode.LoadFailed &&
            closingFrom.failure is PersonLoadFailure.NotFound)
         ModeContext.CLOSING_READY_CANCEL, ModeContext.CLOSING_READY_SAVE ->
            assertEquals(EditorMode.Closing(EditorMode.Ready), mode)
      }
   }

   private fun expectedAfter(
      before: Observation,
      intent: PersonIntent,
   ): Observation = when (outcome) {
      Outcome.IGNORE -> before
      Outcome.TEXT -> {
         val form = before.state.form
         val updated = when (intent) {
            is PersonIntent.FirstNameChange -> form.copy(firstName = intent.firstName)
            is PersonIntent.LastNameChange -> form.copy(lastName = intent.lastName)
            is PersonIntent.EmailChange -> form.copy(email = intent.email)
            is PersonIntent.PhoneChange -> form.copy(phone = intent.phone)
            else -> error("Expected a text intent")
         }
         before.copy(state = before.state.copy(form = updated))
      }
      Outcome.GALLERY -> before.startImageOperation(
         ImageCall.Gallery(listOf((intent as PersonIntent.GalleryImageSelected).sourceUri)),
      )
      Outcome.ACCEPT -> before.startImageOperation(
         ImageCall.Accept((intent as PersonIntent.CameraImageTaken).imagePath),
      )
      Outcome.REMOVE -> before.startImageOperation(
         ImageCall.Remove(checkNotNull((intent as PersonIntent.RemoveImage).imagePath)),
      )
      Outcome.REJECT -> before.copy(
         images = before.images + ImageCall.Reject((intent as PersonIntent.CameraImageTaken).imagePath),
      )
      Outcome.ERROR -> before.copy(
         effects = before.effects + PersonEffect.ShowError((intent as PersonIntent.ImageFailed).message),
      )
      Outcome.RETRY -> before.copy(
         state = before.state.copy(mode = EditorMode.Loading),
         reads = before.reads + existingPerson.id,
      )
      Outcome.SAVE -> before.copy(
         state = before.state.copy(mode = EditorMode.Saving),
         writes = before.writes + existingPerson,
      )
      Outcome.CANCEL -> {
         val from = before.state.mode as EditorMode.Closable
         val closing = before.copy(state = before.state.copy(mode = EditorMode.Closing(from)))
         if (from == EditorMode.Ready) closing.copy(discards = before.discards + 1)
         else closing.copy(effects = before.effects + PersonEffect.NavigateBack(BackReason.Cancel))
      }
   }

   enum class ModeContext {
      LOADING, FAILED, NOT_FOUND, READY, EDITING_IMAGE, SAVING,
      CLOSING_LOADING, CLOSING_FAILED, CLOSING_NOT_FOUND,
      CLOSING_READY_CANCEL, CLOSING_READY_SAVE,
   }

   enum class IntentCase {
      FIRST_NAME, LAST_NAME, EMAIL, PHONE, GALLERY, CAMERA,
      REMOVE, IMAGE_FAILED, RETRY, SAVE, CANCEL;

      fun intent(): PersonIntent = when (this) {
         FIRST_NAME -> PersonIntent.FirstNameChange(" Grace ")
         LAST_NAME -> PersonIntent.LastNameChange(" Hopper ")
         EMAIL -> PersonIntent.EmailChange(" grace@example.test ")
         PHONE -> PersonIntent.PhoneChange(" +123 ")
         GALLERY -> PersonIntent.GalleryImageSelected(Uri.parse("content://tests/image"))
         CAMERA -> PersonIntent.CameraImageTaken(replacement)
         REMOVE -> PersonIntent.RemoveImage(original)
         IMAGE_FAILED -> PersonIntent.ImageFailed("Picker failed")
         RETRY -> PersonIntent.RetryLoad
         SAVE -> PersonIntent.Save
         CANCEL -> PersonIntent.Cancel
      }
   }

   enum class Outcome {
      IGNORE, TEXT, GALLERY, ACCEPT, REMOVE, REJECT, ERROR, RETRY, SAVE, CANCEL,
   }

   companion object {
      // The rows are the acceptance table, independent of production guards.
      @JvmStatic
      @ParameterizedRobolectricTestRunner.Parameters(name = "{0} / {1}")
      fun cases(): List<Array<Any>> {
         val n = Outcome.IGNORE
         val t = Outcome.TEXT
         val g = Outcome.GALLERY
         val a = Outcome.ACCEPT
         val x = Outcome.REMOVE
         val r = Outcome.REJECT
         val e = Outcome.ERROR
         val retry = Outcome.RETRY
         val s = Outcome.SAVE
         val c = Outcome.CANCEL

         val rules = linkedMapOf(
            ModeContext.LOADING              to listOf(n, n, n, n, n, r, n, e, n,     n, c),
            ModeContext.FAILED               to listOf(n, n, n, n, n, r, n, e, retry, n, c),
            ModeContext.NOT_FOUND            to listOf(n, n, n, n, n, r, n, e, n,     n, c),
            ModeContext.READY                to listOf(t, t, t, t, g, a, x, e, n,     s, c),
            ModeContext.EDITING_IMAGE        to listOf(t, t, t, t, n, r, n, e, n,     n, n),
            ModeContext.SAVING               to listOf(n, n, n, n, n, r, n, e, n,     n, n),
            ModeContext.CLOSING_LOADING      to listOf(n, n, n, n, n, r, n, n, n,     n, n),
            ModeContext.CLOSING_FAILED       to listOf(n, n, n, n, n, r, n, n, n,     n, n),
            ModeContext.CLOSING_NOT_FOUND    to listOf(n, n, n, n, n, r, n, n, n,     n, n),
            ModeContext.CLOSING_READY_CANCEL to listOf(n, n, n, n, n, r, n, n, n,     n, n),
            ModeContext.CLOSING_READY_SAVE   to listOf(n, n, n, n, n, r, n, n, n,     n, n),
         )
         check(rules.keys == ModeContext.entries.toSet())
         return rules.flatMap { (context, row) ->
            check(row.size == IntentCase.entries.size)
            IntentCase.entries.mapIndexed { index, intent ->
               arrayOf<Any>(context, intent, row[index])
            }
         }
      }
   }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PersonEditorModeTransitionTest {
   @get:Rule val dispatcherRule = MainDispatcherRule()

   @Test
   fun successfulSaveRemainsClosingAfterFinallyAndSendsOneCompletion() =
      runTest(dispatcherRule.testDispatcher) {
         val editor = EditorFixture(this)
         try {
            editor.open()
            editor.viewModel.onIntent(PersonIntent.Save)
            assertEquals(EditorMode.Saving, editor.viewModel.stateFlow.value.mode)
            editor.pendingWrite.complete(Result.success(Unit))
            runCurrent()

            val saved = editor.observe()
            assertEquals(EditorMode.Closing(EditorMode.Ready), saved.state.mode)
            assertTrue(saved.effects[0] is PersonEffect.ShowMessage)
            assertEquals(listOf(PersonEffect.NavigateBack(BackReason.Save)), saved.effects.drop(1))
            editor.viewModel.onIntent(PersonIntent.Save)
            editor.viewModel.onIntent(PersonIntent.Cancel)
            runCurrent()
            assertEquals(saved, editor.observe())
         }
         finally {
            editor.clear()
         }
      }

   @Test
   fun failedOrCancelledSaveReturnsToReady() = runTest(dispatcherRule.testDispatcher) {
      for (failure in listOf(IllegalStateException("write failed"), CancellationException())) {
         val editor = EditorFixture(this)
         try {
            editor.open()
            editor.viewModel.onIntent(PersonIntent.Save)
            assertEquals(EditorMode.Saving, editor.viewModel.stateFlow.value.mode)
            editor.pendingWrite.complete(Result.failure(failure))
            runCurrent()

            val result = editor.observe()
            assertEquals(EditorMode.Ready, result.state.mode)
            assertEquals(listOf(existingPerson), result.writes)
            if (failure is CancellationException) assertTrue(result.effects.isEmpty())
            else assertTrue(result.effects.single() is PersonEffect.ShowError)
         }
         finally {
            editor.clear()
         }
      }
   }

   @Test
   fun editingImageFinishesInReadyAfterSuccessFailureOrCancellation() =
      runTest(dispatcherRule.testDispatcher) {
         val outcomes = listOf(
            Result.success(ImageChange(paths = listOf(replacement))),
            Result.failure(IllegalStateException("import failed")),
            Result.failure(CancellationException()),
         )
         for (outcome in outcomes) {
            val editor = EditorFixture(this)
            try {
               editor.open()
               editor.viewModel.onIntent(PersonEditorIntentMatrixTest.IntentCase.GALLERY.intent())
               assertEquals(EditorMode.EditingImage, editor.viewModel.stateFlow.value.mode)
               editor.pendingImage.complete(outcome)
               runCurrent()

               val result = editor.observe()
               assertEquals(EditorMode.Ready, result.state.mode)
               assertEquals(if (outcome.isSuccess) replacement else original, result.state.form.imagePath)
               val failure = outcome.exceptionOrNull()
               if (failure != null && failure !is CancellationException) {
                  assertTrue(result.effects.single() is PersonEffect.ShowError)
               }
               else assertTrue(result.effects.isEmpty())
            }
            finally {
               editor.clear()
            }
         }
      }

   @Test
   fun newPersonDiscardsAnInitializedEmptySessionAndRecoversAfterFailure() =
      runTest(dispatcherRule.testDispatcher) {
         val editor = EditorFixture(this)
         try {
            editor.open(id = null)
            val ready = editor.observe()
            assertTrue(ready.state.isNew)
            assertEquals(listOf(emptyList<String>()), ready.starts)
            editor.viewModel.onIntent(PersonIntent.Cancel)
            assertEquals(EditorMode.Closing(EditorMode.Ready), editor.viewModel.stateFlow.value.mode)
            editor.pendingDiscard.complete(Result.failure(IllegalStateException("discard failed")))
            runCurrent()

            val failed = editor.observe()
            assertEquals(ready.state, failed.state)
            assertEquals(1, failed.discards)
            assertTrue(failed.effects.single() is PersonEffect.ShowError)
         }
         finally {
            editor.clear()
         }
      }
}

private const val original = "/images/original.jpg"
private const val replacement = "/images/new.jpg"
private val existingPerson = Person(
   id = "p1",
   firstName = "Ada",
   lastName = "Lovelace",
   email = null,
   phone = null,
   imagePath = original,
)

private sealed interface ImageCall {
   data class Gallery(val uris: List<Uri>) : ImageCall
   data class Accept(val path: String) : ImageCall
   data class Reject(val path: String) : ImageCall
   data class Remove(val path: String) : ImageCall
}

private data class Observation(
   val state: PersonUiState,
   val starts: List<List<String>>,
   val reads: List<String>,
   val writes: List<Person>,
   val images: List<ImageCall>,
   val discards: Int,
   val effects: List<PersonEffect>,
) {
   fun startImageOperation(call: ImageCall): Observation = copy(
      state = state.copy(mode = EditorMode.EditingImage),
      images = images + call,
   )
}

private class EditorFixture(private val scope: TestScope) {
   private val store = ViewModelStore()
   private val session = FakeImageEdit()
   private val starts = mutableListOf<List<String>>()
   private val reads = mutableListOf<String>()
   private val writes = mutableListOf<Person>()
   private val images = mutableListOf<ImageCall>()
   private val effects = mutableListOf<PersonEffect>()
   private var discards = 0

   val pendingRead = CompletableDeferred<Result<Person?>>()
   val pendingWrite = CompletableDeferred<Result<Unit>>()
   val pendingImage = CompletableDeferred<Result<ImageChange>>()
   val pendingDiscard = CompletableDeferred<Result<Unit>>()
   var read: suspend () -> Result<Person?> = { Result.success(existingPerson) }
   lateinit var viewModel: PersonViewModel
      private set

   private val repository = object : IPersonRepository by FakePersonRepository() {
      override suspend fun findById(id: String): Result<Person?> {
         reads += id
         return read()
      }

      override suspend fun update(person: Person): Result<Unit> {
         writes += person
         return pendingWrite.await()
      }
   }
   private val delegate = object : IImageEditDelegate {
      override fun start(originalPaths: List<String>) {
         starts += originalPaths
         session.start(originalPaths)
      }

      override suspend fun importGallery(uris: List<Uri>): Result<ImageChange> {
         images += ImageCall.Gallery(uris)
         return pendingImage.await()
      }

      override suspend fun acceptCamera(path: String): Result<ImageChange> {
         images += ImageCall.Accept(path)
         return pendingImage.await()
      }

      override suspend fun rejectCamera(path: String): Result<Unit> {
         images += ImageCall.Reject(path)
         return Result.success(Unit)
      }

      override suspend fun remove(path: String): Result<ImageChange> {
         images += ImageCall.Remove(path)
         return pendingImage.await()
      }

      override suspend fun discard(): Result<Unit> {
         discards++
         return pendingDiscard.await()
      }
   }

   fun open(id: String? = existingPerson.id) {
      viewModel = PersonViewModel(
         personId = id,
         _repository = repository,
         _stringProvider = FakeStringProvider(),
         _validator = PersonValidator(ApplicationProvider.getApplicationContext()),
         _images = delegate,
         _personUcCreate = PersonUcCreate(repository, session),
         _personUcUpdate = PersonUcUpdate(repository, session),
         _effectDelegate = EffectDelegate(),
         _timing = AppTiming(delayRead = 0, delayWrite = 0),
      ).also { store.put("person", it) }
      scope.backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
         viewModel.effects.collect { effects += it }
      }
      settle()
   }

   fun observe(): Observation = Observation(
      state = viewModel.stateFlow.value,
      starts = starts.toList(),
      reads = reads.toList(),
      writes = writes.toList(),
      images = images.toList(),
      discards = discards,
      effects = effects.toList(),
   )

   fun settle() {
      scope.runCurrent()
   }

   fun finishOperations() {
      pendingRead.complete(Result.success(existingPerson))
      pendingWrite.complete(Result.success(Unit))
      pendingImage.complete(Result.success(ImageChange()))
      pendingDiscard.complete(Result.success(Unit))
      settle()
   }

   fun clear() {
      store.clear()
      finishOperations()
   }
}
