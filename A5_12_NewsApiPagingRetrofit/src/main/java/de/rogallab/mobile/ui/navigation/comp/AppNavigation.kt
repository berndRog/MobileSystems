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

   val timing = koinInject<AppTiming>()
   val navigationState = rememberMultiNavigationState(topLevelKeys = topLevelKeys)
   val navigator = remember(navigationState) { MultiNavigator(navigationState) }

   // Beide ViewModels liegen oberhalb der Entries. Suche und Treffer bleiben so
   // beim Wechsel des Tabs erhalten.
   val newsViewModel = koinViewModel<NewsViewModel>()
   val articlesViewModel = koinViewModel<ArticlesViewModel>()

   // Alle Ziele teilen diesen Zustand. Eine Meldung übersteht so den Wechsel
   // zwischen ihnen.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(snackbarHostState)

   LaunchedEffect(Unit) { navigator.logStacks("initial") }

   // Jeder Tab hat einen eigenen Backstack. owner nennt den Tab, zu dem die
   // Entries gehören.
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
                     // Die URL bleibt auch nach einem Wechsel des Tabs
                     // dieselbe.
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
            // Das ViewModel liegt im ViewModelStore dieses Entry. Jeder Visit
            // erhält deshalb ein eigenes ViewModel.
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
 * Didaktik
 * AppNavigation verbindet die Features mit der Navigation. Hier treffen
 * NavKeys, ViewModels, Adapter und Snackbar zusammen. Kein Feature kennt ein
 * anderes Feature.
 *
 * Die App hat zwei Tabs mit je einem eigenen Backstack. Öffnet der Nutzer in
 * der Suche einen Artikel und wechselt den Tab, bleibt der Artikel dort
 * geöffnet. System Back führt zuerst im gewählten Tab zurück, dann zum ersten
 * Tab. Erst von dort verlässt er die App.
 *
 * Jeder Callback nennt mit owner und key seinen Absender. Der Navigator führt
 * ihn nur aus, wenn dieser Visit noch aktiv ist. Ein doppelter Klick oder ein
 * später Effect bleibt so ohne Folgen.
 *
 * Die Lebensdauer folgt der Position im Code. Die ViewModels der Tabs liegen
 * oberhalb der Entries und bleiben erhalten. Das ViewModel eines Artikels
 * gehört zu seinem Entry und endet mit ihm.
 *
 * Lernziele
 * - Sie können zwei Tabs mit eigenen Backstacks einbinden.
 * - Sie können einen Callback an Tab und Visit binden.
 * - Sie können die Lebensdauer eines ViewModels aus seiner Position ableiten.
 */
