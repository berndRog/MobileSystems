package de.rogallab.mobile.ui.navigation

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelStore
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.usecases.PersonUcCreate
import de.rogallab.mobile.domain.usecases.PersonUcUpdate
import de.rogallab.mobile.shared.R as SharedR
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageEditDelegate
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.images.ImageSelectionMode
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.images.ImageEdit
import de.rogallab.mobile.shared.ui.images.ImageEditDelegate
import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavDisplay
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavigationState
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavigator
import de.rogallab.mobile.shared.ui.navigation.single.rememberSingleNavigationState
import de.rogallab.mobile.ui.people.create_detail.BackReason
import de.rogallab.mobile.ui.people.create_detail.EditorMode
import de.rogallab.mobile.ui.people.create_detail.PersonIntent
import de.rogallab.mobile.ui.people.create_detail.PersonLoadFailure
import de.rogallab.mobile.ui.people.create_detail.PersonValidator
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.create_detail.comp.PersonAdapter
import de.rogallab.mobile.ui.theme.AppTheme
import kotlinx.coroutines.CompletableDeferred
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class PersonEditorClosingTest {
   @get:Rule val compose = createComposeRule()

   private val context = ApplicationProvider.getApplicationContext<Context>()
   private val store = ViewModelStore()
   private val person = Person(
      id = "person-closing",
      firstName = "Ada",
      lastName = "Lovelace",
      imagePath = "/test/original.jpg",
   )
   private val key = PersonKey(personId = person.id)
   private val loadResult = CompletableDeferred<Result<Person?>>()
   private val discardGate = CompletableDeferred<Unit>()
   private val discardStarted = CompletableDeferred<Unit>()
   private val completions = mutableListOf<BackReason>()
   private lateinit var editor: PersonViewModel
   private lateinit var navigationState: SingleNavigationState
   private var discards = 0
   private var fallbackBacks = 0
   private var pops = 0

   @After
   fun tearDown() {
      compose.runOnIdle {
         store.clear()
         discardGate.complete(Unit)
         loadResult.complete(Result.success(person))
      }
   }

   @Test
   fun systemBackDuringDiscardKeepsEditorUntilExactlyOnePop() {
      loadResult.complete(Result.success(person))
      compose.setContent { AppTheme { NavigationHost() } }
      compose.onNodeWithText("Open editor").performClick()
      compose.onNodeWithText(text(R.string.action_cancel)).performScrollTo().performClick()
      compose.waitUntil(timeoutMillis = 5_000) { discardStarted.isCompleted }

      compose.runOnIdle {
         assertEquals(EditorMode.Closing(EditorMode.Ready), editor.stateFlow.value.mode)
         assertEquals(listOf(PeopleKey, key), navigationState.backStack.toList())
         assertEquals(1, discards)
         assertTrue(completions.isEmpty())
      }
      assertClosingForm()

      // Espresso dispatches an actual Back key into the navigation host.
      Espresso.pressBack()
      compose.waitForIdle()
      compose.onNodeWithText(person.firstName).assertIsDisplayed()
      compose.runOnIdle {
         assertEquals(EditorMode.Closing(EditorMode.Ready), editor.stateFlow.value.mode)
         assertEquals(listOf(PeopleKey, key), navigationState.backStack.toList())
         assertEquals(1, discards)
         assertEquals(0, fallbackBacks)
         assertEquals(0, pops)
         assertTrue(completions.isEmpty())
         discardGate.complete(Unit)
      }

      compose.waitUntil(timeoutMillis = 5_000) {
         compose.onAllNodes(hasText("Open editor")).fetchSemanticsNodes().size == 1
      }
      compose.onNodeWithText("Open editor").assertIsDisplayed()
      compose.onNodeWithText(person.firstName).assertDoesNotExist()
      compose.runOnIdle {
         assertEquals(listOf(PeopleKey), navigationState.backStack.toList())
         assertEquals(listOf(BackReason.Cancel), completions)
         assertEquals(1, pops)
         assertEquals(1, discards)
         assertEquals(0, fallbackBacks)
      }
   }

   @Test
   fun closingFromLoadingKeepsProgressAndIgnoresLateRead() {
      showEditor()
      val progress = compose.onNode(
         hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate),
      )
      progress.assertIsDisplayed()
      compose.runOnIdle {
         assertEquals(EditorMode.Loading, editor.stateFlow.value.mode)
         editor.onIntent(PersonIntent.Cancel)
      }
      progress.assertIsDisplayed()
      compose.onNodeWithContentDescription(text(R.string.action_save)).assertIsNotEnabled()

      compose.runOnIdle { loadResult.complete(Result.success(person)) }
      compose.waitForIdle()
      progress.assertIsDisplayed()
      compose.onNodeWithText(person.firstName).assertDoesNotExist()
      compose.runOnIdle {
         assertEquals(EditorMode.Closing(EditorMode.Loading), editor.stateFlow.value.mode)
         assertEquals(listOf(BackReason.Cancel), completions)
         assertEquals(0, discards)
      }
   }

   @Test
   fun closingFromFailedKeepsTheErrorAndDisablesRetry() {
      loadResult.complete(Result.failure(IllegalStateException("read failed")))
      assertClosingFailure(
         messageId = R.string.error_person_load,
         buttonId = R.string.action_retry,
      ) { it is PersonLoadFailure.Failed }
   }

   @Test
   fun closingFromNotFoundKeepsTheErrorAndDisablesBackButtons() {
      loadResult.complete(Result.success(null))
      assertClosingFailure(
         messageId = R.string.error_person_not_found,
         buttonId = R.string.action_back,
      ) { it is PersonLoadFailure.NotFound }
   }

   private fun assertClosingFailure(
      messageId: Int,
      buttonId: Int,
      expectedFailure: (PersonLoadFailure) -> Boolean,
   ) {
      showEditor()
      compose.onNodeWithText(text(messageId)).assertIsDisplayed()
      compose.onNodeWithText(text(buttonId)).assertIsEnabled()
      lateinit var failed: EditorMode.LoadFailed
      compose.runOnIdle {
         failed = editor.stateFlow.value.mode as EditorMode.LoadFailed
         assertTrue(expectedFailure(failed.failure))
         editor.onIntent(PersonIntent.Cancel)
      }
      compose.onNodeWithText(text(messageId)).assertIsDisplayed()
      compose.onNodeWithText(text(buttonId)).assertIsNotEnabled()
      compose.onNodeWithContentDescription(text(R.string.action_back)).assertIsNotEnabled()
      compose.runOnIdle {
         assertEquals(EditorMode.Closing(failed), editor.stateFlow.value.mode)
         assertEquals(failed.failure, editor.stateFlow.value.loadFailure)
         assertEquals(listOf(BackReason.Cancel), completions)
         assertEquals(0, discards)
      }
   }

   private fun assertClosingForm() {
      compose.onNodeWithContentDescription(text(R.string.action_save)).assertIsNotEnabled()
      for (id in listOf(
         R.string.action_save, R.string.action_cancel, SharedR.string.action_select_photo,
         SharedR.string.action_take_photo, SharedR.string.action_remove_photo,
      )) {
         compose.onNodeWithText(text(id)).assertIsNotEnabled()
      }
      compose.onNode(hasSetTextAction() and hasText(person.firstName))
         .performScrollTo().assertIsDisplayed().assertIsEnabled()
   }

   private fun showEditor() {
      compose.setContent {
         AppTheme {
            val viewModel = remember { createEditor() }
            Editor(
               viewModel = viewModel,
               hostState = remember { SnackbarHostState() },
               active = true,
               onNavigateBack = { completions += it },
            )
         }
      }
   }

   @Composable
   private fun NavigationHost() {
      val state = rememberSingleNavigationState(startKey = PeopleKey)
      val navigator = remember(state) { SingleNavigator(state) }
      val hostState = remember { SnackbarHostState() }
      navigationState = state
      SingleNavDisplay(
         navState = state,
         onSystemBack = {
            fallbackBacks++
            navigator.onSystemBack()
         },
         animationDuration = 0,
         entryProvider = entryProvider<NavKey> {
            entry<PeopleKey> { from ->
               Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  Button(onClick = { navigator.navigateTo(from, key) }) { Text("Open editor") }
               }
            }
            entry<PersonKey> { from ->
               val viewModel = remember(from) { createEditor() }
               Editor(
                  viewModel = viewModel,
                  hostState = hostState,
                  active = state.isActive(from),
                  onNavigateBack = { reason ->
                     completions += reason
                     if (navigator.navigateBack(from, PopReason.CANCEL)) pops++
                  },
               )
            }
         },
      )
   }

   @Composable
   private fun Editor(
      viewModel: PersonViewModel,
      hostState: SnackbarHostState,
      active: Boolean,
      onNavigateBack: (BackReason) -> Unit,
   ) {
      PersonAdapter(
         viewModel = viewModel,
         snackbarHostState = hostState,
         isActiveDestination = active,
         onMessage = {},
         onError = {},
         onNavigateBack = onNavigateBack,
      )
   }

   private fun createEditor(): PersonViewModel {
      val repo = object : IPersonRepository {
         override suspend fun findById(id: String): Result<Person?> = loadResult.await()
         override suspend fun create(person: Person): Result<Unit> = error("Unexpected create")
         override suspend fun update(person: Person): Result<Unit> = error("Unexpected update")
         override suspend fun remove(person: Person): Result<Unit> = error("Unexpected delete")
      }
      val storage = GlobalContext.get().get<IImageFileStorage>()
      val session = ImageEdit(storage)
      val delegate = ImageEditDelegate(session, storage, ImageSelectionMode.REPLACE, 1)
      val gated = object : IImageEditDelegate by delegate {
         override suspend fun discard(): Result<Unit> {
            discards++
            discardStarted.complete(Unit)
            discardGate.await()
            return delegate.discard()
         }
      }
      val strings = object : IStringProvider {
         override fun getString(
            resId: Int,
            vararg args: Any,
         ): String = context.getString(resId, *args)
      }
      return PersonViewModel(
         personId = person.id,
         _repository = repo,
         _stringProvider = strings,
         _validator = PersonValidator(context),
         _images = gated,
         _personUcCreate = PersonUcCreate(repo, session),
         _personUcUpdate = PersonUcUpdate(repo, session),
         _effectDelegate = EffectDelegate(),
         _timing = AppTiming(delayRead = 0, delayWrite = 0),
      ).also {
         editor = it
         store.put("person", it)
      }
   }

   private fun text(id: Int): String = context.getString(id)
}
