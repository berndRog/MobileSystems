package de.rogallab.mobile.shared.ui.effects

import android.app.Application
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SnackbarControllerTest {

   @get:Rule
   val composeRule = createComposeRule()

   @Test
   fun showMessage_showsResolvedString() = runTest {
      val hostState = SnackbarHostState()
      val controller = SnackbarController(hostState, this)

      controller.showMessage("saved")
      runCurrent()

      assertEquals("saved", hostState.currentSnackbarData?.visuals?.message)

      hostState.currentSnackbarData?.dismiss()
      runCurrent()
   }

   @Test
   fun multipleMessages_areSerializedBySnackbarHostState() = runTest {
      val hostState = SnackbarHostState()
      val controller = SnackbarController(hostState, this)

      controller.showMessage("first")
      controller.showMessage("second")
      runCurrent()

      assertEquals("first", hostState.currentSnackbarData?.visuals?.message)

      hostState.currentSnackbarData?.dismiss()
      runCurrent()

      assertEquals("second", hostState.currentSnackbarData?.visuals?.message)

      hostState.currentSnackbarData?.dismiss()
      runCurrent()
   }

   @Test
   fun showError_usesDismissAction() = runTest {
      val hostState = SnackbarHostState()
      val controller = SnackbarController(hostState, this)

      controller.showError("load failed")
      runCurrent()

      assertEquals("load failed", hostState.currentSnackbarData?.visuals?.message)
      assertTrue(hostState.currentSnackbarData?.visuals?.withDismissAction == true)

      hostState.currentSnackbarData?.dismiss()
      runCurrent()
   }

   @Test
   fun showAction_actionPerformedCallsOnActionOnly() = runTest {
      val hostState = SnackbarHostState()
      var actionCalled = false
      var dismissCalled = false
      val controller = SnackbarController(hostState, this)

      controller.showAction(
         message = "removed",
         actionLabel = "undo",
         onAction = { actionCalled = true },
         onDismiss = { dismissCalled = true },
      )
      runCurrent()

      assertEquals("undo", hostState.currentSnackbarData?.visuals?.actionLabel)
      hostState.currentSnackbarData?.performAction()
      runCurrent()

      assertTrue(actionCalled)
      assertFalse(dismissCalled)
   }

   @Test
   fun showAction_dismissedCallsOnDismissOnly() = runTest {
      val hostState = SnackbarHostState()
      var actionCalled = false
      var dismissCalled = false
      val controller = SnackbarController(hostState, this)

      controller.showAction(
         message = "removed",
         actionLabel = "undo",
         onAction = { actionCalled = true },
         onDismiss = { dismissCalled = true },
      )
      runCurrent()

      hostState.currentSnackbarData?.dismiss()
      runCurrent()

      assertFalse(actionCalled)
      assertTrue(dismissCalled)
   }

   @Test
   fun showAction_disposedWhileWaiting_callsNeitherCallback() {
      val hostState = SnackbarHostState()
      var hostVisible by mutableStateOf(true)
      var actionCalled = false
      var dismissCalled = false
      lateinit var controller: SnackbarController
      composeRule.setContent {
         if (hostVisible) controller = rememberSnackbarController(hostState)
      }

      composeRule.runOnIdle {
         controller.showAction(
            message = "removed",
            actionLabel = "undo",
            onAction = { actionCalled = true },
            onDismiss = { dismissCalled = true },
         )
      }
      composeRule.runOnIdle {
         assertEquals("removed", hostState.currentSnackbarData?.visuals?.message)
         hostVisible = false
      }

      // The composition cancels the waiting job. This is no user decision.
      composeRule.runOnIdle {
         assertNull(hostState.currentSnackbarData)
         assertFalse(actionCalled)
         assertFalse(dismissCalled)
      }
   }
}
