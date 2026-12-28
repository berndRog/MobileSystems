package de.rogallab.mobile.ui.navigation

import android.Manifest
import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.ui.navigation.comp.AppNavigation
import de.rogallab.mobile.ui.theme.AppTheme
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppNavigationInstrumentedTest {
   @get:Rule val compose = createComposeRule()
   private val _context = ApplicationProvider.getApplicationContext<Context>()

   @Before
   fun grantCameraPermission() {
      InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(
         _context.packageName,
         Manifest.permission.CAMERA,
      )
   }

   @Test
   fun repeatedViewerBackCallbackKeepsCameraRoot() {
      compose.setContent {
         AppTheme {
            val host = remember { SnackbarHostState() }
            AppNavigation(rememberSnackbarController(host))
         }
      }

      compose.onNodeWithContentDescription(_context.getString(R.string.action_open_videos))
         .performClick()
      val viewerBack = compose.onNodeWithText(_context.getString(R.string.action_back_to_camera))
      val onBack = requireNotNull(viewerBack.fetchSemanticsNode().config[SemanticsActions.OnClick].action)

      // An exiting entry can still dispatch a second click.
      compose.runOnIdle {
         assertTrue(onBack())
         assertTrue(onBack())
      }

      compose.onNodeWithContentDescription(_context.getString(R.string.action_take_photo))
         .assertExists()
      viewerBack.assertDoesNotExist()
   }
}
