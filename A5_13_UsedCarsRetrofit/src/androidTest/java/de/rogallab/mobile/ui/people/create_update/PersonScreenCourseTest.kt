package de.rogallab.mobile.ui.people.create_update

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.R
import de.rogallab.mobile.ui.people.create_update.comp.PersonScreen
import de.rogallab.mobile.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PersonScreenCourseTest {
   @get:Rule val compose = createComposeRule()

   @Test fun retryIsVisibleAndSendsAnIntent() {
      val context = ApplicationProvider.getApplicationContext<android.content.Context>()
      var intent: PersonIntent? = null
      compose.setContent {
         AppTheme {
            PersonScreen(
               state = PersonUiState(
                  mode = PersonEditorMode.LoadFailed(PersonLoadFailure.Failed("Could not load person")),
               ),
               isActiveDestination = true,
               cameraBusy = false,
               actionsEnabled = false,
               onIntent = { intent = it },
               onSelectPhoto = {},
               onTakePhoto = {},
               showCars = false,
               onDismissCars = {},
               onCarClick = {},
            )
         }
      }

      compose.onNodeWithText("Could not load person").assertIsDisplayed()
      compose.onNodeWithText(context.getString(R.string.action_retry)).performClick()
      compose.runOnIdle { assertEquals(PersonIntent.RetryLoad, intent) }
   }
}
