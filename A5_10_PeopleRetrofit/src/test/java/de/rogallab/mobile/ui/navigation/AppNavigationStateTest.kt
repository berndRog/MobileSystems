package de.rogallab.mobile.ui.navigation

import android.app.Application
import androidx.compose.runtime.mutableIntStateOf
import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.ui.navigation.comp.AppNavigationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import java.util.UUID

/** App-independent: uses only topLevelKeys and a local detail key. Identical in every project. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AppNavigationStateTest {

   // Detail destination with a visit id, like ArticleKey, PersonKey or CarKey.
   private data class VisitKey(
      val id: String,
      val entryId: String = UUID.randomUUID().toString(),
   ) : NavKey

   private val home = topLevelKeys.first()
   private val other = topLevelKeys.last()

   // Same structure as rememberAppNavigationState, but with plain lists.
   private fun newState(selectedIndex: Int = 0) = AppNavigationState(
      backStacks = topLevelKeys.associateWith { mutableListOf<NavKey>(it) },
      selectedIndexState = mutableIntStateOf(selectedIndex),
   )

   @Before fun clearLogs() = ShadowLog.clear()

   // Tab tests are skipped in single-tab apps (e.g. A5_10); all other tests always run.
   private fun assumeSeveralTabs() = assumeTrue("needs at least two tabs", topLevelKeys.size >= 2)

   @Test fun startsOnTheStartTab_withOneRootPerStack() {
      val state = newState()

      assertTrue(topLevelKeys.isNotEmpty())
      assertSame(home, state.startTopLevel)
      assertSame(home, state.selectedTopLevel)
      topLevelKeys.forEach { assertEquals(listOf(it), state.stackFor(it)) }
   }

   @Test fun restoredIndexSelectsTheSavedTab() {
      val state = newState(selectedIndex = topLevelKeys.lastIndex)

      assertSame(other, state.selectedTopLevel)
      assertEquals(listOf(other), state.backStack)
   }

   @Test fun tabChangeKeepsTheDetailEntryOfTheOtherStack() {
      assumeSeveralTabs()
      val state = newState()
      val visit = VisitKey("a")

      state.navigateTo(home, home, visit)
      state.selectTab(other)
      assertEquals(listOf(other), state.backStack)

      state.selectTab(home)
      assertEquals(listOf(home, visit), state.backStack)
   }

   @Test fun navigationFromACoveredEntryIsIgnored() {
      val state = newState()
      val first = VisitKey("a")

      assertTrue(state.navigateTo(home, home, first))
      // Second click on the list while the detail is already on top (double click).
      assertFalse(state.navigateTo(home, home, VisitKey("a")))
      assertEquals(listOf(home, first), state.backStack)
   }

   @Test fun lateEffectOfAnOutgoingTab_cannotPushIntoAnyStack() {
      assumeSeveralTabs()
      val state = newState()
      state.selectTab(other)

      // The start root is still top of its own stack, but its tab is no longer selected.
      assertFalse(state.navigateTo(home, home, VisitKey("late")))

      topLevelKeys.forEach { assertEquals(listOf(it), state.stackFor(it)) }
      state.selectTab(home)
      assertEquals(listOf(home), state.backStack)
   }

   @Test fun outgoingDetailEntry_cannotPopAfterTabChange() {
      assumeSeveralTabs()
      val state = newState()
      val visit = VisitKey("a")
      state.navigateTo(home, home, visit)
      state.selectTab(other)

      assertFalse(state.navigateBack(home, visit))
      assertEquals(listOf(home, visit), state.stackFor(home))
   }

   @Test fun isActiveRequiresSelectedOwnerAndTopOfOwnerStack() {
      assumeSeveralTabs()
      val state = newState()
      val visit = VisitKey("a")
      state.navigateTo(home, home, visit)

      assertTrue(state.isActive(home, visit))
      assertFalse(state.isActive(home, home))     // covered
      assertFalse(state.isActive(other, visit))   // wrong owner

      state.selectTab(other)
      assertFalse(state.isActive(home, visit))    // owner not selected
      assertTrue(state.isActive(other, other))
   }

   @Test fun oldVisitCannotCloseAReopenedVisit_andARestoredEqualVisitCanClose() {
      val state = newState()
      val old = VisitKey("a")
      state.navigateTo(home, home, old)
      state.navigateBack(home, old)
      val current = VisitKey("a")
      state.navigateTo(home, home, current)

      assertFalse(state.navigateBack(home, old, PopReason.SAVE))
      assertEquals(PopReason.CANCEL, state.popReason)
      assertEquals(listOf(home, current), state.backStack)
      assertTrue(state.navigateBack(home, current.copy()))
   }

   @Test fun equalKeysInDifferentStacksStillRequireTheSelectedOwner() {
      assumeSeveralTabs()
      val state = newState()
      val visit = VisitKey("a")
      state.navigateTo(home, home, visit)
      state.selectTab(other)
      state.navigateTo(other, other, visit.copy())

      assertFalse(state.navigateBack(home, visit))
      assertEquals(listOf(home, visit), state.stackFor(home))
      assertTrue(state.navigateBack(other, visit.copy()))
      assertEquals(listOf(other), state.backStack)
   }

   @Test fun navigateBackPopsOnlyTheTopEntry_andStoresThePopReason() {
      val state = newState()
      val first = VisitKey("a")
      val second = VisitKey("b")
      state.navigateTo(home, home, first)
      state.navigateTo(home, first, second)

      assertFalse(state.navigateBack(home, first))
      assertEquals(listOf(home, first, second), state.backStack)

      assertTrue(state.navigateBack(home, second, PopReason.SAVE))
      assertEquals(PopReason.SAVE, state.popReason)
      assertEquals(listOf(home, first), state.backStack)
   }

   @Test fun navigateBackNeverRemovesTheRoot() {
      val state = newState()

      assertFalse(state.navigateBack(home, home))
      assertEquals(listOf(home), state.backStack)
   }

   @Test fun systemBackPopsTheVisibleStack_andReturnsFalseAtTheStartRoot() {
      val state = newState()
      val visit = VisitKey("a")
      state.navigateTo(home, home, visit)
      state.navigateBack(home, visit, PopReason.SAVE)
      state.navigateTo(home, home, VisitKey("b"))

      assertTrue(state.onSystemBack())
      assertEquals(PopReason.CANCEL, state.popReason)
      assertEquals(listOf(home), state.backStack)

      // At the start tab's root the caller finishes the activity.
      assertFalse(state.onSystemBack())
      assertEquals(listOf(home), state.backStack)
   }

   @Test fun systemBackOnAnotherTabPopsItsOwnStackFirst() {
      assumeSeveralTabs()
      val state = newState()
      val homeVisit = VisitKey("h")
      val otherVisit = VisitKey("o")
      state.navigateTo(home, home, homeVisit)
      state.selectTab(other)
      state.navigateTo(other, other, otherVisit)

      assertTrue(state.onSystemBack())
      assertSame(other, state.selectedTopLevel)
      assertEquals(listOf(other), state.stackFor(other))
      assertEquals(listOf(home, homeVisit), state.stackFor(home))
   }

   @Test fun systemBackAtAnotherRootReturnsToTheStartTab_withoutClearingStacks() {
      assumeSeveralTabs()
      val state = newState()
      val homeVisit = VisitKey("h")
      state.navigateTo(home, home, homeVisit)

      topLevelKeys.drop(1).forEach { tab ->
         state.selectTab(tab)
         assertTrue(state.onSystemBack())
         assertSame(home, state.selectedTopLevel)
         assertEquals(listOf(tab), state.stackFor(tab))
         assertEquals(listOf(home, homeVisit), state.backStack)
      }
   }

   @Test fun tabChangeAndBackToStartAreLogged() {
      assumeSeveralTabs()
      val state = newState()

      state.selectTab(other)
      state.onSystemBack()

      val logs = ShadowLog.getLogsForTag("<-AppNavigation").map { it.msg }
      assertTrue(logs.any { it.contains("select tab: $other") && it.contains("stack(1)") })
      assertTrue(logs.any { it.contains("back to start from $other") })
   }
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigationState wird ohne Compose-UI, Koin und ViewModels getestet.
 * Statt rememberNavBackStack und rememberSaveable genügen einfache Listen
 * und ein MutableIntState. Der Test kennt nur topLevelKeys und einen eigenen
 * Detail-Key; er ist deshalb in allen Projekten identisch. Tests, die einen
 * Tabwechsel brauchen, werden in Apps mit nur einem Tab (A5_10) übersprungen.
 * Geprüft werden Tabwechsel mit erhaltenen Stacks, Besitzer-Guards (auch für
 * späte Effekte und wertgleiche Keys), PopReason, Root-Schutz, System-Zurück
 * und die Rückkehr zur Startseite.
 */
