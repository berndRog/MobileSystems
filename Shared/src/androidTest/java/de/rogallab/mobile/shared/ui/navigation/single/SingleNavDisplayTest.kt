package de.rogallab.mobile.shared.ui.navigation.single

import android.app.Activity
import androidx.activity.compose.LocalActivity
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
import androidx.test.espresso.Espresso.pressBackUnconditionally
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Der Test verwendet den produktiven SingleNavDisplay und seine
// Decorators mit technischen TestKeys.
@RunWith(AndroidJUnit4::class)
class SingleNavDisplayTest {
   @get:Rule val compose = createComposeRule()

   private lateinit var activity: Activity
   private lateinit var state: SingleNavigationState
   private lateinit var navigator: SingleNavigator
   private val probes = mutableMapOf<NavKey, Probe>()
   private val composed = mutableSetOf<NavKey>()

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


   private fun show() {
      compose.setContent {
         activity = checkNotNull(LocalActivity.current)
         state = rememberSingleNavigationState(startKey = RootKey)
         navigator = remember(state) { SingleNavigator(state) }
         SingleNavDisplay(
            navState = state,
            onSystemBack = navigator::onSystemBack,
            animationDuration = 10,
            entryProvider = { key -> NavEntry(key) { ProbeContent(it) } },
         )
      }
      compose.waitForIdle()
   }

   @Composable
   private fun ProbeContent(key: NavKey) {
      val model = viewModel { EntryModel() }
      val store = checkNotNull(LocalViewModelStoreOwner.current).viewModelStore
      val counter = rememberSaveable { mutableIntStateOf(0) }
      val scroll = rememberLazyListState()
      val token = remember { Any() }
      SideEffect {
         probes[key] = Probe(
            model = model,
            store = store,
            counter = counter,
            scroll = scroll,
            compositionToken = token,
         )
      }
      DisposableEffect(key) {
         composed += key
         onDispose { composed -= key }
      }
      Column(Modifier.fillMaxSize()) {
         Text("Count: ${counter.intValue}")
         LazyColumn(
            state = scroll,
            modifier = Modifier.weight(1f).testTag(listTag(key)),
         ) {
            items(100) { Text("Row $it") }
         }
      }
   }

   private fun listTag(key: NavKey) = "list:$key"

   private fun change(action: () -> Unit) {
      compose.runOnIdle(action)
      compose.waitForIdle()
   }

   @Test fun systemBackAtRootFinishesActivityAndKeepsRoot() {
      show()

      pressBackUnconditionally()
      val instrumentation = InstrumentationRegistry.getInstrumentation()
      instrumentation.waitForIdleSync()
      instrumentation.runOnMainSync {
         assertTrue(activity.isFinishing || activity.isDestroyed)
         assertEquals(listOf(RootKey), state.backStack)
      }
   }

   @Test fun listKeepsItsViewModelStoreSaveableStateAndScrollAcrossDetailVisits() {
      show()
      change { probes.getValue(RootKey).counter.intValue = 37 }
      compose.onNodeWithTag(listTag(RootKey)).performScrollToIndex(20)
      lateinit var original: Probe
      compose.runOnIdle {
         original = probes.getValue(RootKey)
         assertEquals(20, original.scroll.firstVisibleItemIndex)
      }
      repeat(3) {
         val visit = DetailKey(entityId = "same")
         change {
            assertTrue(navigator.navigateTo(from = RootKey, destination = visit))
         }
         lateinit var detail: Probe
         compose.runOnIdle {
            detail = probes.getValue(visit)
            assertFalse(composed.contains(RootKey))
            assertFalse(original.model.cleared)
            assertNotSame(original.store, detail.store)
         }
         change { assertTrue(navigator.navigateBack(from = visit)) }
         compose.runOnIdle {
            val restored = probes.getValue(RootKey)
            assertNotSame(original.compositionToken, restored.compositionToken)
            assertSame(original.model, restored.model)
            assertSame(original.store, restored.store)
            assertEquals(37, restored.counter.intValue)
            assertEquals(20, restored.scroll.firstVisibleItemIndex)
            assertFalse(original.model.cleared)
            assertTrue(detail.model.cleared)
            assertEquals(listOf(RootKey), state.backStack)
         }
      }
   }

   @Test fun coveredPersonRestoresItsState_andOnlyPoppedVisitsReleaseTheirViewModelStores() {
      show()
      val first = DetailKey(entityId = "same")
      val second = DetailKey(entityId = "same")
      change { assertTrue(navigator.navigateTo(from = RootKey, destination = first)) }
      change { probes.getValue(first).counter.intValue = 13 }
      compose.onNodeWithTag(listTag(first)).performScrollToIndex(12)
      lateinit var covered: Probe
      compose.runOnIdle { covered = probes.getValue(first) }
      change { assertTrue(navigator.navigateTo(from = first, destination = second)) }
      lateinit var popped: Probe
      compose.runOnIdle {
         popped = probes.getValue(second)
         assertFalse(composed.contains(first))
         assertFalse(covered.model.cleared)
         assertNotSame(covered.model, popped.model)
         assertNotSame(covered.store, popped.store)
      }
      change {
         assertTrue(navigator.navigateBack(from = second, reason = PopReason.SAVE))
      }
      compose.runOnIdle {
         val restored = probes.getValue(first)
         assertNotSame(covered.compositionToken, restored.compositionToken)
         assertSame(covered.model, restored.model)
         assertSame(covered.store, restored.store)
         assertEquals(13, restored.counter.intValue)
         assertEquals(12, restored.scroll.firstVisibleItemIndex)
         assertFalse(covered.model.cleared)
         assertTrue(popped.model.cleared)
         assertEquals(PopReason.SAVE, state.popReason)
         assertEquals(listOf(RootKey, first), state.backStack)
      }
      change { assertTrue(navigator.navigateBack(from = first)) }
      compose.runOnIdle { assertTrue(covered.model.cleared) }
      val next = DetailKey(entityId = "same")
      change { assertTrue(navigator.navigateTo(from = RootKey, destination = next)) }
      compose.runOnIdle {
         val fresh = probes.getValue(next)
         assertNotEquals(first.entryId, next.entryId)
         assertNotSame(covered.model, fresh.model)
         assertNotSame(covered.store, fresh.store)
         assertEquals(0, fresh.counter.intValue)
         assertEquals(0, fresh.scroll.firstVisibleItemIndex)
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * Die Tests verwenden SingleNavDisplay samt produktiver Decorators. Verlässt
 * ein verdeckter Entry die Composition, behält er seinen ViewModelStore
 * und Saveable State einschließlich der Scrollposition. Pop gibt den Store
 * frei. Ein neuer Visit für dieselbe fachliche ID erhält ein neues ViewModel.
 */
