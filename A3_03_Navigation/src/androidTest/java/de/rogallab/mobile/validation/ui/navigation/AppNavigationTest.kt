package de.rogallab.mobile.validation.ui.navigation

import de.rogallab.mobile.di.appModule

import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performSemanticsAction
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.platform.app.InstrumentationRegistry
import de.rogallab.mobile.di.peopleEffectQualifier
import de.rogallab.mobile.di.personEffectQualifier
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.people.create_update.PersonEffect
import de.rogallab.mobile.ui.people.list.PeopleEffect
import kotlinx.coroutines.runBlocking
import org.junit.rules.TestName
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.onNodeWithContentDescription
import kotlinx.coroutines.CompletableDeferred
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.ui.navigation.comp.AppNavigation
import de.rogallab.mobile.ui.theme.AppTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.loadKoinModules
import org.koin.core.context.unloadKoinModules
import org.koin.dsl.module

@RunWith(AndroidJUnit4::class)
class AppNavigationTest {
   @get:Rule val compose = createComposeRule()
   @get:Rule val testName = TestName()
   private lateinit var _rootView: View
   private val _peopleEffects = EffectDelegate<PeopleEffect>()
   private val _personEffects = mutableListOf<EffectDelegate<PersonEffect>>()

   private val _context = ApplicationProvider.getApplicationContext<android.content.Context>()
   private val _repository = RecordingRepository()
   private val _testModule = module {
      single<IPersonRepository> { _repository }
      single { AppTiming(delayRead = 10L, delayWrite = 10L,
         animationDuration = if (testName.methodName.contains("Transitions")) 600 else 10) }
      factory<EffectDelegate<PeopleEffect>>(peopleEffectQualifier) { _peopleEffects }
      factory<EffectDelegate<PersonEffect>>(personEffectQualifier) {
         EffectDelegate<PersonEffect>().also { _personEffects += it }
      }
   }

   @org.junit.Before fun setUp() {
      // Override the repository and demonstration timing before creating the UI.
      loadKoinModules(_testModule)
      compose.setContent {
         _rootView = LocalView.current
         // Keep timeout tests independent of the device's recommended accessibility duration.
         CompositionLocalProvider(LocalAccessibilityManager provides null) {
            AppTheme { AppNavigation() }
         }
      }
      awaitList()
   }

   @org.junit.After fun tearDown() {
      unloadKoinModules(_testModule)
      loadKoinModules(appModule())
   }

