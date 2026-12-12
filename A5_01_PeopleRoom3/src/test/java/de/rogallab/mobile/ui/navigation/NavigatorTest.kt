package de.rogallab.mobile.ui.navigation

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
class NavigatorTest {
   private val state = NavigationState(
      mutableBackStack = mutableStateListOf<NavKey>(PeopleKey),
   )
   private val navigator = Navigator(state)

   @Before fun clearLogs() = ShadowLog.clear()

   @Test fun pushAndSavePopChangeOnlyTheAcceptedVisit() {
      val visit = PersonKey(personId = "person")
      assertTrue(navigator.navigateTo(from = PeopleKey, destination = visit))
      assertEquals(listOf(PeopleKey, visit), state.backStack)
      assertTrue(navigator.navigateBack(from = visit, reason = PopReason.SAVE))
      assertEquals(listOf(PeopleKey), state.backStack)
      assertEquals(PopReason.SAVE, state.popReason)
   }

   @Test fun coveredCallbacksCannotPushOrPop_andDoNotChangeSaveReason() {
      val first = PersonKey(personId = "first")
      val second = PersonKey(personId = "second")
      assertTrue(navigator.navigateTo(from = PeopleKey, destination = first))
      assertTrue(navigator.navigateTo(from = first, destination = second))
      state.popReason = PopReason.SAVE
      assertFalse(navigator.navigateTo(from = first, destination = PersonKey()))
      assertFalse(navigator.navigateBack(from = first, reason = PopReason.CANCEL))
      assertFalse(navigator.navigateTo(from = PeopleKey, destination = PersonKey()))
      assertEquals(listOf(PeopleKey, first, second), state.backStack)
      assertEquals(PopReason.SAVE, state.popReason)
   }

   @Test fun duplicatePushAndPopFromANoLongerActiveEntryAreRejected() {
      val first = PersonKey(personId = "person")
      assertTrue(navigator.navigateTo(from = PeopleKey, destination = first))
      assertFalse(navigator.navigateTo(from = PeopleKey, destination = PersonKey()))
      assertTrue(navigator.navigateBack(from = first, reason = PopReason.SAVE))
      assertFalse(navigator.navigateBack(from = first, reason = PopReason.CANCEL))
      assertEquals(listOf(PeopleKey), state.backStack)
      assertEquals(PopReason.SAVE, state.popReason)
   }

   @Test fun oldVisitCannotCloseReopenedPerson_butItsRestoredCurrentKeyCan() {
      val old = PersonKey(personId = "same")
      assertTrue(navigator.navigateTo(from = PeopleKey, destination = old))
      assertTrue(navigator.navigateBack(from = old))
      val current = PersonKey(personId = "same")
      assertTrue(navigator.navigateTo(from = PeopleKey, destination = current))
      assertFalse(navigator.navigateBack(from = old, reason = PopReason.SAVE))
      assertFalse(navigator.navigateTo(from = old, destination = PersonKey()))
      assertEquals(PopReason.CANCEL, state.popReason)
      assertEquals(listOf(PeopleKey, current), state.backStack)
      val restored = Json.decodeFromString<PersonKey>(Json.encodeToString(current))
      assertTrue(navigator.navigateBack(from = restored, reason = PopReason.SAVE))
      assertEquals(listOf(PeopleKey), state.backStack)
   }

   @Test fun cancelPopReturnsToTheCoveredVisit_andSetsCancelOnlyWhenAccepted() {
      val first = PersonKey(personId = "first")
      val second = PersonKey(personId = "second")
      assertTrue(navigator.navigateTo(from = PeopleKey, destination = first))
      assertTrue(navigator.navigateTo(from = first, destination = second))
      state.popReason = PopReason.SAVE
      assertTrue(navigator.navigateBack(from = second))
      assertEquals(listOf(PeopleKey, first), state.backStack)
      assertEquals(PopReason.CANCEL, state.popReason)
      assertTrue(state.isActive(first))
   }

   @Test fun rootPopWithEitherReasonIsRejectedWithoutChangingTheReason() {
      for (existing in PopReason.entries) {
         for (requested in PopReason.entries) {
            state.popReason = existing
            assertFalse(navigator.navigateBack(from = PeopleKey, reason = requested))
            assertEquals(listOf(PeopleKey), state.backStack)
            assertEquals(existing, state.popReason)
         }
      }
   }

   @Test fun systemBackPopsWithCancel_thenReturnsFalseWithoutChangingTheRootOrReason() {
      val visit = PersonKey(personId = "person")
      assertTrue(navigator.navigateTo(from = PeopleKey, destination = visit))
      state.popReason = PopReason.SAVE
      assertTrue(navigator.onSystemBack())
      assertEquals(listOf(PeopleKey), state.backStack)
      assertEquals(PopReason.CANCEL, state.popReason)
      for (reason in PopReason.entries) {
         state.popReason = reason
         assertFalse(navigator.onSystemBack())
         assertEquals(listOf(PeopleKey), state.backStack)
         assertEquals(reason, state.popReason)
      }
   }

   @Test fun initialPushAndPopUseTheExistingLogger() {
      navigator.logStack("initial")
      val visit = PersonKey(personId = "person")
      assertTrue(navigator.navigateTo(from = PeopleKey, destination = visit))
      assertTrue(navigator.navigateBack(from = visit))
      val logs = ShadowLog.getLogsForTag("<-AppNavigation").map { it.msg }
      assertTrue(logs.any { it.contains("initial: PeopleKey") && it.contains("stack(1)") })
      assertTrue(logs.any { it.contains("add:") && it.contains(visit.entryId) && it.contains("stack(2)") })
      assertTrue(logs.any { it.contains("pop:") && it.contains(visit.entryId) && it.contains("stack(1)") })
   }
}

/*
 * Didaktik und Lernziele
 *
 * Der Navigator besitzt Regeln, keine fachlichen Speicher- oder Bildoperationen.
 * Tests prüfen Callbacks zum Ausführungszeitpunkt, Root-Schutz und Logging.
 * Anders als bei mehreren Backstacks verändert System Back an der Wurzel
 * weder Stack noch PopReason und meldet false an die Darstellung zurück.
 */
