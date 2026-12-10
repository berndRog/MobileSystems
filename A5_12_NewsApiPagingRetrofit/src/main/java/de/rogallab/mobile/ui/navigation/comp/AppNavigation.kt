package de.rogallab.mobile.ui.navigation.comp

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.ui.article.ArticleViewModel
import de.rogallab.mobile.ui.article.comp.ArticleAdapter
import de.rogallab.mobile.ui.articles.ArticlesIntent
import de.rogallab.mobile.ui.articles.ArticlesViewModel
import de.rogallab.mobile.ui.articles.comp.ArticlesAdapter
import de.rogallab.mobile.ui.navigation.ArticleKey
import de.rogallab.mobile.ui.navigation.ArticlesKey
import de.rogallab.mobile.ui.navigation.NavigationAnimations
import de.rogallab.mobile.ui.navigation.NewsKey
import de.rogallab.mobile.ui.navigation.topLevelKeys
import de.rogallab.mobile.ui.news.NewsViewModel
import de.rogallab.mobile.ui.news.comp.NewsAdapter
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation() {

   // Navigation state (back stacks, selected tab, pop reason) lives in a testable class.
   val navState = rememberAppNavigationState()

   // List ViewModels live above NavDisplay, so they survive tab changes.
   val newsViewModel = koinViewModel<NewsViewModel>()
   val articlesViewModel = koinViewModel<ArticlesViewModel>()

   val timing = koinInject<AppTiming>()
   val navigationAnimations = remember(timing.animationDuration) { NavigationAnimations(timing.animationDuration) }
   val activity = LocalActivity.current

   // Common Snackbar state; the controller survives destination and tab changes.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(snackbarHostState)

   // Log the initial (or restored) state of every back stack once.
   LaunchedEffect(Unit) { navState.logStacks("initial") }

   // Keep saveable state and ViewModelStores for BOTH stacks, even while hidden.
   // Paging data stays in NewsViewModel; the list's scroll position belongs to its entry.
   val entriesByTab = topLevelKeys.associateWith { owner ->
      rememberDecoratedNavEntries(
         backStack = navState.stackFor(owner),
         entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
            rememberViewModelStoreNavEntryDecorator<NavKey>(),
         ),
         entryProvider = entryProvider {
            entry<NewsKey> { key ->
               NewsAdapter(
                  viewModel = newsViewModel,
                  snackbarHostState = snackbarHostState,
                  isActiveDestination = navState.isActive(owner, key),
                  selectedTopLevel = navState.selectedTopLevel,
                  onTopLevelSelected = navState::selectTab,
                  onError = snackbarController::showError,
                  onNavigateToArticle = { article ->
                     navState.navigateTo(owner, key, ArticleKey(article, allowSave = true))
                  },
               )
            }
            entry<ArticlesKey> { key ->
               ArticlesAdapter(
                  viewModel = articlesViewModel,
                  snackbarHostState = snackbarHostState,
                  isActiveDestination = navState.isActive(owner, key),
                  selectedTopLevel = navState.selectedTopLevel,
                  onTopLevelSelected = navState::selectTab,
                  onMessage = snackbarController::showMessage,
                  onError = snackbarController::showError,
                  onConfirmRemove = { message, actionLabel, url ->
                     snackbarController.showAction(
                        message = message,
                        actionLabel = actionLabel,
                        onAction = { articlesViewModel.onIntent(ArticlesIntent.ConfirmRemove(url)) },
                     )
                  },
                  onNavigateToArticle = { article ->
                     navState.navigateTo(owner, key, ArticleKey(article, allowSave = false))
                  },
               )
            }
            entry<ArticleKey> { key ->
               // The surrounding stack binds the owner, including after restoration.
               // Detail ViewModel belongs to this entry (ViewModelStore decorator).
               val viewModel = koinViewModel<ArticleViewModel> { parametersOf(key.article) }
               ArticleAdapter(
                  viewModel = viewModel,
                  allowSave = key.allowSave,
                  snackbarHostState = snackbarHostState,
                  isActiveDestination = navState.isActive(owner, key),
                  entryId = key.entryId,
                  onBack = { navState.navigateBack(owner, key) },
                  onMessage = snackbarController::showMessage,
                  onError = snackbarController::showError,
               )
            }
         },
      )
   }

   NavDisplay(
      modifier = Modifier.fillMaxSize(),
      entries = entriesByTab.getValue(navState.selectedTopLevel),
      onBack = { if (!navState.onSystemBack()) activity?.finish() },
      transitionSpec = navigationAnimations.enterTransitionSpec,
      popTransitionSpec = navigationAnimations.popTransitionSpec(navState.popReason),
      predictivePopTransitionSpec = navigationAnimations.predictivePopTransitionSpec,
   )
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation verbindet AppNavigationState, ViewModels, Snackbar und Adapter.
 * State, TopLevelKeys, Guards und Aufrufwege entsprechen A5_11. Die beiden
 * Listen-ViewModels leben oberhalb von NavDisplay. Eine Snackbar-Action behält
 * deshalb ihr ursprüngliches ArticlesViewModel und die konkrete Artikel-URL.
 * AppNavigationState prüft Besitzer und Stack-Ende erst beim Callback-Aufruf;
 * ein später Effect eines ausgehenden Tabs verändert keinen der Stacks.
 *
 * A5_12 behält ausdrücklich die dauerhaft dekorierten Entries pro Tab. Nur Keys
 * aufzubewahren genügt nicht für Saveable State, Scrollposition und Entry-ViewModels.
 * Der Provider ist inline je Besitzer-Stack gebunden; sourceTab im Artikel-Key
 * entfällt. entryId bleibt die serialisierte Identität eines konkreten Besuchs.
 * ArticleViewModel gehört weiterhin seinem Entry und wird erst beim Pop entsorgt.
 *
 * Pager, Suchwechsel, cachedIn und collectAsLazyPagingItems bleiben unverändert.
 * Paging-Daten leben im NewsViewModel, der Scrollzustand im News-Entry. Tab- und
 * Detailwechsel dürfen weder neue Pager noch unnötige Seitenabrufe erzeugen.
 * Der Bildcache von Coil ist davon unabhängig und bleibt unverändert.
 *
 * Snackbar-State und Controller-Scope leben oberhalb der Ziele. Nur der aktive
 * Entry komponiert einen Host. Beim Hostwechsel startet dessen Timeout erneut;
 * Nachricht, Queue und Action bleiben erhalten. Layout und IME gehören den Adaptern.
 * News-Save bleibt offen; Back verwendet CANCEL, akzeptierter Save-Pop wäre SAVE.
 * Ein Abbruch von Predictive Back verändert weder Stack noch Pop-Grund.
 */
