package de.rogallab.mobile.validation.ui.navigation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.ui.navigation.comp.AppNavigation
import de.rogallab.mobile.ui.theme.AppTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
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

   private val _context = ApplicationProvider.getApplicationContext<android.content.Context>()
   private val _repository = RecordingRepository()
   private val _testModule = module {
      single<IPersonRepository> { _repository }
      single<IPersonReadModel> { _repository }
      single { AppTiming(delayRead = 0, delayWrite = 0, animationDuration = 10) }
   }

   @org.junit.Before fun setUp() {
      // The test replaces the repository and the teaching delays
      // before it builds the UI.
      loadKoinModules(_testModule)
      compose.setContent {
         // The snackbar duration must not depend
         // on the accessibility settings of the device.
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
      // The form action must stay reachable in the remaining viewport
      // while the keyboard is open.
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
      compose.onNodeWithText("Test Person").performTouchInput { swipeRight() }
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

   @Test fun actionSnackbarSurvivesPushAndPop_andConfirmsOnlyOnce() {
      compose.onNodeWithText("Test Person").performTouchInput { swipeLeft() }
      val message = _context.getString(R.string.message_person_remove_confirm, "Test Person")
      awaitMessage(message)
      openCreate()
      awaitMessage(message)
      compose.onNodeWithTag("personSnackbarHost:null").assertIsDisplayed()
      Espresso.pressBack()
      awaitList()
      awaitMessage(message)
      assertSnackbarAboveListFab(message)
      compose.runOnIdle { assertTrue(_repository.removed.isEmpty()) }
      compose.onNodeWithText(_context.getString(R.string.action_confirm)).performClick()
      compose.waitUntil(15_000) { _repository.removed.size == 1 }
      val list = _context.getString(R.string.people_list)
      compose.onNodeWithText(list).assertIsDisplayed()
      compose.waitUntil(15_000) {
         compose.onAllNodesWithText("Test Person").fetchSemanticsNodes().isEmpty()
      }
      compose.onNodeWithText("Test Person").assertDoesNotExist()
      compose.runOnIdle { assertEquals("test-person", _repository.removed.single()) }
   }

   @Test fun toolbarBackSavesEditsToTheExistingPerson() {
      compose.onNodeWithText("Test Person").performTouchInput { swipeRight() }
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

   private fun hostCount(): Int = compose.onAllNodes(
      SemanticsMatcher("Snackbar host") { node ->
         val tag = node.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.TestTag)
         tag == "peopleSnackbarHost" || tag?.startsWith("personSnackbarHost:") == true
      }, useUnmergedTree = true,
   ).fetchSemanticsNodes().size

   private fun awaitMessage(message: String) {
      compose.waitUntil(15_000) { compose.onAllNodesWithText(message).fetchSemanticsNodes().isNotEmpty() }
      compose.onNodeWithText(message).assertIsDisplayed()
      assertEquals(1, hostCount())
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

   private class RecordingRepository : IPersonRepository, IPersonReadModel {
      private val _initial = Person(firstName = "Test", lastName = "Person", id = "test-person")
      private val _people = MutableStateFlow(Result.success(listOf(_initial)))
      val created = mutableListOf<Person>()
      val updated = mutableListOf<Person>()
      val removed = mutableListOf<String>()
      var findGate: CompletableDeferred<Result<Person?>>? = null
      var createGate: CompletableDeferred<Result<Unit>>? = null
      @Volatile var createStarted = false

      override fun observeListItems(): Flow<Result<List<PersonListItem>>> =
         _people.map { result ->
            result.map { persons ->
               persons.map { PersonListItem(it.id, it.fullName, it.email, it.phone, it.imagePath) }
            }
         }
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
         _people.value = _people.value.map { people ->
            people.map { if (it.id == person.id) person else it }
         }
         return Result.success(Unit)
      }
      override suspend fun remove(id: String): Result<Unit> {
         removed += id
         _people.value = Result.success(_people.value.getOrThrow().filterNot { it.id == id })
         return Result.success(Unit)
      }
   }
}
