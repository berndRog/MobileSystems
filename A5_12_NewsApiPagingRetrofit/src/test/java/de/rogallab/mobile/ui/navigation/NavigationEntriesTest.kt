package de.rogallab.mobile.ui.navigation

import de.rogallab.mobile.shared.ui.navigation.PopReason
import android.app.Application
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
import de.rogallab.mobile.domain.entities.Article
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Production decorators and NavDisplay under Compose, without feature ViewModels or I/O.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class NavigationEntriesTest {
   @get:Rule val compose = createComposeRule()

   private lateinit var state: NavigationState
   private lateinit var navigator: Navigator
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

   private fun visit(id: String) = ArticleKey(
      article = Article(url = "https://example.test/$id"),
      allowSave = true,
   )

   private fun show(render: Boolean = true) {
      compose.setContent {
         state = rememberNavigationState()
         navigator = remember(state) { Navigator(state) }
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
      assertEntries(NewsKey to NewsKey)
      compose.runOnIdle {
         // The hidden stack already has its own decorated entries before its first selection.
         assertTrue(provided.contains(ArticlesKey to ArticlesKey))
         assertEquals(listOf(NewsKey), state.stackFor(NewsKey))
         assertEquals(listOf(ArticlesKey), state.stackFor(ArticlesKey))
      }
      val news = visit("news")
      change { assertTrue(navigator.navigateTo(owner = NewsKey, from = NewsKey, destination = news)) }
      assertEntries(NewsKey to NewsKey, NewsKey to news)
      change { navigator.selectTab(ArticlesKey) }
      assertEntries(NewsKey to NewsKey, NewsKey to news, ArticlesKey to ArticlesKey)
      val saved = visit("saved")
      change { assertTrue(navigator.navigateTo(owner = ArticlesKey, from = ArticlesKey, destination = saved)) }
      assertEntries(NewsKey to NewsKey, NewsKey to news, ArticlesKey to ArticlesKey, ArticlesKey to saved)
      change { assertTrue(navigator.navigateBack(owner = ArticlesKey, from = saved)) }
      assertEntries(NewsKey to NewsKey, NewsKey to news, ArticlesKey to ArticlesKey)
      change { navigator.selectTab(NewsKey) }
      assertEntries(NewsKey to NewsKey, NewsKey to news)
      compose.runOnIdle {
         assertEquals(listOf(NewsKey, news), state.stackFor(NewsKey))
         assertEquals(listOf(ArticlesKey), state.stackFor(ArticlesKey))
         assertEquals(PopReason.CANCEL, state.popReason)
      }
   }

   @Test fun equalKeysInDifferentStacksKeepTheProviderOfTheirActualOwner() {
      // Inspect decorated output directly: duplicate content keys are not presented as one UI scene.
      show(render = false)
      val shared = visit("same")
      change {
         assertTrue(navigator.navigateTo(owner = NewsKey, from = NewsKey, destination = shared))
         navigator.selectTab(ArticlesKey)
         assertTrue(navigator.navigateTo(owner = ArticlesKey, from = ArticlesKey, destination = shared.copy()))
      }
      assertEntries(NewsKey to NewsKey, NewsKey to shared, ArticlesKey to ArticlesKey, ArticlesKey to shared)
      change { navigator.selectTab(NewsKey) }
      assertEntries(NewsKey to NewsKey, NewsKey to shared)
      compose.runOnIdle {
         assertFalse(navigator.navigateBack(owner = ArticlesKey, from = shared))
         assertEquals(listOf(ArticlesKey, shared), state.stackFor(ArticlesKey))
      }
   }

   @Test fun hiddenStackRetainsItsViewModelStoreSaveableStateAndScroll_afterRepeatedTabSwitches() {
      show()
      lateinit var home: Probe
      compose.runOnIdle { home = probes.getValue(NewsKey to NewsKey) }
      val saved = visit("saved")
      change {
         navigator.selectTab(ArticlesKey)
         assertTrue(navigator.navigateTo(owner = ArticlesKey, from = ArticlesKey, destination = saved))
      }
      change { probes.getValue(ArticlesKey to saved).counter.intValue = 37 }
      compose.onNodeWithTag(listTag(owner = ArticlesKey, key = saved)).performScrollToIndex(20)
      lateinit var original: Probe
      compose.runOnIdle {
         original = probes.getValue(ArticlesKey to saved)
         assertEquals(20, original.scroll.firstVisibleItemIndex)
         assertNotSame(home.model, original.model)
         assertNotSame(home.store, original.store)
      }
      repeat(3) {
         change { navigator.selectTab(NewsKey) }
         compose.runOnIdle {
            assertFalse(composed.contains(ArticlesKey to saved))
            assertFalse(original.model.cleared)
            assertSame(home.model, probes.getValue(NewsKey to NewsKey).model)
         }
         change { navigator.selectTab(ArticlesKey) }
         compose.runOnIdle {
            val restored = probes.getValue(ArticlesKey to saved)
            assertNotSame(original.compositionToken, restored.compositionToken)
            assertSame(original.model, restored.model)
            assertSame(original.store, restored.store)
            assertEquals(37, restored.counter.intValue)
            assertEquals(20, restored.scroll.firstVisibleItemIndex)
            assertEquals(listOf(ArticlesKey, saved), state.stackFor(ArticlesKey))
         }
      }
   }

   @Test fun coveredEntryRestoresItsStateAfterPop_andOnlyPoppedViewModelIsCleared() {
      show()
      val first = visit("first")
      val second = visit("second")
      change { assertTrue(navigator.navigateTo(owner = NewsKey, from = NewsKey, destination = first)) }
      change { probes.getValue(NewsKey to first).counter.intValue = 13 }
      compose.onNodeWithTag(listTag(owner = NewsKey, key = first)).performScrollToIndex(12)
      lateinit var previous: Probe
      compose.runOnIdle { previous = probes.getValue(NewsKey to first) }
      change { assertTrue(navigator.navigateTo(owner = NewsKey, from = first, destination = second)) }
      lateinit var popped: Probe
      compose.runOnIdle {
         popped = probes.getValue(NewsKey to second)
         assertNotSame(previous.model, popped.model)
         assertNotSame(previous.store, popped.store)
         assertFalse(previous.model.cleared)
      }
      change { assertTrue(navigator.navigateBack(owner = NewsKey, from = second, reason = PopReason.SAVE)) }
      compose.runOnIdle {
         val restored = probes.getValue(NewsKey to first)
         assertSame(previous.model, restored.model)
         assertEquals(13, restored.counter.intValue)
         assertEquals(12, restored.scroll.firstVisibleItemIndex)
         assertFalse(previous.model.cleared)
         assertTrue(popped.model.cleared)
         assertEquals(PopReason.SAVE, state.popReason)
      }
      val nextVisit = first.copy(entryId = "new-visit")
      change { assertTrue(navigator.navigateBack(owner = NewsKey, from = first)) }
      compose.runOnIdle { assertTrue(previous.model.cleared) }
      change { assertTrue(navigator.navigateTo(owner = NewsKey, from = NewsKey, destination = nextVisit)) }
      compose.runOnIdle {
         val fresh = probes.getValue(NewsKey to nextVisit)
         assertNotSame(previous.model, fresh.model)
         assertEquals(0, fresh.counter.intValue)
         assertEquals(0, fresh.scroll.firstVisibleItemIndex)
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
