package de.rogallab.mobile.ui.navigation

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import java.util.UUID

/** Navigation rules with state queries; no feature ViewModels or I/O. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class NavigatorTest {

   // Detail destination with a visit id, like ArticleKey, PersonKey or CarKey.
   private data class VisitKey(
      val id: String,
      val entryId: String = UUID.randomUUID().toString(),
   ) : NavKey

   private val home = topLevelKeys.first()
   private val other = topLevelKeys.last()

   // Same structure as rememberNavigationState, but with plain lists.
   private fun newState(selected: TopLevelKey = home) = NavigationState(
      backStacks = topLevelKeys.associateWith { mutableListOf<NavKey>(it) },
      selectedTopLevelState = mutableStateOf(selected),
   )

   @Before fun clearLogs() = ShadowLog.clear()

   @Test fun tabChangeKeepsTheDetailEntryOfTheOtherStack() {
      val state = newState()
      val navigator = Navigator(state)
      val visit = VisitKey("a")

      navigator.navigateTo(home, home, visit)
      navigator.selectTab(other)
      assertEquals(listOf(other), state.backStack)

      navigator.selectTab(home)
      assertEquals(listOf(home, visit), state.backStack)
   }

   @Test fun navigationFromACoveredEntryIsIgnored() {
      val state = newState()
      val navigator = Navigator(state)
      val first = VisitKey("a")

      assertTrue(navigator.navigateTo(home, home, first))
      // Second click on the list while the detail is already on top (double click).
      assertFalse(navigator.navigateTo(home, home, VisitKey("a")))
      assertEquals(listOf(home, first), state.backStack)
   }

   @Test fun lateEffectOfAnOutgoingTab_cannotPushIntoAnyStack() {
      val state = newState()
      val navigator = Navigator(state)
      navigator.selectTab(other)

      // The start root is still top of its own stack, but its tab is no longer selected.
      assertFalse(navigator.navigateTo(home, home, VisitKey("late")))

      topLevelKeys.forEach { assertEquals(listOf(it), state.stackFor(it)) }
      navigator.selectTab(home)
      assertEquals(listOf(home), state.backStack)
   }

   @Test fun outgoingDetailEntry_cannotPopAfterTabChange() {
      val state = newState()
      val navigator = Navigator(state)
      val visit = VisitKey("a")
      navigator.navigateTo(home, home, visit)
      navigator.selectTab(other)

      assertFalse(navigator.navigateBack(home, visit))
      assertEquals(listOf(home, visit), state.stackFor(home))
   }

   @Test fun isActiveRequiresSelectedOwnerAndTopOfOwnerStack() {
      val state = newState()
      val navigator = Navigator(state)
      val visit = VisitKey("a")
      navigator.navigateTo(home, home, visit)

      assertTrue(state.isActive(home, visit))
      assertFalse(state.isActive(home, home))     // covered
      assertFalse(state.isActive(other, visit))   // wrong owner

      navigator.selectTab(other)
      assertFalse(state.isActive(home, visit))    // owner not selected
      assertTrue(state.isActive(other, other))
   }

   @Test fun oldVisitCannotCloseAReopenedVisit_andARestoredEqualVisitCanClose() {
      val state = newState()
      val navigator = Navigator(state)
      val old = VisitKey("a")
      navigator.navigateTo(home, home, old)
      navigator.navigateBack(home, old)
      val current = VisitKey("a")
      navigator.navigateTo(home, home, current)

      assertFalse(navigator.navigateBack(home, old, PopReason.SAVE))
      assertEquals(PopReason.CANCEL, state.popReason)
      assertEquals(listOf(home, current), state.backStack)
      assertTrue(navigator.navigateBack(home, current.copy()))
   }

   @Test fun equalKeysInDifferentStacksStillRequireTheSelectedOwner() {
      val state = newState()
      val navigator = Navigator(state)
      val visit = VisitKey("a")
      navigator.navigateTo(home, home, visit)
      navigator.selectTab(other)
      navigator.navigateTo(other, other, visit.copy())

      assertFalse(navigator.navigateBack(home, visit))
      assertEquals(listOf(home, visit), state.stackFor(home))
      assertTrue(navigator.navigateBack(other, visit.copy()))
      assertEquals(listOf(other), state.backStack)
   }

   @Test fun navigateBackPopsOnlyTheTopEntry_andStoresThePopReason() {
      val state = newState()
      val navigator = Navigator(state)
      val first = VisitKey("a")
      val second = VisitKey("b")
      navigator.navigateTo(home, home, first)
      navigator.navigateTo(home, first, second)

      assertFalse(navigator.navigateBack(home, first))
      assertEquals(listOf(home, first, second), state.backStack)

      assertTrue(navigator.navigateBack(home, second, PopReason.SAVE))
      assertEquals(PopReason.SAVE, state.popReason)
      assertEquals(listOf(home, first), state.backStack)
   }

   @Test fun navigateBackNeverRemovesTheRoot() {
      val state = newState()
      val navigator = Navigator(state)

      assertFalse(navigator.navigateBack(home, home))
      assertEquals(listOf(home), state.backStack)
   }

   @Test fun systemBackPopsTheVisibleStack_andReturnsFalseAtTheStartRoot() {
      val state = newState()
      val navigator = Navigator(state)
      val visit = VisitKey("a")
      navigator.navigateTo(home, home, visit)
      navigator.navigateBack(home, visit, PopReason.SAVE)
      navigator.navigateTo(home, home, VisitKey("b"))

      assertTrue(navigator.onSystemBack())
      assertEquals(PopReason.CANCEL, state.popReason)
      assertEquals(listOf(home), state.backStack)

      // At the start tab's root the caller finishes the activity.
      assertFalse(navigator.onSystemBack())
      assertEquals(listOf(home), state.backStack)
   }

   @Test fun systemBackOnAnotherTabPopsItsOwnStackFirst() {
      val state = newState()
      val navigator = Navigator(state)
      val homeVisit = VisitKey("h")
      val otherVisit = VisitKey("o")
      navigator.navigateTo(home, home, homeVisit)
      navigator.selectTab(other)
      navigator.navigateTo(other, other, otherVisit)

      assertTrue(navigator.onSystemBack())
      assertSame(other, state.selectedTopLevel)
      assertEquals(listOf(other), state.stackFor(other))
      assertEquals(listOf(home, homeVisit), state.stackFor(home))
   }

   @Test fun systemBackAtAnotherRootReturnsToTheStartTab_withoutClearingStacks() {
      val state = newState()
      val navigator = Navigator(state)
      val homeVisit = VisitKey("h")
      navigator.navigateTo(home, home, homeVisit)

      topLevelKeys.drop(1).forEach { tab ->
         navigator.selectTab(tab)
         assertTrue(navigator.onSystemBack())
         assertSame(home, state.selectedTopLevel)
         assertEquals(listOf(tab), state.stackFor(tab))
         assertEquals(listOf(home, homeVisit), state.backStack)
      }
   }

   @Test fun tabChangeAndBackToStartAreLogged() {
      val state = newState()
      val navigator = Navigator(state)

      navigator.selectTab(other)
      navigator.onSystemBack()

      val logs = ShadowLog.getLogsForTag("<-AppNavigation").map { it.msg }
      assertTrue(logs.any { it.contains("select tab: $other") && it.contains("stack(1)") })
      assertTrue(logs.any { it.contains("back to start from $other") })
   }

   @Test fun rejectedCallbacksDoNotChangeAnExistingSaveReason() {
      val state = newState()
      val navigator = Navigator(state)
      val old = VisitKey("article")
      navigator.navigateTo(home, home, old)
      assertTrue(navigator.navigateBack(home, old, PopReason.SAVE))
      val current = VisitKey("article")
      assertTrue(navigator.navigateTo(home, home, current))
      assertFalse(navigator.navigateBack(home, old, PopReason.CANCEL))
      assertFalse(navigator.navigateTo(home, old, VisitKey("late")))
      assertEquals(PopReason.SAVE, state.popReason)
      assertEquals(listOf(home, current), state.backStack)
   }

   @Test fun rootPopWithSaveReasonIsRejectedWithoutChangingTheReason() {
      val state = newState()
      val navigator = Navigator(state)
      assertFalse(navigator.navigateBack(home, home, PopReason.SAVE))
      assertEquals(PopReason.CANCEL, state.popReason)
      assertEquals(listOf(home), state.backStack)
   }

   @Test fun acceptedCancelAndSystemBackKeepTheirExistingReasonRules() {
      val state = newState()
      val navigator = Navigator(state)
      val visit = VisitKey("article")
      navigator.navigateTo(home, home, visit)
      navigator.navigateBack(home, visit, PopReason.SAVE)
      navigator.navigateTo(home, home, visit.copy(entryId = "next"))
      assertTrue(navigator.navigateBack(home, state.backStack.last(), PopReason.CANCEL))
      assertEquals(PopReason.CANCEL, state.popReason)
      navigator.navigateTo(home, home, visit)
      navigator.navigateBack(home, visit, PopReason.SAVE)
      // Preserve the previous root-Back behavior: it resets CANCEL before returning false.
      assertFalse(navigator.onSystemBack())
      assertEquals(PopReason.CANCEL, state.popReason)
   }

   @Test fun selectingTheCurrentTabDoesNotResetItsHistoryOrPopReason() {
      val state = newState()
      val navigator = Navigator(state)
      val visit = VisitKey("article")
      navigator.navigateTo(home, home, visit)
      navigator.navigateBack(home, visit, PopReason.SAVE)
      navigator.navigateTo(home, home, visit)
      navigator.selectTab(home)
      assertEquals(listOf(home, visit), state.backStack)
      assertEquals(PopReason.SAVE, state.popReason)
   }

   @Test fun initialPushAndPopUseTheExistingLogger() {
      val state = newState()
      val navigator = Navigator(state)
      val visit = VisitKey("article")
      navigator.logStacks("initial")
      navigator.navigateTo(home, home, visit)
      navigator.navigateBack(home, visit)
      val logs = ShadowLog.getLogsForTag("<-AppNavigation").map { it.msg }
      assertTrue(logs.any { it.contains("initial $home") && it.contains("stack(1)") })
      assertTrue(logs.any { it.contains("add: $visit") && it.contains("stack(2)") })
      assertTrue(logs.any { it.contains("pop: $visit") && it.contains("stack(1)") })
   }

}

/*
 * Didaktik und Lernziele
 *
 * Navigator wird mit NavigationState, einfachen Listen und MutableState<TopLevelKey> geprüft.
 * Die ursprünglichen Operationsprüfungen bleiben erhalten: Besitzer- und Besuchs-
 * Guards, Tab-Historien, Root-Schutz, SAVE/CANCEL und System-Back zur Startseite.
 * Hinzu kommen abgewiesene Callbacks nach SAVE, unveränderte Reselect-Regeln
 * und der Nachweis des bestehenden Loggers für Initialzustand, Push und Pop.
 * Reine Zustandsabfragen werden separat in NavigationStateTest geprüft.
 */
