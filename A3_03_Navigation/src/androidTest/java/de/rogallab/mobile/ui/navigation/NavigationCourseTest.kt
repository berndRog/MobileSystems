package de.rogallab.mobile.ui.navigation

import android.content.Context
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.peopledata.data.local.IPersonDao
import de.rogallab.mobile.ui.navigation.comp.AppNavigation
import de.rogallab.mobile.ui.theme.AppTheme
import androidx.test.espresso.Espresso.closeSoftKeyboard
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class NavigationCourseTest {
   @get:Rule val compose = createComposeRule()

   @Test fun createThenCancelReturnsToList() {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val dao = GlobalContext.get().get<IPersonDao>()
      val firstName = "Unsaved"
      val lastName = "CourseDraft"
      assertFalse(runBlocking {
         dao.observeAll().first().any { it.firstName == firstName && it.lastName == lastName }
      })

      compose.setContent { AppTheme { AppNavigation() } }
      compose.onNodeWithText(context.getString(R.string.people_list)).assertIsDisplayed()

      compose.onNodeWithText(context.getString(R.string.action_create), useUnmergedTree = true).performClick()
      compose.onNodeWithText(context.getString(R.string.person_create)).assertIsDisplayed()
      compose.onNodeWithText(context.getString(R.string.firstname)).performTextInput(firstName)
      compose.onNodeWithText(context.getString(R.string.lastname)).performTextInput(lastName)
      closeSoftKeyboard()
      compose.onNodeWithText(context.getString(R.string.action_cancel), useUnmergedTree = true)
         .performScrollTo()
         .performClick()

      compose.onNodeWithText(context.getString(R.string.people_list)).assertIsDisplayed()
      // The application can seed other rows while the editor is open.
      assertFalse(runBlocking {
         dao.observeAll().first().any { it.firstName == firstName && it.lastName == lastName }
      })
   }

   @OptIn(ExperimentalTestApi::class)
   @Test fun editExistingPersonAndSaveReturnsToList() {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val repository = GlobalContext.get().get<IPersonRepository>()
      val original = Person(
         firstName = "Aaron",
         lastName = "CourseEdit",
         email = null,
         phone = null,
      )
      runBlocking { repository.create(original).getOrThrow() }

      try {
         compose.setContent { AppTheme { AppNavigation() } }
         compose.waitUntilExactlyOneExists(hasText(original.fullName), timeoutMillis = 5_000)
         compose.onNodeWithText(original.fullName).performClick()
         compose.onNodeWithText(context.getString(R.string.person_detail)).assertIsDisplayed()

         val lastName = context.getString(R.string.lastname)
         compose.waitUntilExactlyOneExists(hasText(lastName), timeoutMillis = 5_000)
         compose.onNodeWithText(lastName)
            .performTextReplacement("CourseSaved")
         closeSoftKeyboard()
         compose.onNodeWithText(context.getString(R.string.action_save), useUnmergedTree = true)
            .performScrollTo()
            .performClick()

         val listTitle = compose.onNodeWithText(context.getString(R.string.people_list))
         val updatedPerson = compose.onNodeWithText("Aaron CourseSaved")
         compose.waitUntil(10_000) { listTitle.isDisplayed() && updatedPerson.isDisplayed() }
         listTitle.assertIsDisplayed()
         updatedPerson.assertIsDisplayed()
         assertEquals(
            original.copy(lastName = "CourseSaved"),
            runBlocking { repository.findById(original.id).getOrThrow() },
         )
      }
      finally {
         runBlocking { repository.remove(original.id).getOrThrow() }
      }
   }
}
