package de.rogallab.mobile.validation.ui.navigation

import de.rogallab.mobile.shared.ui.navigation.multiple.rememberMultiNavigationState
import de.rogallab.mobile.shared.ui.navigation.multiple.rememberNavKey
import de.rogallab.mobile.shared.ui.navigation.multiple.TopLevelKey
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigator
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigationState
import de.rogallab.mobile.shared.ui.navigation.PopReason
import androidx.compose.runtime.MutableState
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.ui.navigation.ArticleKey
import de.rogallab.mobile.ui.navigation.ArticlesKey
import de.rogallab.mobile.ui.navigation.NewsKey
import de.rogallab.mobile.ui.navigation.topLevelKeys
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class NavigationRestorationTest {
   @get:Rule val compose = createComposeRule()


   @Test fun selectedArticlesKeySurvivesActualSaveableStateRestore() {
      assertSelectionRestores(initial = NewsKey, selected = ArticlesKey)
   }

   @Test fun selectedNewsKeySurvivesActualSaveableStateRestore() {
      assertSelectionRestores(initial = ArticlesKey, selected = NewsKey)
   }

   private fun assertSelectionRestores(
      initial: TopLevelKey,
      selected: TopLevelKey,
   ) {
      val restoration = StateRestorationTester(compose)
      lateinit var selection: MutableState<TopLevelKey>
      restoration.setContent { selection = rememberNavKey(initialKey = initial, topLevelKeys = topLevelKeys) }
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
      lateinit var state: MultiNavigationState
      restoration.setContent { state = rememberMultiNavigationState(topLevelKeys = topLevelKeys) }
      val newsVisit = ArticleKey(article = Article(url = "https://example.test/news"), allowSave = true)
      val savedVisit = ArticleKey(article = Article(url = "https://example.test/saved"), allowSave = false)
      lateinit var original: MultiNavigationState
      compose.runOnIdle {
         val navigator = MultiNavigator(state)
         assertTrue(navigator.navigateTo(owner = NewsKey, from = NewsKey, destination = newsVisit))
         navigator.selectTab(ArticlesKey)
         assertTrue(navigator.navigateTo(owner = ArticlesKey, from = ArticlesKey, destination = savedVisit))
         original = state
      }
      // Die Factory baut den Zustand neu auf. Die Assertions vergleichen
      // Auswahl und NavKeys, keine ViewModel-Instanzen.
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(original, state)
         assertSame(ArticlesKey, state.selectedTopLevel)
         assertEquals(listOf(NewsKey, newsVisit), state.stackFor(NewsKey))
         assertEquals(listOf(ArticlesKey, savedVisit), state.backStack)
         assertTrue(state.isActive(owner = ArticlesKey, key = savedVisit.copy()))
         val navigator = MultiNavigator(state)
         assertFalse(navigator.navigateBack(owner = NewsKey, from = newsVisit, reason = PopReason.SAVE))
         assertEquals(PopReason.CANCEL, state.popReason)
         assertTrue(navigator.navigateBack(owner = ArticlesKey, from = savedVisit.copy()))
         navigator.selectTab(NewsKey)
         assertTrue(state.isActive(owner = NewsKey, key = newsVisit.copy()))
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * Die Wiederherstellung läuft über die Saveable-State-Registrierung
 * der Factory. StateRestorationTester sichert den Saveable State,
 * entfernt die Komposition und stellt sie mit neuen State-Instanzen wieder her,
 * einschließlich beider Stacks. Der Test rekonstruiert Saveable State
 * innerhalb desselben Prozesses. Visit-Identität und Owner-Guards gelten
 * auch nach Wiederherstellung.
 */
