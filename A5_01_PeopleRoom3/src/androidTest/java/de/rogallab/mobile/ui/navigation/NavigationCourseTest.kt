package de.rogallab.mobile.ui.navigation

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.R
import de.rogallab.mobile.data.IPersonDao
import de.rogallab.mobile.ui.navigation.comp.AppNavigation
import de.rogallab.mobile.ui.theme.AppTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
      val personCount = runBlocking { dao.count() }

      compose.setContent { AppTheme { AppNavigation() } }
      compose.onNodeWithText(context.getString(R.string.people_list)).assertIsDisplayed()

      compose.onNodeWithText(context.getString(R.string.action_create), useUnmergedTree = true).performClick()
      compose.onNodeWithText(context.getString(R.string.person_create)).assertIsDisplayed()
      compose.onNodeWithText(context.getString(R.string.action_cancel), useUnmergedTree = true).performClick()

      compose.onNodeWithText(context.getString(R.string.people_list)).assertIsDisplayed()
      assertEquals(personCount, runBlocking { dao.count() })
   }
}
