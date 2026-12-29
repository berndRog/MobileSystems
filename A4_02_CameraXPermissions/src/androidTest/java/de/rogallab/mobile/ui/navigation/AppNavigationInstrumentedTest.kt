package de.rogallab.mobile.ui.navigation

import android.Manifest
import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsDisplayed
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.ui.navigation.comp.AppNavigation
import de.rogallab.mobile.ui.theme.AppTheme
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.loadKoinModules
import org.koin.core.context.unloadKoinModules
import org.koin.dsl.module

@RunWith(AndroidJUnit4::class)
class AppNavigationInstrumentedTest {
   @get:Rule val compose = createComposeRule()
   private val _context = ApplicationProvider.getApplicationContext<Context>()

   private val _testModule = module {
      single { AppTiming(animationDuration = 10) }
   }

   @Before
   fun setUp() {
      loadKoinModules(_testModule)
      InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(
         _context.packageName,
         Manifest.permission.CAMERA,
      )
   }

   @After
   fun tearDown() {
      unloadKoinModules(_testModule)
      loadKoinModules(appModule())
   }

   @Test
   fun repeatedViewerBackCallbackKeepsCameraRoot() {
      compose.setContent {
         AppTheme { AppNavigation() }
      }

      compose.onNodeWithContentDescription(_context.getString(R.string.action_open_videos))
         .performClick()
      compose.onNodeWithText(_context.getString(R.string.action_select_video))
         .assertIsDisplayed()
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
