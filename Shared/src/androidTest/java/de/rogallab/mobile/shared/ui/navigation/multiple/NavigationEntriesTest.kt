package de.rogallab.mobile.shared.ui.navigation.multiple

import de.rogallab.mobile.shared.ui.navigation.PopReason
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

// Produktive Decorators und NavDisplay unter Compose, ohne fachliche ViewModels oder I/O.
@RunWith(AndroidJUnit4::class)
class NavigationEntriesTest {
   @get:Rule val compose = createComposeRule()

   private lateinit var state: MultiNavigationState
   private lateinit var navigator: MultiNavigator
   private var entries: List<NavEntry<NavKey>> = emptyList()
   private val provided = mutableSetOf<Pair<TopLevelKey, NavKey>>()
   private val probes = mutableMapOf<Pair<TopLevelKey, NavKey>, Probe>()
   private val composed = mutableSetOf<Pair<TopLevelKey, NavKey>>()

   private class EntryModel : ViewModel() {
      var cleared = false
      override fun onCleared() { cleared = true }
   }

   private data class Probe(
      val model: EntryModel,
      val store: ViewModelStore,
      val counter: MutableIntState,
      val scroll: LazyListState,
      val compositionToken: Any,
   )

   private fun visit(id: String) = DetailKey(id = id)

   private fun show(render: Boolean = true) {
      compose.setContent {
         state = rememberMultiNavigationState(topLevelKeys = topLevelKeys)
         navigator = remember(state) { MultiNavigator(state) }
         val decorated = state.toDecoratedEntries { owner ->
            { key ->
               provided += owner to key
               NavEntry(key, metadata = mapOf("owner" to owner, "key" to key)) {
                  ProbeContent(owner = owner, key = it)
               }
            }
         }
         SideEffect { entries = decorated }
         if (render) NavDisplay(entries = decorated, onBack = { navigator.onSystemBack() })
      }
      compose.waitForIdle()
   }

   @Composable
   private fun ProbeContent(
      owner: TopLevelKey,
      key: NavKey,
   ) {
      val model = viewModel { EntryModel() }
      val store = checkNotNull(LocalViewModelStoreOwner.current).viewModelStore
      val counter = rememberSaveable { mutableIntStateOf(0) }
      val scroll = rememberLazyListState()
      val token = remember { Any() }
      val slot = owner to key
      SideEffect {
         probes[slot] = Probe(
            model = model,
            store = store,
            counter = counter,
            scroll = scroll,
            compositionToken = token,
         )
      }
      DisposableEffect(slot) {
         composed += slot
         onDispose { composed -= slot }
      }
      Column(Modifier.fillMaxSize()) {
         Text("Count: ${counter.intValue}")
         LazyColumn(
            state = scroll,
            modifier = Modifier.weight(1f).testTag(listTag(owner = owner, key = key)),
         ) {
            items(100) { Text("Row $it") }
         }
      }
   }

   private fun listTag(
      owner: TopLevelKey,
      key: NavKey,
   ) = "list:$owner:$key"

   private fun change(action: () -> Unit) {
      compose.runOnIdle(action)
      compose.waitForIdle()
   }

   private fun assertEntries(vararg expected: Pair<TopLevelKey, NavKey>) {
      compose.runOnIdle {
         assertEquals(expected.toList(), entries.map {
            it.metadata.getValue("owner") to it.metadata.getValue("key")
         })
      }
   }

   @Test fun startAndSelectedStackCompositionReactsToPushPopAndTabChanges_withoutMutations() {
      show()
      assertEntries(FirstKey to FirstKey)
      compose.runOnIdle {
         // Der verdeckte Backstack besitzt bereits vor seiner ersten Auswahl eigene dekorierte Entries.
         assertTrue(provided.contains(SecondKey to SecondKey))
         assertEquals(listOf(FirstKey), state.stackFor(FirstKey))
         assertEquals(listOf(SecondKey), state.stackFor(SecondKey))
      }
      val news = visit("news")
      change { assertTrue(navigator.navigateTo(owner = FirstKey, from = FirstKey, destination = news)) }
      assertEntries(FirstKey to FirstKey, FirstKey to news)
      change { navigator.selectTab(SecondKey) }
      assertEntries(FirstKey to FirstKey, FirstKey to news, SecondKey to SecondKey)
      val saved = visit("saved")
      change { assertTrue(navigator.navigateTo(owner = SecondKey, from = SecondKey, destination = saved)) }
      assertEntries(FirstKey to FirstKey, FirstKey to news, SecondKey to SecondKey, SecondKey to saved)
      change { assertTrue(navigator.navigateBack(owner = SecondKey, from = saved)) }
      assertEntries(FirstKey to FirstKey, FirstKey to news, SecondKey to SecondKey)
      change { navigator.selectTab(FirstKey) }
      assertEntries(FirstKey to FirstKey, FirstKey to news)
      compose.runOnIdle {
         assertEquals(listOf(FirstKey, news), state.stackFor(FirstKey))
         assertEquals(listOf(SecondKey), state.stackFor(SecondKey))
         assertEquals(PopReason.CANCEL, state.popReason)
      }
   }

