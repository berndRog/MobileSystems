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

// The test uses the production decorators and NavDisplay with
// technical TestKeys.
@RunWith(AndroidJUnit4::class)
class NavigationEntriesTest {
   @get:Rule val compose = createComposeRule()

   private lateinit var _state: MultiNavigationState
   private lateinit var _navigator: MultiNavigator
   private var _entries: List<NavEntry<NavKey>> = emptyList()
   private val _provided = mutableSetOf<Pair<TopLevelKey, NavKey>>()
   private val _probes = mutableMapOf<Pair<TopLevelKey, NavKey>, Probe>()
   private val _composed = mutableSetOf<Pair<TopLevelKey, NavKey>>()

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
         _state = rememberMultiNavigationState(topLevelKeys = topLevelKeys)
         _navigator = remember(_state) { MultiNavigator(_state) }
         val decorated = _state.toDecoratedEntries { owner ->
            { key ->
               _provided += owner to key
               NavEntry(key, metadata = mapOf("owner" to owner, "key" to key)) {
                  ProbeContent(owner = owner, key = it)
               }
            }
         }
         SideEffect { _entries = decorated }
         if (render) NavDisplay(entries = decorated, onBack = { _navigator.onSystemBack() })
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
         _probes[slot] = Probe(
            model = model,
            store = store,
            counter = counter,
            scroll = scroll,
            compositionToken = token,
         )
      }
      DisposableEffect(slot) {
         _composed += slot
         onDispose { _composed -= slot }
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
         assertEquals(expected.toList(), _entries.map {
            it.metadata.getValue("owner") to it.metadata.getValue("key")
         })
      }
   }

   @Test fun startAndSelectedStackCompositionReactsToPushPopAndTabChanges_withoutMutations() {
      show()
      assertEntries(FirstKey to FirstKey)
      compose.runOnIdle {
         // The owner-specific provider was already called before the
         // second tab was selected.
         assertTrue(_provided.contains(SecondKey to SecondKey))
         assertEquals(listOf(FirstKey), _state.stackFor(FirstKey))
         assertEquals(listOf(SecondKey), _state.stackFor(SecondKey))
      }
      val news = visit("news")
      change { assertTrue(_navigator.navigateTo(owner = FirstKey, from = FirstKey, destination = news)) }
      assertEntries(FirstKey to FirstKey, FirstKey to news)
      change { _navigator.selectTab(SecondKey) }
      assertEntries(FirstKey to FirstKey, FirstKey to news, SecondKey to SecondKey)
      val saved = visit("saved")
      change { assertTrue(_navigator.navigateTo(owner = SecondKey, from = SecondKey, destination = saved)) }
      assertEntries(FirstKey to FirstKey, FirstKey to news, SecondKey to SecondKey, SecondKey to saved)
      change { assertTrue(_navigator.navigateBack(owner = SecondKey, from = saved)) }
      assertEntries(FirstKey to FirstKey, FirstKey to news, SecondKey to SecondKey)
      change { _navigator.selectTab(FirstKey) }
      assertEntries(FirstKey to FirstKey, FirstKey to news)
      compose.runOnIdle {
         assertEquals(listOf(FirstKey, news), _state.stackFor(FirstKey))
         assertEquals(listOf(SecondKey), _state.stackFor(SecondKey))
         assertEquals(PopReason.CANCEL, _state.popReason)
      }
   }

   @Test fun equalKeysInDifferentStacksKeepTheProviderOfTheirActualOwner() {
      // With identical content keys, check the decorated list directly.
      show(render = false)
      val shared = visit("same")
      change {
         assertTrue(_navigator.navigateTo(owner = FirstKey, from = FirstKey, destination = shared))
         _navigator.selectTab(SecondKey)
         assertTrue(_navigator.navigateTo(owner = SecondKey, from = SecondKey, destination = shared.copy()))
      }
      assertEntries(FirstKey to FirstKey, FirstKey to shared, SecondKey to SecondKey, SecondKey to shared)
      change { _navigator.selectTab(FirstKey) }
      assertEntries(FirstKey to FirstKey, FirstKey to shared)
      compose.runOnIdle {
         assertFalse(_navigator.navigateBack(owner = SecondKey, from = shared))
         assertEquals(listOf(SecondKey, shared), _state.stackFor(SecondKey))
      }
   }

   @Test fun hiddenStackRetainsItsViewModelStoreSaveableStateAndScroll_afterRepeatedTabSwitches() {
      show()
      lateinit var home: Probe
      compose.runOnIdle { home = _probes.getValue(FirstKey to FirstKey) }
      val saved = visit("saved")
      change {
         _navigator.selectTab(SecondKey)
         assertTrue(_navigator.navigateTo(owner = SecondKey, from = SecondKey, destination = saved))
      }
      change { _probes.getValue(SecondKey to saved).counter.intValue = 37 }
      compose.onNodeWithTag(listTag(owner = SecondKey, key = saved)).performScrollToIndex(20)
      lateinit var original: Probe
      compose.runOnIdle {
         original = _probes.getValue(SecondKey to saved)
         assertEquals(20, original.scroll.firstVisibleItemIndex)
         assertNotSame(home.model, original.model)
         assertNotSame(home.store, original.store)
      }
      repeat(3) {
         change { _navigator.selectTab(FirstKey) }
         compose.runOnIdle {
            assertFalse(_composed.contains(SecondKey to saved))
            assertFalse(original.model.cleared)
            assertSame(home.model, _probes.getValue(FirstKey to FirstKey).model)
         }
         change { _navigator.selectTab(SecondKey) }
         compose.runOnIdle {
            val restored = _probes.getValue(SecondKey to saved)
            assertNotSame(original.compositionToken, restored.compositionToken)
            assertSame(original.model, restored.model)
            assertSame(original.store, restored.store)
            assertEquals(37, restored.counter.intValue)
            assertEquals(20, restored.scroll.firstVisibleItemIndex)
            assertEquals(listOf(SecondKey, saved), _state.stackFor(SecondKey))
         }
      }
   }

   @Test fun coveredEntryRestoresItsStateAfterPop_andOnlyPoppedViewModelIsCleared() {
      show()
      val first = visit("first")
      val second = visit("second")
      change { assertTrue(_navigator.navigateTo(owner = FirstKey, from = FirstKey, destination = first)) }
      change { _probes.getValue(FirstKey to first).counter.intValue = 13 }
      compose.onNodeWithTag(listTag(owner = FirstKey, key = first)).performScrollToIndex(12)
      lateinit var previous: Probe
      compose.runOnIdle { previous = _probes.getValue(FirstKey to first) }
      change { assertTrue(_navigator.navigateTo(owner = FirstKey, from = first, destination = second)) }
      lateinit var popped: Probe
      compose.runOnIdle {
         popped = _probes.getValue(FirstKey to second)
         assertNotSame(previous.model, popped.model)
         assertNotSame(previous.store, popped.store)
         assertFalse(previous.model.cleared)
      }
      change { assertTrue(_navigator.navigateBack(owner = FirstKey, from = second, reason = PopReason.SAVE)) }
      compose.runOnIdle {
         val restored = _probes.getValue(FirstKey to first)
         assertSame(previous.model, restored.model)
         assertEquals(13, restored.counter.intValue)
         assertEquals(12, restored.scroll.firstVisibleItemIndex)
         assertFalse(previous.model.cleared)
         assertTrue(popped.model.cleared)
         assertEquals(PopReason.SAVE, _state.popReason)
      }
      val nextVisit = first.copy(entryId = "new-visit")
      change { assertTrue(_navigator.navigateBack(owner = FirstKey, from = first)) }
      compose.runOnIdle { assertTrue(previous.model.cleared) }
      change { assertTrue(_navigator.navigateTo(owner = FirstKey, from = FirstKey, destination = nextVisit)) }
      compose.runOnIdle {
         val fresh = _probes.getValue(FirstKey to nextVisit)
         assertNotSame(previous.model, fresh.model)
         assertEquals(0, fresh.counter.intValue)
         assertEquals(0, fresh.scroll.firstVisibleItemIndex)
      }
   }
   @Test fun thirdHistoryKeepsItsDecoratorsWhileOnlyPeopleAndCarsAreDisplayed() {
      show()
      compose.runOnIdle {
         topLevelKeys.forEach { assertTrue(_provided.contains(it to it)) }
      }
      val car = DetailKey(id = "car")
      val drive = DetailKey(id = "drive")
      change {
         _navigator.selectTab(SecondKey)
         assertTrue(_navigator.navigateTo(owner = SecondKey, from = SecondKey, destination = car))
      }
      change { _probes.getValue(SecondKey to car).counter.intValue = 41 }
      compose.onNodeWithTag(listTag(owner = SecondKey, key = car)).performScrollToIndex(20)
      lateinit var carProbe: Probe
      compose.runOnIdle { carProbe = _probes.getValue(SecondKey to car) }
      change {
         _navigator.selectTab(ThirdKey)
         assertTrue(_navigator.navigateTo(owner = ThirdKey, from = ThirdKey, destination = drive))
      }
      change { _probes.getValue(ThirdKey to drive).counter.intValue = 73 }
      compose.onNodeWithTag(listTag(owner = ThirdKey, key = drive)).performScrollToIndex(30)
      lateinit var driveProbe: Probe
      compose.runOnIdle {
         driveProbe = _probes.getValue(ThirdKey to drive)
         assertNotSame(carProbe.store, driveProbe.store)
      }
      repeat(3) {
         change { _navigator.selectTab(FirstKey) }
         assertEntries(FirstKey to FirstKey)
         compose.runOnIdle {
            assertFalse(_composed.contains(SecondKey to car))
            assertFalse(_composed.contains(ThirdKey to drive))
         }
         change { _navigator.selectTab(SecondKey) }
         assertEntries(FirstKey to FirstKey, SecondKey to SecondKey, SecondKey to car)
         compose.runOnIdle {
            val current = _probes.getValue(SecondKey to car)
            assertSame(carProbe.store, current.store)
            assertSame(carProbe.model, current.model)
            assertEquals(41, current.counter.intValue)
            assertEquals(20, current.scroll.firstVisibleItemIndex)
            assertFalse(driveProbe.model.cleared)
         }
         change { _navigator.selectTab(ThirdKey) }
         assertEntries(FirstKey to FirstKey, ThirdKey to ThirdKey, ThirdKey to drive)
         compose.runOnIdle {
            val current = _probes.getValue(ThirdKey to drive)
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
 * Test notes
 *
 * Metadata of the test provider makes the owner and the entry order visible.
 * The tests compare the ViewModelStore, the ViewModel instance,
 * the saveable state and the scroll position of a visit before and after
 * the tab change. A new composition token shows that the content was
 * composed again. The pop check observes onCleared. After a new visit,
 * counter and scroll position start at zero again. Equal keys in different
 * back stacks are checked directly in the decorated list.
 */
