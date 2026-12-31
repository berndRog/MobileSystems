package de.rogallab.mobile.ui.articles.comp

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.shared.ui.navigation.multiple.AppBottomNavigation
import de.rogallab.mobile.shared.ui.navigation.multiple.TopLevelKey
import de.rogallab.mobile.ui.articles.ArticlesEffect
import de.rogallab.mobile.ui.articles.ArticlesViewModel
import de.rogallab.mobile.ui.navigation.topLevelKeys

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticlesAdapter(
   viewModel: ArticlesViewModel,
   snackbarHostState: SnackbarHostState, // State ↓ (Host und Controller gehören AppNavigation)
   isActiveDestination: Boolean,                      // nur aktiver Entry: Eingaben und Meldungen
   selectedTopLevel: TopLevelKey,                     // State ↓ (aktiver Tab)
   onTopLevelSelected: (TopLevelKey) -> Unit,         // Event ↑ (Tab wechseln)
   onMessage: (String) -> Unit,                       // Event ↑ (Text an die Snackbar)
   onError: (String) -> Unit,                         // Event ↑ (Fehler an die Snackbar)
   onConfirmRemove: (String, String, String) -> Unit, // Event ↑ (Rückfrage über die Snackbar)
   onNavigateToArticle: (Article) -> Unit,            // Event ↑ (Artikel öffnen)
) {
   // sammelt nur, solange die App sichtbar ist; das ViewModel beobachtet weiter
   val state by viewModel.stateFlow.collectAsStateWithLifecycle()

   // Snackbar und Navigator in AppNavigation: Effects als Callbacks weiter
   EffectHandler(viewModel.effects) { effect ->
      when (effect) {
         is ArticlesEffect.ShowMessage -> onMessage(effect.message)
         is ArticlesEffect.ShowError -> onError(effect.message)
         is ArticlesEffect.ConfirmRemove -> onConfirmRemove(
            effect.message,
            effect.actionLabel,
            effect.url,
         )
         is ArticlesEffect.NavigateToArticle -> onNavigateToArticle(effect.article)
      }
   }

   Scaffold(
      modifier = Modifier.fillMaxSize(),
      topBar = { TopAppBar(title = { Text(stringResource(R.string.articles_title)) }) },
      bottomBar = {
         AppBottomNavigation(
            topLevelKeys = topLevelKeys,
            selectedTopLevel = selectedTopLevel,
            onTopLevelSelected = onTopLevelSelected,
         )
      },
      snackbarHost = {
         // nur der aktive Entry zeigt Meldungen (Animation zeigt zwei)
         if (isActiveDestination) {
            SnackbarHost(snackbarHostState, modifier = Modifier.testTag("articlesSnackbarHost"))
         }
      },
   ) { innerPadding ->
      ArticlesScreen(
         state = state,
         onIntent = viewModel::onIntent,
         modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding), // Insets nicht doppelt rechnen
      )
   }
}

/*
 * Didaktik
 * Der Adapter verbindet ArticlesViewModel und ArticlesScreen. Er ist genauso
 * aufgebaut wie der NewsAdapter. Nur imePadding fehlt, denn hier gibt es kein
 * Textfeld.
 *
 * Die Rückfrage vor dem Löschen kommt als Effect an. Der Adapter gibt Text,
 * Beschriftung und URL an AppNavigation weiter. Dort liegt die Snackbar.
 *
 * Lernziele
 * - Sie können UiState, Effects und Scaffold in einem Adapter verbinden.
 */
