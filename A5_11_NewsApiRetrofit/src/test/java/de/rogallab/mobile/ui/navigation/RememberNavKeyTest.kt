package de.rogallab.mobile.ui.navigation

import android.app.Application
import androidx.compose.runtime.MutableState
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavKeySerializer
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import de.rogallab.mobile.domain.entities.Article
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class RememberNavKeyTest {
   @get:Rule val compose = createComposeRule()

   private val serializer = TopLevelKeyStateSerializer

   @Test fun bothTopLevelKeysRoundTripThroughTheProductionSavedStateSerializer() {
      for (key in topLevelKeys) {
         val saved = encodeToSavedState(serializer, key)
         assertSame(key, decodeFromSavedState(serializer, saved))
         // The same serializer uses Navigation 3's class-name/key format, never a tab ordinal.
         val json = Json.encodeToString(serializer, key)
         assertTrue(json.contains(key.javaClass.name))
         assertFalse(json.contains("index", ignoreCase = true))
         assertSame(key, Json.decodeFromString(serializer, json))
      }
   }

   @Test fun aRestoredDetailKeyFallsBackToTheStartDestination() {
      val detail = ArticleKey(Article(url = "https://example.test/article"), allowSave = true)
      val saved = encodeToSavedState(NavKeySerializer<NavKey>(), detail)
      assertSame(topLevelKeys.first(), decodeFromSavedState(serializer, saved))
   }

   @Test fun selectedArticlesKeySurvivesActualSaveableStateRestore() {
      assertSelectionRestores(initial = NewsKey, selected = ArticlesKey)
   }

   @Test fun selectedNewsKeySurvivesActualSaveableStateRestore() {
      assertSelectionRestores(initial = ArticlesKey, selected = NewsKey)
   }

   private fun assertSelectionRestores(initial: TopLevelKey, selected: TopLevelKey) {
      val restoration = StateRestorationTester(compose)
      lateinit var selection: MutableState<TopLevelKey>
      restoration.setContent { selection = rememberNavKey(initial) }
      compose.runOnIdle {
         assertSame(initial, selection.value)
         selection.value = selected
      }
      lateinit var original: MutableState<TopLevelKey>
      compose.runOnIdle { original = selection }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(original, selection)
         assertSame(selected, selection.value)
      }
   }

   @Test fun factoryRestoresSelectionAndBothHistories_withVisitIdentityAndGuards() {
      val restoration = StateRestorationTester(compose)
      lateinit var state: NavigationState
      restoration.setContent { state = rememberNavigationState() }
      val newsVisit = ArticleKey(Article(url = "https://example.test/news"), allowSave = true)
      val savedVisit = ArticleKey(Article(url = "https://example.test/saved"), allowSave = false)
      lateinit var original: NavigationState
      compose.runOnIdle {
         val navigator = Navigator(state)
         assertTrue(navigator.navigateTo(NewsKey, NewsKey, newsVisit))
         navigator.selectTab(ArticlesKey)
         assertTrue(navigator.navigateTo(ArticlesKey, ArticlesKey, savedVisit))
         original = state
      }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(original, state)
         assertSame(ArticlesKey, state.selectedTopLevel)
         assertEquals(listOf(NewsKey, newsVisit), state.stackFor(NewsKey))
         assertEquals(listOf(ArticlesKey, savedVisit), state.backStack)
         assertTrue(state.isActive(ArticlesKey, savedVisit.copy()))
         val navigator = Navigator(state)
         assertFalse(navigator.navigateBack(NewsKey, newsVisit, PopReason.SAVE))
         assertEquals(PopReason.CANCEL, state.popReason)
         assertTrue(navigator.navigateBack(ArticlesKey, savedVisit.copy()))
         navigator.selectTab(NewsKey)
         assertTrue(state.isActive(NewsKey, newsVisit.copy()))
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * Serialisierungstests prüfen das tatsächlich verwendete NavKeySerializer-Format.
 * StateRestorationTester sichert den Saveable State, entfernt die Komposition und
 * stellt sie mit neuen State-Instanzen wieder her, einschließlich beider Stacks.
 * Das ist mehr als ein Konstruktor-Test, aber kein echter Android-Prozesstod.
 * Besuchsidentität und Besitzer-Guards gelten auch nach Wiederherstellung.
 */
