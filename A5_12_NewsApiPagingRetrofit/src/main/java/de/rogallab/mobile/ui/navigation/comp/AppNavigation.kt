package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.entryProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavDisplay
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigator
import de.rogallab.mobile.shared.ui.navigation.multiple.rememberMultiNavigationState
import de.rogallab.mobile.ui.article.ArticleViewModel
import de.rogallab.mobile.ui.article.comp.ArticleAdapter
import de.rogallab.mobile.ui.articles.ArticlesIntent
import de.rogallab.mobile.ui.articles.ArticlesViewModel
import de.rogallab.mobile.ui.articles.comp.ArticlesAdapter
import de.rogallab.mobile.ui.navigation.ArticleKey
import de.rogallab.mobile.ui.navigation.ArticlesKey
import de.rogallab.mobile.ui.navigation.NewsKey
import de.rogallab.mobile.ui.navigation.topLevelKeys
import de.rogallab.mobile.ui.news.NewsViewModel
import de.rogallab.mobile.ui.news.comp.NewsAdapter
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation() {

   // State-Verwaltung von Navigationsregeln trennen; beide liegen oberhalb der Destinationen.
   val timing = koinInject<AppTiming>()
   val navigationState = rememberMultiNavigationState(topLevelKeys = topLevelKeys)
   val navigator = remember(navigationState) { MultiNavigator(navigationState) }

   // Listen-ViewModels leben oberhalb der Navigation und überleben deshalb Tabwechsel.
   // NewsViewModel erhält auch cachedIn-Seiten; die Navigation schickt die Abfrage niemals erneut ab.
   val newsViewModel = koinViewModel<NewsViewModel>()
   val articlesViewModel = koinViewModel<ArticlesViewModel>()

   // Gemeinsamer Snackbar-State; der Controller überlebt Destinations- und Tabwechsel.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(snackbarHostState)

   // Den initialen oder wiederhergestellten Zustand jedes Backstacks einmal protokollieren.
   LaunchedEffect(Unit) { navigator.logStacks("initial") }

   // Jeden Provider an seinen Backstack-Owner binden, auch bei verdeckten Backstacks.
   MultiNavDisplay(
      navState = navigationState,
      onSystemBack = navigator::onSystemBack,
      animationDuration = timing.animationDuration,
   ) { owner ->
      entryProvider {
         entry<NewsKey> { key ->
            NewsAdapter(
               viewModel = newsViewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               selectedTopLevel = navigationState.selectedTopLevel,
               onTopLevelSelected = navigator::selectTab,
               onError = snackbarController::showError,
               onNavigateToArticle = { article ->
                  navigator.navigateTo(
                     owner = owner,
                     from = key,
                     destination = ArticleKey(
                        article = article,
                        allowSave = true,
                     ),
                  )
               },
            )
         }
         entry<ArticlesKey> { key ->
            ArticlesAdapter(
               viewModel = articlesViewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               selectedTopLevel = navigationState.selectedTopLevel,
               onTopLevelSelected = navigator::selectTab,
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
                  navigator.navigateTo(
                     owner = owner,
                     from = key,
                     destination = ArticleKey(
                        article = article,
                        allowSave = false,
                     ),
                  )
               },
            )
         }
         entry<ArticleKey> { key ->
            // Das Detail-ViewModel gehört zu diesem Entry (ViewModelStore-Decorator).
            val viewModel = koinViewModel<ArticleViewModel> { parametersOf(key.article) }
            ArticleAdapter(
               viewModel = viewModel,
               allowSave = key.allowSave,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               entryId = key.entryId,
               onBack = { navigator.navigateBack(owner = owner, from = key) },
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
            )
         }
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation beschreibt nur die App: welche ViewModels, welche Snackbar und
 * welcher Key welchen Adapter zeigt. NavigationEntries dekoriert die Stacks;
 * MultiNavDisplay zeigt die Entries mit Transitionen und System Back an.
 * NavigationState besitzt Stacks, Tab und PopReason, MultiNavigator Operationen und Guards.
 * Der MultiNavigator bleibt hier in der UI-Anbindung;
 * fachliche ViewModels erhalten keine Navigationsabhängigkeit.
 *
 * Die Listen-ViewModels leben oberhalb der Navigation. Eine Snackbar-Action behält
 * ihr ursprüngliches ArticlesViewModel und die konkrete Artikel-URL.
 * MultiNavigator prüft Besitzer und Stack-Ende erst beim Callback-Aufruf;
 * ein später Effect eines ausgehenden Tabs verändert keinen der Stacks.
 * ArticleViewModel gehört seinem Entry und wird erst beim Pop entsorgt.
 *
 * Snackbar-State und Controller-Scope leben oberhalb der Ziele. Nur der aktive
 * Entry komponiert einen Host. Beim Hostwechsel startet dessen Timeout erneut;
 * Nachricht, Queue und Action bleiben erhalten. Layout und IME gehören den Adaptern.
 * News-Save bleibt offen; Back verwendet CANCEL, akzeptierter Save-Pop wäre SAVE.
 * Ein Abbruch von Predictive Back verändert weder Stack noch Pop-Grund.
 * add, remove und logNavigationOperation protokollieren jede Stackänderung und
 * jeden Tabwechsel in Logcat (Tag "<-AppNavigation").
 */
