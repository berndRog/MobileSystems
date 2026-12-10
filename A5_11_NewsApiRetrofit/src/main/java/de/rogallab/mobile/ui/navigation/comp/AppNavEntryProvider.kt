package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.State
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import de.rogallab.mobile.ui.article.ArticleViewModel
import de.rogallab.mobile.ui.article.comp.ArticleAdapter
import de.rogallab.mobile.ui.articles.ArticlesIntent
import de.rogallab.mobile.ui.articles.ArticlesViewModel
import de.rogallab.mobile.ui.articles.comp.ArticlesAdapter
import de.rogallab.mobile.ui.navigation.ArticleKey
import de.rogallab.mobile.ui.navigation.ArticlesKey
import de.rogallab.mobile.ui.navigation.NewsKey
import de.rogallab.mobile.ui.navigation.TopLevel
import de.rogallab.mobile.ui.navigation.PopReason
import de.rogallab.mobile.ui.news.NewsViewModel
import de.rogallab.mobile.ui.news.comp.NewsAdapter
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

fun appNavEntryProvider(
   owner: TopLevel,
   backStack: List<NavKey>,
   selectedTopLevel: State<TopLevel>,
   onTopLevelSelected: (TopLevel) -> Unit,
   onNavigateTo: (TopLevel, NavKey, NavKey) -> Unit,
   onNavigateBack: (TopLevel, NavKey, PopReason) -> Unit,
   snackbarHostState: SnackbarHostState,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onConfirmRemove: (String, String, () -> Unit) -> Unit,
): (NavKey) -> NavEntry<NavKey> = entryProvider {
   entry<NewsKey> { key ->
      val viewModel = koinViewModel<NewsViewModel>()
      NewsAdapter(
         viewModel = viewModel,
         snackbarHostState = snackbarHostState,
         isActiveDestination = selectedTopLevel.value == owner && backStack.lastOrNull() == key,
         selectedTopLevel = selectedTopLevel.value,
         onTopLevelSelected = onTopLevelSelected,
         onError = onError,
         onNavigateToArticle = { article ->
            if (selectedTopLevel.value == owner && backStack.lastOrNull() == key) {
               onNavigateTo(owner, key, ArticleKey(article, allowSave = true, sourceTab = owner.index))
            }
         },
      )
   }
   entry<ArticlesKey> { key ->
      val viewModel = koinViewModel<ArticlesViewModel>()
      ArticlesAdapter(
         viewModel = viewModel,
         snackbarHostState = snackbarHostState,
         isActiveDestination = selectedTopLevel.value == owner && backStack.lastOrNull() == key,
         selectedTopLevel = selectedTopLevel.value,
         onTopLevelSelected = onTopLevelSelected,
         onMessage = onMessage,
         onError = onError,
         onConfirmRemove = { message, actionLabel, url ->
            // Capture this ViewModel and URL; a tab change must not retarget the action.
            onConfirmRemove(message, actionLabel) {
               viewModel.onIntent(ArticlesIntent.ConfirmRemove(url))
            }
         },
         onNavigateToArticle = { article ->
            if (selectedTopLevel.value == owner && backStack.lastOrNull() == key) {
               onNavigateTo(owner, key, ArticleKey(article, allowSave = false, sourceTab = owner.index))
            }
         },
      )
   }
   entry<ArticleKey> { key ->
      val viewModel = koinViewModel<ArticleViewModel> { parametersOf(key.article) }
      ArticleAdapter(
         viewModel = viewModel,
         allowSave = key.allowSave,
         snackbarHostState = snackbarHostState,
         isActiveDestination = selectedTopLevel.value == owner && backStack.lastOrNull() == key,
         entryId = key.entryId,
         onBack = {
            if (selectedTopLevel.value == owner && backStack.lastOrNull() == key) {
               onNavigateBack(owner, key, PopReason.CANCEL)
            }
         },
         onMessage = onMessage,
         onError = onError,
      )
   }
}

/*
 * Didaktik und Lernziele
 *
 * Aktivität wird innerhalb der Entry-Komposition aus Tab und Stack-Ende gelesen,
 * nicht beim Erstellen des Providers eingefroren. Die Besuchs-ID unterscheidet
 * wiederholte Aufrufe desselben Artikels. Der Herkunfts-Tab verhindert Verwechslungen
 * zwischen den beiden Backstacks. Der gebundene Besitzer bezeichnet die Historie,
 * nicht den Fachtyp. Nur AppNavigation mutiert Stacks; Callbacks übertragen keine Listen. Wertgleiche wiederhergestellte Keys bleiben gültig.
 * Nur ein aktiver Entry stellt den gemeinsamen Snackbar-Zustand dar.
 * Actions behalten das ursprüngliche Listen-ViewModel und die konkrete Artikel-URL.
 */
