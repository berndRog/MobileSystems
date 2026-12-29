package de.rogallab.mobile.validation.ui.tdrives.list

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.TDriveListItem
import de.rogallab.mobile.ui.tdrives.list.TDrivesUiState
import de.rogallab.mobile.ui.tdrives.list.comp.TDrivesScreen
import de.rogallab.mobile.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
class TDrivesScreenTest {
   @get:Rule val compose = createComposeRule()

   @Test fun initialLoadShowsProgressAndReloadKeepsTheListVisible() {
      val state = mutableStateOf(TDrivesUiState(isLoading = true))
      val drive = TDriveListItem(
         id = "drive",
         driverFullName = "Ada Lovelace",
         carDisplayName = "VW Golf",
         start = Instant.parse("2026-12-07T10:00:00Z"),
         isCompleted = false,
      )
      val title = ApplicationProvider.getApplicationContext<android.content.Context>()
         .getString(R.string.tdrive_card_title, drive.driverFullName, drive.carDisplayName)
      val progress = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)
      compose.setContent {
         AppTheme {
            TDrivesScreen(
               state = state.value,
               onRetry = {},
               onUpdate = {},
               onRemove = {},
            )
         }
      }

      compose.onNode(progress).assertIsDisplayed()

      compose.runOnIdle { state.value = state.value.copy(listItems = listOf(drive)) }
      compose.onNodeWithText(title).assertIsDisplayed()
      compose.onNode(progress).assertDoesNotExist()
   }

   @Test fun pendingRetryKeepsTheFailureAndDisablesTheButton() {
      val failure = "Controlled load failure"
      val state = mutableStateOf(TDrivesUiState(loadFailure = failure))
      val context = ApplicationProvider.getApplicationContext<android.content.Context>()
      var retries = 0
      compose.setContent {
         AppTheme {
            TDrivesScreen(
               state = state.value,
               onRetry = {
                  retries++
                  state.value = state.value.copy(isLoading = true)
               },
               onUpdate = {},
               onRemove = {},
            )
         }
      }

      compose.onNodeWithText(context.getString(R.string.action_retry)).performClick()
      compose.onNodeWithText(failure).assertIsDisplayed()
      compose.onNode(hasClickAction()).assertIsNotEnabled()
      compose.onNode(
         hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate),
         useUnmergedTree = true,
      ).assertIsDisplayed()
      compose.runOnIdle { assertEquals(1, retries) }
   }
}