   @Test fun equalKeysInDifferentStacksKeepTheProviderOfTheirActualOwner() {
      // Dekorierte Ausgabe direkt prüfen: Doppelte Content-Keys werden nicht als eine UI-Szene dargestellt.
      show(render = false)
      val shared = visit("same")
      change {
         assertTrue(navigator.navigateTo(owner = FirstKey, from = FirstKey, destination = shared))
         navigator.selectTab(SecondKey)
         assertTrue(navigator.navigateTo(owner = SecondKey, from = SecondKey, destination = shared.copy()))
      }
      assertEntries(FirstKey to FirstKey, FirstKey to shared, SecondKey to SecondKey, SecondKey to shared)
      change { navigator.selectTab(FirstKey) }
      assertEntries(FirstKey to FirstKey, FirstKey to shared)
      compose.runOnIdle {
         assertFalse(navigator.navigateBack(owner = SecondKey, from = shared))
         assertEquals(listOf(SecondKey, shared), state.stackFor(SecondKey))
      }
   }

   @Test fun hiddenStackRetainsItsViewModelStoreSaveableStateAndScroll_afterRepeatedTabSwitches() {
      show()
      lateinit var home: Probe
      compose.runOnIdle { home = probes.getValue(FirstKey to FirstKey) }
      val saved = visit("saved")
      change {
         navigator.selectTab(SecondKey)
         assertTrue(navigator.navigateTo(owner = SecondKey, from = SecondKey, destination = saved))
      }
      change { probes.getValue(SecondKey to saved).counter.intValue = 37 }
      compose.onNodeWithTag(listTag(owner = SecondKey, key = saved)).performScrollToIndex(20)
      lateinit var original: Probe
      compose.runOnIdle {
         original = probes.getValue(SecondKey to saved)
         assertEquals(20, original.scroll.firstVisibleItemIndex)
         assertNotSame(home.model, original.model)
         assertNotSame(home.store, original.store)
      }
      repeat(3) {
         change { navigator.selectTab(FirstKey) }
         compose.runOnIdle {
            assertFalse(composed.contains(SecondKey to saved))
            assertFalse(original.model.cleared)
            assertSame(home.model, probes.getValue(FirstKey to FirstKey).model)
         }
         change { navigator.selectTab(SecondKey) }
         compose.runOnIdle {
            val restored = probes.getValue(SecondKey to saved)
            assertNotSame(original.compositionToken, restored.compositionToken)
            assertSame(original.model, restored.model)
            assertSame(original.store, restored.store)
            assertEquals(37, restored.counter.intValue)
            assertEquals(20, restored.scroll.firstVisibleItemIndex)
            assertEquals(listOf(SecondKey, saved), state.stackFor(SecondKey))
         }
      }
   }

