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

   // Der Host hält Navigationszustand und Navigator oberhalb
   // der einzelnen Entries.
   val timing = koinInject<AppTiming>()
   val navigationState = rememberMultiNavigationState(topLevelKeys = topLevelKeys)
   val navigator = remember(navigationState) { MultiNavigator(navigationState) }

   // Die Listen-ViewModels bleiben bei Artikel-Visits und Tabwechseln erhalten.
   val newsViewModel = koinViewModel<NewsViewModel>()
   val articlesViewModel = koinViewModel<ArticlesViewModel>()

   // Der gemeinsame Snackbar-Zustand bleibt beim Wechsel zwischen Listen
   // und Artikeldetails erhalten.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(snackbarHostState)

   // Der Effekt protokolliert die anfänglichen
   // oder wiederhergestellten Backstacks.
   LaunchedEffect(Unit) { navigator.logStacks("initial") }

   // Der Owner bestimmt den Backstack, für den dieser EntryProvider arbeitet.
   // Die Callbacks behalten diesen Owner auch bei einem späteren Tabwechsel.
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
                     // Die Bestätigung behält die ursprüngliche URL
                     // auch nach einem Tabwechsel.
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
            // Der Decorator stellt den ViewModelStore dieses Visits bereit.
            // Der Key liefert das fachliche Modell als Koin-Parameter
            // für diesen Visit.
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
 * AppNavigation ordnet NavKeys den Adaptern und ViewModels zu. Shared übernimmt
 * Backstacks, Decorators und Transitionen. MultiNavigationState hält die
 * Auswahl und den PopReason. MultiNavigator prüft Push und Pop beim Aufruf.
 *
 * Eine Tab-Auswahl wechselt den sichtbaren Backstack. Jeder Owner behält
 * seine Historie. Aktiv ist der oberste Entry des ausgewählten Backstacks.
 * Ein verdeckter Entry bleibt in seiner Historie, ebenso wie die Entries
 * eines inaktiven Owners. Tabwechsel erhalten deren Stores. Ein Pop entfernt
 * einen Entry und ermöglicht die Freigabe seines ViewModelStore.
 *
 * Die Guard-Prüfung verlangt den ausgewählten Owner und den aktiven Visit.
 * Das schützt auch vor verspäteten Callbacks aus ausgehenden Entries. Eine
 * Snackbar-Aktion zum Löschen bindet dagegen die ursprüngliche Artikel-URL
 * und meldet die Bestätigung an das Listen-ViewModel.
 *
 * SnackbarHostState und Controller-Scope leben oberhalb der Ziele. Der aktive
 * Adapter stellt den Host im lokalen Scaffold bereit. Beim Hostwechsel kann
 * die aktuelle Meldung erneut angezeigt werden. Das Layout bleibt beim Adapter.
 *
 * Save schreibt lokal und meldet Erfolg oder Fehler, während der Visit offen
 * bleibt. Zurück verwendet PopReason.CANCEL. System Back poppt Details und
 * wählt am Root Entry des zweiten Tabs den Start-Tab. Am Start-Root kann
 * MultiNavDisplay die Activity beenden. Predictive Back zeigt eine Vorschau.
 * Erst die abgeschlossene Geste führt die Zurück-Operation aus.
 *
 * Lernziele
 * - Auswahl des Backstacks, aktiven Visit und verdeckte Entries unterscheiden.
 * - Einen Navigations-Effect mit Owner und auslösendem Key verbinden.
 * - Serialisierte Keys und Saveable State von ViewModel-Instanzen
 *    unterscheiden.
 * - Den Root-Schutz und die Wirkung von Predictive Back am Display erklären.
 */
