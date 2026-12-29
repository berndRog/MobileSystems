package de.rogallab.mobile.ui.navigation

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.data.IPersonDao
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.ui.navigation.comp.AppNavigation
import de.rogallab.mobile.ui.theme.AppTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.loadKoinModules
import org.koin.core.context.unloadKoinModules
import org.koin.dsl.module

@RunWith(AndroidJUnit4::class)
class NavigationCourseTest {
   @get:Rule val compose = createComposeRule()

   private val _timingModule = module {
      single { AppTiming(0, 0) }
   }

   @Before fun setUp() = loadKoinModules(_timingModule)

   @After fun tearDown() {
      unloadKoinModules(_timingModule)
      loadKoinModules(appModule())
   }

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
}