   @Test fun coveredEntryRestoresItsStateAfterPop_andOnlyPoppedViewModelIsCleared() {
      show()
      val first = visit("first")
      val second = visit("second")
      change { assertTrue(navigator.navigateTo(owner = FirstKey, from = FirstKey, destination = first)) }
      change { probes.getValue(FirstKey to first).counter.intValue = 13 }
      compose.onNodeWithTag(listTag(owner = FirstKey, key = first)).performScrollToIndex(12)
      lateinit var previous: Probe
      compose.runOnIdle { previous = probes.getValue(FirstKey to first) }
      change { assertTrue(navigator.navigateTo(owner = FirstKey, from = first, destination = second)) }
      lateinit var popped: Probe
      compose.runOnIdle {
         popped = probes.getValue(FirstKey to second)
         assertNotSame(previous.model, popped.model)
         assertNotSame(previous.store, popped.store)
         assertFalse(previous.model.cleared)
      }
      change { assertTrue(navigator.navigateBack(owner = FirstKey, from = second, reason = PopReason.SAVE)) }
      compose.runOnIdle {
         val restored = probes.getValue(FirstKey to first)
         assertSame(previous.model, restored.model)
         assertEquals(13, restored.counter.intValue)
         assertEquals(12, restored.scroll.firstVisibleItemIndex)
         assertFalse(previous.model.cleared)
         assertTrue(popped.model.cleared)
         assertEquals(PopReason.SAVE, state.popReason)
      }
      val nextVisit = first.copy(entryId = "new-visit")
      change { assertTrue(navigator.navigateBack(owner = FirstKey, from = first)) }
      compose.runOnIdle { assertTrue(previous.model.cleared) }
      change { assertTrue(navigator.navigateTo(owner = FirstKey, from = FirstKey, destination = nextVisit)) }
      compose.runOnIdle {
         val fresh = probes.getValue(FirstKey to nextVisit)
         assertNotSame(previous.model, fresh.model)
         assertEquals(0, fresh.counter.intValue)
         assertEquals(0, fresh.scroll.firstVisibleItemIndex)
      }
   }
   @Test fun thirdHistoryKeepsItsDecoratorsWhileOnlyPeopleAndCarsAreDisplayed() {
      show()
      compose.runOnIdle {
         topLevelKeys.forEach { assertTrue(provided.contains(it to it)) }
      }
      val car = DetailKey(id = "car")
      val drive = DetailKey(id = "drive")
      change {
         navigator.selectTab(SecondKey)
         assertTrue(navigator.navigateTo(owner = SecondKey, from = SecondKey, destination = car))
      }
      change { probes.getValue(SecondKey to car).counter.intValue = 41 }
      compose.onNodeWithTag(listTag(owner = SecondKey, key = car)).performScrollToIndex(20)
      lateinit var carProbe: Probe
      compose.runOnIdle { carProbe = probes.getValue(SecondKey to car) }
      change {
         navigator.selectTab(ThirdKey)
         assertTrue(navigator.navigateTo(owner = ThirdKey, from = ThirdKey, destination = drive))
      }
      change { probes.getValue(ThirdKey to drive).counter.intValue = 73 }
      compose.onNodeWithTag(listTag(owner = ThirdKey, key = drive)).performScrollToIndex(30)
      lateinit var driveProbe: Probe
      compose.runOnIdle {
         driveProbe = probes.getValue(ThirdKey to drive)
         assertNotSame(carProbe.store, driveProbe.store)
      }
      repeat(3) {
         change { navigator.selectTab(FirstKey) }
         assertEntries(FirstKey to FirstKey)
         compose.runOnIdle {
            assertFalse(composed.contains(SecondKey to car))
            assertFalse(composed.contains(ThirdKey to drive))
         }
         change { navigator.selectTab(SecondKey) }
         assertEntries(FirstKey to FirstKey, SecondKey to SecondKey, SecondKey to car)
         compose.runOnIdle {
            val current = probes.getValue(SecondKey to car)
            assertSame(carProbe.store, current.store)
            assertSame(carProbe.model, current.model)
            assertEquals(41, current.counter.intValue)
            assertEquals(20, current.scroll.firstVisibleItemIndex)
            assertFalse(driveProbe.model.cleared)
         }
         change { navigator.selectTab(ThirdKey) }
         assertEntries(FirstKey to FirstKey, ThirdKey to ThirdKey, ThirdKey to drive)
         compose.runOnIdle {
            val current = probes.getValue(ThirdKey to drive)
            assertSame(driveProbe.store, current.store)
            assertSame(driveProbe.model, current.model)
            assertEquals(73, current.counter.intValue)
            assertEquals(30, current.scroll.firstVisibleItemIndex)
            assertFalse(carProbe.model.cleared)
         }
      }
   }

}

/*
 * Didaktik und Lernziele
 *
 * Diese Compose-Tests verwenden die produktive Extension mit ihren echten
 * Decorators und NavDisplay. Metadaten des Test-Providers machen Besitzer und
 * Eintragsreihenfolge sichtbar, ohne Produktivschnittstellen für Tests einzuführen.
 * Ein wirklich aus der Komposition entfernter Entry erhält beim Wiederanzeigen
 * denselben ViewModelStore und Saveable State einschließlich LazyList-Position.
 * Erst Pop räumt sein ViewModel auf; ein neuer Besuch startet mit frischem Zustand.
 * Gleiche Keys in verschiedenen Stacks behalten getrennte Provider-Besitzer.
 * Der Test dieses Falls untersucht die dekorierte Liste, nicht doppelte UI-Szenen.
 */
