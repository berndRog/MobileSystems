package de.rogallab.mobile.ui.navigation.comp

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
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
import de.rogallab.mobile.ui.navigation.PopReason
import de.rogallab.mobile.ui.navigation.TopLevelKey
import de.rogallab.mobile.ui.navigation.topLevelKeys
import de.rogallab.mobile.ui.news.NewsViewModel
import de.rogallab.mobile.ui.news.comp.NewsAdapter
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation() {

   // One back stack per top-level key; each stack starts with its key.
   val backStacks = topLevelKeys.associateWith { rememberNavBackStack(it) }

   // TopLevel Navigation (saved as index, survives process death).
   var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
   val selectedTopLevel = topLevelKeys[selectedIndex]

   // Remote News or Local Articles backstack
   val backStack = backStacks.getValue(selectedTopLevel)

   val onTopLevelSelected: (TopLevelKey) -> Unit = { key ->
      selectedIndex = topLevelKeys.indexOf(key)
      logNavigationOperation("select tab", key, backStacks.getValue(key))
   }

   // Log the initial (or restored) state of every back stack once.
   LaunchedEffect(Unit) {
      backStacks.forEach { (key, stack) -> logNavigationOperation("initial $key", stack.lastOrNull(), stack) }
   }

   // NewsViewModel live above NavDisplay, so it survive tab changes.
   val newsViewModel = koinViewModel<NewsViewModel>()

   var currentPopReason by remember { mutableStateOf(PopReason.CANCEL) }
   val timing = koinInject<AppTiming>()
   val navigationAnimations = remember(timing.animationDuration) { NavigationAnimations(timing.animationDuration) }
   val activity = LocalActivity.current

   // Common Snackbar state; the controller survives destination and tab changes.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(snackbarHostState)

   // Only the top entry of the visible stack may navigate (guards double clicks during animations).
   fun isTop(key: NavKey) = backStack.lastOrNull() == key

   NavDisplay(
      modifier = Modifier.fillMaxSize(),
      backStack = backStack,
      onBack = {
         currentPopReason = PopReason.CANCEL
         if (backStack.size > 1) remove(backStack)
         else activity?.finish()
      },
      entryDecorators = listOf(
         rememberSaveableStateHolderNavEntryDecorator(),
         rememberViewModelStoreNavEntryDecorator(),
      ),
      transitionSpec = navigationAnimations.enterTransitionSpec,
      popTransitionSpec = navigationAnimations.popTransitionSpec(currentPopReason),
      predictivePopTransitionSpec = navigationAnimations.predictivePopTransitionSpec,
      entryProvider = entryProvider {
         entry<NewsKey> { key ->
            NewsAdapter(
               viewModel = newsViewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = isTop(key),
               selectedTopLevel = selectedTopLevel,
               onTopLevelSelected = onTopLevelSelected,
               onError = snackbarController::showError,
               onNavigateToArticle = { article ->
                  if (isTop(key)) add(ArticleKey(article, allowSave = true), backStack)
               },
            )
         }
         entry<ArticlesKey> { key ->
            val articlesViewModel = koinViewModel<ArticlesViewModel>()
            ArticlesAdapter(
               viewModel = articlesViewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = isTop(key),
               selectedTopLevel = selectedTopLevel,
               onTopLevelSelected = onTopLevelSelected,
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
                  if (isTop(key)) add(ArticleKey(article, allowSave = false), backStack)
               },
            )
         }
         entry<ArticleKey> { key ->
            // Detail ViewModel belongs to this entry (ViewModelStore decorator).
            val viewModel = koinViewModel<ArticleViewModel> { parametersOf(key.article) }
            ArticleAdapter(
               viewModel = viewModel,
               allowSave = key.allowSave,
               snackbarHostState = snackbarHostState,
               isActiveDestination = isTop(key),
               entryId = key.entryId,
               onBack = {
                  // remove() keeps the root destination and logs the operation.
                  if (isTop(key)) {
                     currentPopReason = PopReason.CANCEL
                     remove(backStack)
                  }
               },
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
 * Jeder TopLevelKey besitzt einen eigenen Backstack, der mit diesem Key beginnt.
 * NavDisplay zeigt immer den Backstack des gewählten Tabs; die Stacks bleiben beim
 * Tabwechsel erhalten. Die Auswahl wird als Index in topLevelKeys gespeichert.
 * add, remove und logNavigationOperation (NavigationOperations) protokollieren jede
 * Stackänderung und jeden Tabwechsel in Logcat (Tag "<-AppNavigation").
 *
 * NewsViewModel und ArticlesViewModel werden vor NavDisplay erzeugt und überleben daher
 * Tabwechsel. Das ArticleViewModel gehört zum jeweiligen Entry und wird beim Pop entsorgt;
 * nach einem Tabwechsel wird es aus dem Key (Artikel) neu erzeugt.
 *
 * Nur der oberste Entry des sichtbaren Stacks darf navigieren (isTop); das verhindert
 * Doppelnavigation während Animationen. Die Besuchs-ID im ArticleKey unterscheidet
 * wiederholte Aufrufe desselben Artikels.
 * Actions behalten das Listen-ViewModel und die konkrete Artikel-URL.
 *
 * Vor jedem Pop wird CANCEL gesetzt. SAVE ist für einen Save mit Rücknavigation
 * vorgesehen; die News-App bleibt nach Save offen. Transitionen folgen A5_10.
 */