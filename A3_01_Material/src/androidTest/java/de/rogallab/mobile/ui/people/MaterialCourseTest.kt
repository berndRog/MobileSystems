package de.rogallab.mobile.ui.people

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.ViewModelStore
import androidx.compose.ui.text.AnnotatedString
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.ui.people.create_update.PersonViewModel
import de.rogallab.mobile.ui.people.create_update.PersonValidator
import de.rogallab.mobile.ui.people.create_update.comp.PersonAdapter
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import de.rogallab.mobile.ui.people.list.comp.PeopleAdapter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MaterialCourseTest {
   @get:Rule val compose = createComposeRule()
   private val _context = ApplicationProvider.getApplicationContext<Context>()
   private val _repository = RecordingRepository()
   private val _store = ViewModelStore()

   @After fun clearViewModels() {
      compose.runOnIdle { _store.clear() }
   }

   @Test fun saveNewPerson_clearsFocusAndShowsNoValidationError() {
      showEditor()
      val firstName = compose.onNodeWithText(_context.getString(R.string.firstname))
      val lastName = compose.onNodeWithText(_context.getString(R.string.lastname))
      firstName.performClick().performTextInput("Ada")
      firstName.performImeAction()
      lastName.assertIsFocused().performTextInput("Lovelace")

      compose.onNodeWithText(_context.getString(R.string.action_save), useUnmergedTree = true)
         .performScrollTo()
         .performClick()
      compose.waitUntil(5_000) { _repository.created.size == 1 }

      val emptyField = SemanticsMatcher.expectValue(
         SemanticsProperties.EditableText, AnnotatedString(""),
      )
      firstName.assert(emptyField).assertIsNotFocused()
      lastName.assert(emptyField).assertIsNotFocused()
      compose.onNodeWithText(_context.getString(R.string.error_firstname_too_short))
         .assertDoesNotExist()
      compose.onNodeWithText(_context.getString(R.string.error_lastname_too_short))
         .assertDoesNotExist()
   }

   @Test fun createNormalizesTheInputAndShowsANewEmptyForm() {
      showEditor()
      fillNames("  Anna Lena  ", "  Meyer Schmidt  ")
      compose.onNodeWithText("  Anna Lena  ").assertIsDisplayed()

      save()
      compose.waitUntil(5_000) { _repository.created.size == 1 }
      compose.runOnIdle {
         assertEquals("Anna Lena", _repository.created.single().firstName)
         assertEquals("Meyer Schmidt", _repository.created.single().lastName)
         assertNull(_repository.created.single().email)
         assertNull(_repository.created.single().phone)
      }
      compose.onNodeWithText("  Anna Lena  ").assertDoesNotExist()
      compose.onNodeWithText(_context.getString(R.string.firstname)).assertIsDisplayed()
   }

   @Test fun invalidEmailKeepsTheFormForCorrection() {
      showEditor()
      fillNames("Ada", "Lovelace")
      val emailField = compose.onNodeWithText(_context.getString(R.string.email))
      emailField.performClick()
      emailField.performTextInput("abc")
      emailField.performImeAction()
      save()

      compose.onNodeWithText("Ada").assertIsDisplayed()
      compose.onNodeWithText("abc").assertIsDisplayed()
      compose.onNodeWithText(_context.getString(R.string.error_email))
         .performScrollTo()
         .assertIsDisplayed()
      compose.runOnIdle { assertTrue(_repository.created.isEmpty()) }
      compose.onNodeWithText(_context.getString(R.string.action_save))
         .performScrollTo()
         .assertIsEnabled()
   }

   @Test fun cancelUpdateReloadsTheSavedForm() {
      val person = Person(firstName = "Ada", lastName = "Lovelace", id = "person-1")
      _repository.people.value = listOf(person)
      showEditor(person.id)
      compose.waitUntil(5_000) {
         compose.onAllNodesWithText("Ada").fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithText(_context.getString(R.string.firstname))
         .performTextReplacement("Changed")
      closeSoftKeyboard()
      compose.onNodeWithText(_context.getString(R.string.action_cancel))
         .performScrollTo()
         .performClick()
      compose.waitUntil(5_000) {
         compose.onAllNodesWithText("Ada").fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithText("Ada").assertIsDisplayed()
      compose.runOnIdle {
         assertTrue(_repository.created.isEmpty())
         assertTrue(_repository.updated.isEmpty())
      }
   }

   @Test fun deleteButtonUpdatesTheMaterialList() {
      val person = Person(firstName = "Ada", lastName = "Lovelace", id = "person-1")
      _repository.people.value = listOf(person)
      lateinit var viewModel: PeopleViewModel
      compose.runOnIdle {
         viewModel = PeopleViewModel(_repository, StringProvider(_context), AppTiming(0, 0))
         _store.put("list", viewModel)
      }
      compose.setContent { MaterialTheme { PeopleAdapter(viewModel) } }
      compose.waitUntil(5_000) {
         compose.onAllNodesWithText(person.fullName).fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithContentDescription(_context.getString(R.string.action_delete))
         .performClick()
      compose.waitUntil(5_000) {
         compose.onAllNodesWithText(person.fullName).fetchSemanticsNodes().isEmpty()
      }
      compose.runOnIdle { assertEquals(listOf(person.id), _repository.removed) }
   }

   private fun showEditor(id: String? = null) {
      lateinit var viewModel: PersonViewModel
      compose.runOnIdle {
         viewModel = PersonViewModel(id, _repository, StringProvider(_context), PersonValidator(_context), AppTiming(0, 0))
         _store.put("editor", viewModel)
      }
      compose.setContent { MaterialTheme { PersonAdapter(viewModel) } }
   }

   private fun fillNames(
      firstName: String,
      lastName: String,
   ) {
      compose.onNodeWithText(_context.getString(R.string.firstname)).performTextInput(firstName)
      compose.onNodeWithText(_context.getString(R.string.lastname)).performTextInput(lastName)
      closeSoftKeyboard()
   }

   private fun save() {
      closeSoftKeyboard()
      compose.onNodeWithText(_context.getString(R.string.action_save), useUnmergedTree = true)
         .performScrollTo()
         .performClick()
   }

   private class RecordingRepository : IPersonRepository {
      val people = MutableStateFlow<List<Person>>(emptyList())
      val created = mutableListOf<Person>()
      val updated = mutableListOf<Person>()
      val removed = mutableListOf<String>()

      override fun observeAll(): Flow<Result<List<Person>>> =
         people.map { Result.success(it) }

      override suspend fun findById(id: String): Result<Person?> =
         Result.success(people.value.find { it.id == id })

      override suspend fun create(person: Person): Result<Unit> {
         created += person
         people.value += person
         return Result.success(Unit)
      }

      override suspend fun update(person: Person): Result<Unit> {
         updated += person
         people.value = people.value.map { if (it.id == person.id) person else it }
         return Result.success(Unit)
      }

      override suspend fun remove(id: String): Result<Unit> {
         removed += id
         people.value = people.value.filterNot { it.id == id }
         return Result.success(Unit)
      }
   }
}