   @Test fun successfulSaveReturnsToListAndSnackbarSurvivesDestinationChange() {
      openCreate()
      compose.onNodeWithText(_context.getString(R.string.firstname)).performTextInput("Ada")
      compose.onNodeWithText(_context.getString(R.string.lastname)).performTextInput("Lovelace")
      // Keep the IME open: the form must scroll its actions into the remaining viewport.
      compose.onNodeWithText(_context.getString(R.string.action_save), useUnmergedTree = true).performScrollTo().performClick()

      val message = _context.getString(R.string.message_person_saved, "Ada Lovelace")
      compose.waitUntil(15_000) {
         compose.onAllNodesWithText(_context.getString(R.string.people_list)).fetchSemanticsNodes().isNotEmpty() &&
            compose.onAllNodesWithText(message).fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithText(_context.getString(R.string.people_list)).assertIsDisplayed()
      compose.onNodeWithText(message).assertIsDisplayed()
      compose.onNodeWithText("Ada Lovelace").assertIsDisplayed()
      assertSnackbarAboveListFab(message)
      compose.runOnIdle { assertEquals("Ada Lovelace", _repository.created.single().fullName) }
   }

   @Test fun failedSaveKeepsTheEditorAndRetryCanSave() {
      val gate = CompletableDeferred<Result<Unit>>()
      compose.runOnIdle { _repository.createGate = gate }
      openCreate()
      compose.onNodeWithText(_context.getString(R.string.firstname)).performTextInput("Ada")
      compose.onNodeWithText(_context.getString(R.string.lastname)).performTextInput("Lovelace")
      Espresso.closeSoftKeyboard()
      compose.onNodeWithText(_context.getString(R.string.action_save), useUnmergedTree = true)
         .performScrollTo().performClick()
      compose.waitUntil(15_000) { _repository.createStarted }
      compose.runOnIdle { gate.complete(Result.failure(IllegalStateException("Controlled save failure"))) }
      val message = _context.getString(R.string.error_person_save)
      awaitMessage(message)
      compose.onNodeWithText(_context.getString(R.string.person_create)).assertIsDisplayed()
      compose.onNodeWithText("Ada", useUnmergedTree = true).assertExists()
      compose.runOnIdle { assertTrue(_repository.created.isEmpty()); _repository.createGate = null }
      dismissMessage(message)
      compose.onNodeWithText(_context.getString(R.string.action_save), useUnmergedTree = true)
         .performScrollTo().performClick()
      awaitList()
      compose.onNodeWithText("Ada Lovelace").assertIsDisplayed()
      compose.runOnIdle { assertEquals(1, _repository.created.size) }
   }

   @Test fun systemBackReturnsFromPersonToList() {
      openCreate()
      Espresso.pressBack()
      awaitList()
      compose.onNodeWithText("Test Person").assertIsDisplayed()
      compose.runOnIdle { assertEquals(0, _repository.created.size) }
   }

   @Test fun loadingAndFailureStayBelowTheToolbar_andRetryRestoresTheForm() {
      val gate = CompletableDeferred<Result<Person?>>()
      compose.runOnIdle { _repository.findGate = gate }
      compose.onNodeWithText("Test Person").performClick()
      val title = _context.getString(R.string.person_update)
      compose.waitUntil(15_000) {
         compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithText(title).assertIsDisplayed()
      val progress = compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()
      assertTrue(progress.getUnclippedBoundsInRoot().top >=
         compose.onNodeWithText(title).getUnclippedBoundsInRoot().bottom)

      compose.runOnIdle { gate.complete(Result.failure(IllegalStateException("Controlled load failure"))) }
      val failure = _context.getString(R.string.error_person_load)
      compose.waitUntil(15_000) {
         compose.onAllNodesWithText(failure).fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithText(failure).assertIsDisplayed()
      compose.onNodeWithText(title).assertIsDisplayed()
      compose.runOnIdle { _repository.findGate = null }
      compose.onNodeWithText(_context.getString(R.string.action_retry)).performClick()
      compose.waitUntil(15_000) {
         compose.onAllNodesWithText("Test", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithText("Test", useUnmergedTree = true).assertIsDisplayed()
      compose.onNodeWithText(_context.getString(R.string.action_cancel), useUnmergedTree = true)
         .performScrollTo().performClick()
      awaitList()
   }

   @Test fun savingOverlayKeepsTheToolbarVisible_andBlocksCancelAndBack() {
      val gate = CompletableDeferred<Result<Unit>>()
      compose.runOnIdle { _repository.createGate = gate }
      openCreate()
      compose.onNodeWithText(_context.getString(R.string.firstname)).performTextInput("Ada")
      compose.onNodeWithText(_context.getString(R.string.lastname)).performTextInput("Lovelace")
      Espresso.closeSoftKeyboard()
      compose.onNodeWithText(_context.getString(R.string.action_save), useUnmergedTree = true)
         .performScrollTo().performClick()
      compose.waitUntil(15_000) { _repository.createStarted }

      val title = _context.getString(R.string.person_create)
      compose.onNodeWithText(title).assertIsDisplayed()
      compose.onNodeWithContentDescription(_context.getString(R.string.action_save)).assertIsNotEnabled()
      compose.onNodeWithText(_context.getString(R.string.action_cancel))
         .assertIsNotEnabled()
      val progress = compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()
      assertTrue(progress.getUnclippedBoundsInRoot().top >=
         compose.onNodeWithText(title).getUnclippedBoundsInRoot().bottom)
      Espresso.pressBack()
      compose.onNodeWithText(title).assertIsDisplayed()
      compose.runOnIdle { gate.complete(Result.success(Unit)) }
      awaitList()
      compose.runOnIdle { assertEquals(1, _repository.created.size) }
   }

   @Test fun toolbarBackSavesEditsToTheExistingPerson() {
      compose.onNodeWithText("Test Person").performClick()
      compose.waitUntil(15_000) {
         compose.onAllNodesWithText("Test", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithText(_context.getString(R.string.firstname)).performTextReplacement("Edited")
      compose.onNodeWithContentDescription(_context.getString(R.string.action_save)).performClick()
      val message = _context.getString(R.string.message_person_saved, "Edited Person")
      awaitMessage(message)
      compose.onNodeWithText("Edited Person").assertIsDisplayed()
      compose.onNodeWithText(_context.getString(R.string.people_list)).assertIsDisplayed()
      assertSnackbarAboveListFab(message)
      compose.runOnIdle {
         assertEquals("test-person", _repository.updated.single().id)
         assertEquals("Edited Person", _repository.updated.single().fullName)
         assertTrue(_repository.created.isEmpty())
      }
   }

   @Test fun oldVisitCannotCloseReopenedPerson_duringOverlappingTransitions() {
      compose.onNodeWithText("Test Person").performClick()
      compose.waitUntil(15_000) { _personEffects.size == 1 }
      compose.waitForIdle()
      val old = _personEffects.single()
      compose.mainClock.autoAdvance = false
      val started = compose.mainClock.currentTime
      runBlocking { old.emit(PersonEffect.Cancelled) }
      advanceUntil { compose.onAllNodesWithTag("peopleCreateFab").fetchSemanticsNodes().isNotEmpty() }
      emitPeople(PeopleEffect.NavigateTo("test-person"))
      advanceUntil { _personEffects.size == 2 }
      assertTrue("The old visit must still be transitioning", compose.mainClock.currentTime - started < 600)
      runBlocking { old.emit(PersonEffect.Cancelled) }
      checkTransition()
      compose.mainClock.autoAdvance = true
      compose.onNodeWithTag("personSnackbarHost:test-person").assertExists()
      compose.onNodeWithText(_context.getString(R.string.person_update)).assertIsDisplayed()
      compose.runOnIdle { assertEquals(2, _personEffects.size) }
      compose.onNodeWithText(_context.getString(R.string.action_cancel), useUnmergedTree = true)
         .performScrollTo().performClick()
      awaitList()
   }

   private fun advanceUntil(condition: () -> Boolean) {
      repeat(20) {
         compose.mainClock.advanceTimeByFrame()
         compose.waitForIdle()
         assertTrue(hostCount() <= 1)
         if (condition()) return
      }
      error("Navigation did not compose the expected entry within 20 frames")
   }

   @Test fun queuedMessagesSurviveRapidTransitions_withOneHost() {
      emitPeople(PeopleEffect.ShowError("First queued message"))
      awaitMessage("First queued message")
      emitPeople(PeopleEffect.ShowMessage("Second queued message"))
      emitPeople(PeopleEffect.ShowMessage("Third queued message"))
      compose.mainClock.autoAdvance = false
      repeat(2) {
         emitPeople(PeopleEffect.NavigateTo(null))
         checkTransition("First queued message")
         emitPerson(PersonEffect.Cancelled)
         checkTransition("First queued message")
      }
      compose.mainClock.autoAdvance = true
      awaitMessage("First queued message")
      dismissMessage("First queued message")
      awaitMessage("Second queued message")
      dismissMessage("Second queued message")
      awaitMessage("Third queued message")
      assertEquals(1, hostCount())
      dismissMessage("Third queued message")
   }

   @Test fun editorSnackbarStaysAboveIme_andFieldsAndButtonsRemainReachable() {
      openCreate()
      listOf(R.string.firstname, R.string.lastname, R.string.email, R.string.phone).forEach {
         compose.onNodeWithText(_context.getString(it)).performScrollTo().performClick()
         assertEquals(1, hostCount())
      }
      emitPerson(PersonEffect.ShowError("Editor keyboard message"))
      awaitMessage("Editor keyboard message")
      val ime = ViewCompat.getRootWindowInsets(_rootView)
         ?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
      assertTrue("The keyboard must be visible", ime > 0)
      val bottom = compose.onNodeWithText("Editor keyboard message").fetchSemanticsNode().boundsInRoot.bottom
      assertTrue("Snackbar must be above the keyboard", bottom <= _rootView.height - ime + 2f)
      dismissMessage("Editor keyboard message")
      compose.onNodeWithText(_context.getString(R.string.action_save), useUnmergedTree = true)
         .performScrollTo().assertIsDisplayed()
      compose.onNodeWithText(_context.getString(R.string.action_cancel), useUnmergedTree = true)
         .performScrollTo().assertIsDisplayed()
      // The toolbar uses only Material 3's single status-bar inset.
      val status = ViewCompat.getRootWindowInsets(_rootView)
         ?.getInsets(WindowInsetsCompat.Type.statusBars())?.top ?: 0
      val titleTop = compose.onNodeWithText(_context.getString(R.string.person_create))
         .fetchSemanticsNode().boundsInRoot.top
      assertTrue(titleTop >= status)
      assertTrue(titleTop < status + 64 * _context.resources.displayMetrics.density)
      Espresso.closeSoftKeyboard()
      compose.onNodeWithText(_context.getString(R.string.action_cancel), useUnmergedTree = true)
         .performScrollTo().performClick()
      awaitList()
   }

   @Test fun predictiveBackKeepsOneHostOnCancelAndCompletion() {
      val edge = ViewCompat.getRootWindowInsets(_rootView)
         ?.getInsets(WindowInsetsCompat.Type.systemGestures())?.left ?: 0
      org.junit.Assume.assumeTrue("Gesture navigation is required", edge > 0)
      openCreate()
      emitPerson(PersonEffect.ShowError("Predictive message"))
      awaitMessage("Predictive message")
      edgeBack(cancel = true)
      compose.onNodeWithTag("personSnackbarHost:null").assertIsDisplayed()
      awaitMessage("Predictive message")
      edgeBack(cancel = false)
      awaitList()
      awaitMessage("Predictive message")
      compose.onNodeWithTag("peopleSnackbarHost").assertIsDisplayed()
      dismissMessage("Predictive message")
   }

   @Test fun deleteButtonRemovesThePersonWithoutOpeningAnEditor() {
      compose.onNodeWithContentDescription(_context.getString(R.string.action_delete)).performClick()
      awaitMessage(_context.getString(R.string.message_person_removed, "Test Person"))
      compose.onNodeWithText("Test Person").assertDoesNotExist()
      compose.onNodeWithText(_context.getString(R.string.people_list)).assertIsDisplayed()
      compose.runOnIdle { assertEquals(listOf("test-person"), _repository.removed) }
   }

   private fun hostCount(): Int = compose.onAllNodes(
      SemanticsMatcher("Snackbar host") { node ->
         val tag = node.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.TestTag)
         tag == "peopleSnackbarHost" || tag?.startsWith("personSnackbarHost:") == true
      }, useUnmergedTree = true,
   ).fetchSemanticsNodes().size

   private fun checkTransition(message: String? = null) {
      compose.mainClock.autoAdvance = false
      repeat(8) {
         compose.mainClock.advanceTimeBy(100)
         assertTrue("At most one host may own the shared state", hostCount() <= 1)
         if (message != null) {
            assertTrue(compose.onAllNodesWithText(message).fetchSemanticsNodes().size <= 1)
         }
      }
      assertEquals(1, hostCount())
   }

   private fun emitPeople(effect: PeopleEffect) = runBlocking { _peopleEffects.emit(effect) }
   private fun emitPerson(effect: PersonEffect) = runBlocking { _personEffects.last().emit(effect) }
   private fun awaitMessage(message: String) {
      compose.waitUntil(15_000) { compose.onAllNodesWithText(message).fetchSemanticsNodes().isNotEmpty() }
      compose.onNodeWithText(message).assertIsDisplayed()
      assertEquals(1, hostCount())
   }
   private fun dismissMessage(message: String) {
      compose.onNode(
         SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss) and hasAnyDescendant(hasText(message)),
         useUnmergedTree = true,
      ).performSemanticsAction(SemanticsActions.Dismiss) { it() }
   }

   private fun edgeBack(cancel: Boolean) {
      val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
      val downTime = SystemClock.uptimeMillis()
      val y = _rootView.height * 0.4f
      fun send(action: Int, x: Float) {
         val event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, y, 0)
         event.source = InputDevice.SOURCE_TOUCHSCREEN
         try { check(automation.injectInputEvent(event, true)) }
         finally { event.recycle() }
      }
      send(MotionEvent.ACTION_DOWN, 1f)
      try {
         for (step in 1..12) {
            SystemClock.sleep(16)
            send(MotionEvent.ACTION_MOVE, _rootView.width * 0.5f * step / 12)
            assertTrue(hostCount() <= 1)
         }
         // The gesture is still open: the list is already visible as a preview.
         compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("peopleCreateFab").fetchSemanticsNodes().isNotEmpty()
         }
         compose.onNodeWithTag("personSnackbarHost:null").assertExists()
         if (cancel) {
            for (step in 11 downTo 0) {
               SystemClock.sleep(16)
               send(MotionEvent.ACTION_MOVE, 1f + _rootView.width * 0.5f * step / 12)
            }
         }
      }
      finally {
         // A failed check must not leave a pressed pointer on the device.
         send(MotionEvent.ACTION_UP, if (cancel) 1f else _rootView.width * 0.5f)
      }
      automation.waitForIdle(100, 3_000)
      compose.waitForIdle()
   }

   private fun openCreate() {
      compose.onNodeWithText(_context.getString(R.string.action_create), useUnmergedTree = true).performClick()
      compose.waitUntil(15_000) {
         compose.onAllNodesWithText(_context.getString(R.string.person_create)).fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithText(_context.getString(R.string.person_create)).assertIsDisplayed()
   }

   private fun awaitList() {
      compose.waitUntil(15_000) {
         compose.onAllNodesWithText("Test Person").fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithText(_context.getString(R.string.people_list)).assertIsDisplayed()
   }

   private fun assertSnackbarAboveListFab(message: String) {
      val snackbarBottom = compose.onNodeWithText(message).getUnclippedBoundsInRoot().bottom
      val fabTop = compose.onNodeWithTag("peopleCreateFab").getUnclippedBoundsInRoot().top
      assertTrue("Snackbar must remain above the list FAB", snackbarBottom < fabTop)
   }

   private class RecordingRepository : IPersonRepository {
      private val _initial = Person(firstName = "Test", lastName = "Person", id = "test-person")
      private val _people = MutableStateFlow(Result.success(listOf(_initial)))
      val created = mutableListOf<Person>()
      val updated = mutableListOf<Person>()
      val removed = mutableListOf<String>()
      var findGate: CompletableDeferred<Result<Person?>>? = null
      var createGate: CompletableDeferred<Result<Unit>>? = null
      @Volatile var createStarted = false

      override fun observeAll(): Flow<Result<List<Person>>> = _people
      override suspend fun findById(id: String): Result<Person?> =
         findGate?.await() ?: Result.success(_people.value.getOrThrow().find { it.id == id })
      override suspend fun create(person: Person): Result<Unit> {
         createStarted = true
         val result = createGate?.await() ?: Result.success(Unit)
         result.onSuccess {
            created += person
            _people.value = Result.success(_people.value.getOrThrow() + person)
         }
         return result
      }
      override suspend fun update(person: Person): Result<Unit> {
         updated += person
         _people.value = Result.success(_people.value.getOrThrow().map { if (it.id == person.id) person else it })
         return Result.success(Unit)
      }
      override suspend fun remove(id: String): Result<Unit> {
         removed += id
         _people.value = Result.success(_people.value.getOrThrow().filterNot { it.id == id })
         return Result.success(Unit)
      }
   }
}
