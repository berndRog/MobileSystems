package de.rogallab.mobile.ui.navigation.comp

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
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

   NavDisplay(
      modifier = Modifier.fillMaxSize(),
      backStack = navState.backStack,
      onBack = { if (!navState.onSystemBack()) activity?.finish() },
      entryDecorators = listOf(
         rememberSaveableStateHolderNavEntryDecorator(),
         rememberViewModelStoreNavEntryDecorator(),
      ),
      transitionSpec = navigationAnimations.enterTransitionSpec,
      popTransitionSpec = navigationAnimations.popTransitionSpec(navState.popReason),
      predictivePopTransitionSpec = navigationAnimations.predictivePopTransitionSpec,
      entryProvider = entryProvider {
         entry<NewsKey> { key ->
            // A top-level key owns its own stack.
            val owner = NewsKey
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
            val owner = ArticlesKey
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
            // An entry is first composed while its stack is visible: remember that tab as owner.
            val owner = remember { navState.selectedTopLevel }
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

/*
 * Didaktik und Lernziele
 *
 * AppNavigation verbindet Navigationszustand, ViewModels, Snackbar und Adapter.
 * Die Navigationslogik selbst steckt in AppNavigationState und ist ohne Compose,
 * Koin und ViewModels testbar (State Hoisting).
 *
 * NavDisplay zeigt immer den Backstack des gewählten Tabs; die Stacks bleiben beim
 * Tabwechsel erhalten. NewsViewModel und ArticlesViewModel werden vor NavDisplay
 * erzeugt und überleben daher Tabwechsel. Das ArticleViewModel gehört zum Entry
 * und wird beim Pop entsorgt; nach einem Tabwechsel wird es aus dem Key neu erzeugt.
 *
 * Jeder Entry kennt seinen Besitzer-Tab (Top-Level-Key selbst, Detail per remember).
 * Callbacks prüfen Besitzer und Stack-Ende erst beim Aufruf (navState.isActive).
 * Actions behalten das Listen-ViewModel und die konkrete Artikel-URL.
 * Vor jedem Pop wird der PopReason gesetzt (Standard CANCEL). SAVE ist für einen Save
 * mit Rücknavigation vorgesehen; die News-App bleibt nach Save offen.
 * Transitionen folgen A5_10. add, remove und logNavigationOperation protokollieren
 * jede Stackänderung und jeden Tabwechsel in Logcat (Tag "<-AppNavigation").
 */