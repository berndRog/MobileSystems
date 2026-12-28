package de.rogallab.mobile.validation.ui.people.list

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.ui.MainActivity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.koin.core.context.loadKoinModules
import org.koin.core.context.unloadKoinModules
import org.koin.dsl.module

// Checks the Undo flow with the real activity. Its ViewModel survives
// recreate(), but the composition with the Snackbar does not.
@RunWith(AndroidJUnit4::class)
class PeopleUndoRecreationTest {

   private val _repository = RecordingRepository()
   private val _testModule = module {
      single<IPersonRepository> { _repository }
      single { AppTiming(delayRead = 0, delayWrite = 0, animationDuration = 10) }
   }

   // The compose rule starts the activity. The test modules must be loaded
   // before that, so this rule has the lower order.
   @get:Rule(order = 0)
   val koinRule = object : ExternalResource() {
      override fun before() = loadKoinModules(_testModule)
      override fun after() {
         unloadKoinModules(_testModule)
         loadKoinModules(appModule())
      }
   }

   @get:Rule(order = 1)
   val compose = createAndroidComposeRule<MainActivity>()

   private val _context = ApplicationProvider.getApplicationContext<android.content.Context>()
   private val _personName = "Test Person"
   private val _removedMessage = _context.getString(R.string.message_person_removed, _personName)

   @Test
   fun undoAfterRecreation_showsThePersonAgainWithoutWriting() {
      swipePersonAway()
      compose.activityRule.scenario.recreate()

      awaitText(_removedMessage)
      compose.onNodeWithText(_personName).assertDoesNotExist()
      compose.runOnIdle { assertTrue(_repository.removeCalls.isEmpty()) }

      compose.onNodeWithText(_context.getString(R.string.action_undo)).performClick()
      awaitText(_personName)
      compose.onNodeWithText(_removedMessage).assertDoesNotExist()
      compose.runOnIdle {
         assertEquals(0, _repository.saveCalls)
         assertTrue(_repository.removeCalls.isEmpty())
      }
   }

   @Test
   fun expiredSnackbarAfterRecreation_deletesThePersonOnce() {
      swipePersonAway()
      compose.activityRule.scenario.recreate()
      awaitText(_removedMessage)

      compose.waitUntil(15_000) {
         compose.runOnIdle { _repository.removeCalls.isNotEmpty() }
      }
      compose.onNodeWithText(_personName).assertDoesNotExist()
      compose.runOnIdle { assertEquals(listOf("test-person"), _repository.removeCalls) }
   }

   @Test
   fun failedDeleteAfterRecreation_showsThePersonAndAnError() {
      _repository.removeResult = Result.failure(IllegalStateException("delete failed"))
      swipePersonAway()
      compose.activityRule.scenario.recreate()
      awaitText(_removedMessage)

      awaitText(_context.getString(R.string.error_person_remove))
      awaitText(_personName)
      compose.runOnIdle { assertEquals(listOf("test-person"), _repository.removeCalls) }
   }

   // The Snackbar stays visible in the editor. It must also come back there.
   @Test
   fun recreationInTheEditor_showsTheUndoSnackbarThere() {
      swipePersonAway()
      compose.onNodeWithTag("peopleCreateFab").performClick()
      awaitText(_context.getString(R.string.person_create))
      compose.activityRule.scenario.recreate()

      awaitText(_removedMessage)
      compose.onNodeWithText(_context.getString(R.string.person_create)).assertIsDisplayed()
      compose.onNodeWithText(_context.getString(R.string.action_undo)).performClick()
      compose.onNodeWithText(_removedMessage).assertDoesNotExist()
      compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
      awaitText(_personName)
      compose.runOnIdle { assertTrue(_repository.removeCalls.isEmpty()) }
   }

   private fun swipePersonAway() {
      awaitText(_personName)
      compose.onNodeWithText(_personName).performTouchInput { swipeLeft() }
      awaitText(_removedMessage)
      compose.onNodeWithText(_personName).assertDoesNotExist()
      compose.runOnIdle { assertTrue(_repository.removeCalls.isEmpty()) }
   }

   private fun awaitText(text: String) {
      compose.waitUntil(15_000) {
         compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithText(text).assertIsDisplayed()
   }

   private class RecordingRepository : IPersonRepository {
      private val _initial = Person(firstName = "Test", lastName = "Person", id = "test-person")
      private val _people = MutableStateFlow(Result.success(listOf(_initial)))
      val removeCalls = mutableListOf<String>()
      var saveCalls = 0
      var removeResult: Result<Unit> = Result.success(Unit)

      override fun observeAll(): Flow<Result<List<Person>>> = _people
      override suspend fun findById(id: String): Result<Person?> =
         Result.success(_people.value.getOrThrow().find { it.id == id })
      override suspend fun create(person: Person): Result<Unit> {
         saveCalls++
         return Result.success(Unit)
      }
      override suspend fun update(person: Person): Result<Unit> {
         saveCalls++
         return Result.success(Unit)
      }
      override suspend fun remove(id: String): Result<Unit> {
         removeCalls += id
         removeResult.onSuccess {
            _people.value = _people.value.map { items -> items.filterNot { it.id == id } }
         }
         return removeResult
      }
   }
}
