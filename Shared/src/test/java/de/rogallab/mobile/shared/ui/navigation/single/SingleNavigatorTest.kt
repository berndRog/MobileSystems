package de.rogallab.mobile.shared.ui.navigation.single

import de.rogallab.mobile.shared.ui.navigation.PopReason
import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SingleNavigatorTest {
   private val state = SingleNavigationState(
      mutableBackStack = mutableStateListOf<NavKey>(RootKey),
   )
   private val navigator = SingleNavigator(state)

   @Before fun clearLogs() = ShadowLog.clear()

   @Test fun pushAndSavePopChangeOnlyTheAcceptedVisit() {
      val visit = DetailKey(entityId = "person")
      assertTrue(navigator.navigateTo(from = RootKey, destination = visit))
      assertEquals(listOf(RootKey, visit), state.backStack)
      assertTrue(navigator.navigateBack(from = visit, reason = PopReason.SAVE))
      assertEquals(listOf(RootKey), state.backStack)
      assertEquals(PopReason.SAVE, state.popReason)
   }

   @Test fun coveredCallbacksCannotPushOrPop_andDoNotChangeSaveReason() {
      val first = DetailKey(entityId = "first")
      val second = DetailKey(entityId = "second")
      assertTrue(navigator.navigateTo(from = RootKey, destination = first))
      assertTrue(navigator.navigateTo(from = first, destination = second))
      state.popReason = PopReason.SAVE
      assertFalse(navigator.navigateTo(from = first, destination = DetailKey()))
      assertFalse(navigator.navigateBack(from = first, reason = PopReason.CANCEL))
      assertFalse(navigator.navigateTo(from = RootKey, destination = DetailKey()))
      assertEquals(listOf(RootKey, first, second), state.backStack)
      assertEquals(PopReason.SAVE, state.popReason)
   }

   @Test fun duplicatePushAndPopFromANoLongerActiveEntryAreRejected() {
      val first = DetailKey(entityId = "person")
      assertTrue(navigator.navigateTo(from = RootKey, destination = first))
      assertFalse(navigator.navigateTo(from = RootKey, destination = DetailKey()))
      assertTrue(navigator.navigateBack(from = first, reason = PopReason.SAVE))
      assertFalse(navigator.navigateBack(from = first, reason = PopReason.CANCEL))
      assertEquals(listOf(RootKey), state.backStack)
      assertEquals(PopReason.SAVE, state.popReason)
   }

   @Test fun oldVisitCannotCloseReopenedPerson_butItsRestoredCurrentKeyCan() {
      val old = DetailKey(entityId = "same")
      assertTrue(navigator.navigateTo(from = RootKey, destination = old))
      assertTrue(navigator.navigateBack(from = old))
      val current = DetailKey(entityId = "same")
      assertTrue(navigator.navigateTo(from = RootKey, destination = current))
      assertFalse(navigator.navigateBack(from = old, reason = PopReason.SAVE))
      assertFalse(navigator.navigateTo(from = old, destination = DetailKey()))
      assertEquals(PopReason.CANCEL, state.popReason)
      assertEquals(listOf(RootKey, current), state.backStack)
      val restored = Json.decodeFromString<DetailKey>(Json.encodeToString(current))
      assertTrue(navigator.navigateBack(from = restored, reason = PopReason.SAVE))
      assertEquals(listOf(RootKey), state.backStack)
   }

   @Test fun cancelPopReturnsToTheCoveredVisit_andSetsCancelOnlyWhenAccepted() {
      val first = DetailKey(entityId = "first")
      val second = DetailKey(entityId = "second")
      assertTrue(navigator.navigateTo(from = RootKey, destination = first))
      assertTrue(navigator.navigateTo(from = first, destination = second))
      state.popReason = PopReason.SAVE
      assertTrue(navigator.navigateBack(from = second))
      assertEquals(listOf(RootKey, first), state.backStack)
      assertEquals(PopReason.CANCEL, state.popReason)
      assertTrue(state.isActive(first))
   }

   @Test fun rootPopWithEitherReasonIsRejectedWithoutChangingTheReason() {
      for (existing in PopReason.entries) {
         for (requested in PopReason.entries) {
            state.popReason = existing
            assertFalse(navigator.navigateBack(from = RootKey, reason = requested))
            assertEquals(listOf(RootKey), state.backStack)
            assertEquals(existing, state.popReason)
         }
      }
   }

   @Test fun systemBackPopsWithCancel_thenReturnsFalseWithoutChangingTheRootOrReason() {
      val visit = DetailKey(entityId = "person")
      assertTrue(navigator.navigateTo(from = RootKey, destination = visit))
      state.popReason = PopReason.SAVE
      assertTrue(navigator.onSystemBack())
      assertEquals(listOf(RootKey), state.backStack)
      assertEquals(PopReason.CANCEL, state.popReason)
      for (reason in PopReason.entries) {
         state.popReason = reason
         assertFalse(navigator.onSystemBack())
         assertEquals(listOf(RootKey), state.backStack)
         assertEquals(reason, state.popReason)
      }
   }

   @Test fun initialPushAndPopUseTheExistingLogger() {
      navigator.logStack("initial")
      val visit = DetailKey(entityId = "person")
      assertTrue(navigator.navigateTo(from = RootKey, destination = visit))
      assertTrue(navigator.navigateBack(from = visit))
      val logs = ShadowLog.getLogsForTag("<-AppNavigation").map { it.msg }
      assertTrue(logs.any { it.contains("initial: RootKey") && it.contains("stack(1)") })
      assertTrue(logs.any { it.contains("add:") && it.contains(visit.entryId) && it.contains("stack(2)") })
      assertTrue(logs.any { it.contains("pop:") && it.contains(visit.entryId) && it.contains("stack(1)") })
   }
}

/*
 * Didaktik und Lernziele
 *
 * Der SingleNavigator besitzt Regeln,
 * keine fachlichen Speicher- oder Bildoperationen.
 * Tests prüfen Callbacks zum Ausführungszeitpunkt, Root-Schutz und Logging.
 * Anders als bei mehreren Backstacks verändert System Back an der Wurzel weder
 * Stack noch PopReason und meldet false an die Darstellung zurück.
 */
