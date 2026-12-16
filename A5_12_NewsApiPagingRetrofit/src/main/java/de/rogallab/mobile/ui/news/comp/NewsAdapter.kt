package de.rogallab.mobile.ui.news.comp

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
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
import androidx.paging.compose.collectAsLazyPagingItems
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.shared.ui.navigation.multiple.AppBottomNavigation
import de.rogallab.mobile.shared.ui.navigation.multiple.TopLevelKey
import de.rogallab.mobile.ui.navigation.topLevelKeys
import de.rogallab.mobile.ui.news.NewsEffect
import de.rogallab.mobile.ui.news.NewsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsAdapter(
   viewModel: NewsViewModel,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   selectedTopLevel: TopLevelKey,
   onTopLevelSelected: (TopLevelKey) -> Unit,
   onError: (String) -> Unit,
   onNavigateToArticle: (Article) -> Unit,
) {
   // Der Adapter sammelt den UiState nur, solange die App sichtbar ist.
   val state by viewModel.stateFlow.collectAsStateWithLifecycle()
   // LazyPagingItems enthält die geladenen Artikel und den Ladezustand.
   val articles = viewModel.articles.collectAsLazyPagingItems()

   // AppNavigation hält Snackbar und Navigator. Deshalb gibt der Adapter die
   // Effects über Callbacks weiter.
   EffectHandler(viewModel.effects) { effect ->
      when (effect) {
         is NewsEffect.ShowError -> onError(effect.message)
         is NewsEffect.NavigateToArticle -> onNavigateToArticle(effect.article)
      }
   }

   Scaffold(
      // imePadding hält BottomNavigation und Snackbar über der Tastatur.
      modifier = Modifier.fillMaxSize().imePadding(),
      topBar = { TopAppBar(title = { Text(stringResource(R.string.news_title)) }) },
      bottomBar = {
         AppBottomNavigation(
            topLevelKeys = topLevelKeys,
            selectedTopLevel = selectedTopLevel,
            onTopLevelSelected = onTopLevelSelected,
         )
      },
      snackbarHost = {
         // Während einer Animation sind zwei Entries sichtbar. Nur der aktive
         // zeigt Meldungen.
         if (isActiveDestination) {
            SnackbarHost(snackbarHostState, modifier = Modifier.testTag("newsSnackbarHost"))
         }
      },
   ) { innerPadding ->
      // consumeWindowInsets verhindert, dass der Inhalt die Insets ein zweites
      // Mal einrechnet.
      NewsScreen(
         state = state,
         articles = articles,
         errorMessage = viewModel::loadErrorMessage,
         // retry wiederholt nur die Seite, die gescheitert ist.
         onRetry = articles::retry,
         onIntent = viewModel::onIntent,
         modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding),
      )
   }
}

/*
 * Didaktik
 * Der Adapter verbindet NewsViewModel und NewsScreen. Er sammelt zwei Ströme:
 * den UiState und die Seiten von Paging. Effects gibt er an AppNavigation
 * weiter. Aktionen des Screens gehen als Intents an das ViewModel.
 *
 * Retry geht einen anderen Weg. Paging kennt die gescheiterte Seite. Deshalb
 * ruft der Screen retry direkt an LazyPagingItems auf und nicht am ViewModel.
 *
 * Jeder Tab hat sein eigenes Scaffold mit BottomNavigation. Die Artikelansicht
 * zeigt keine BottomNavigation. Den gewählten Tab verwaltet AppNavigation.
 *
 * Lernziele
 * - Sie können PagingData in Compose als LazyPagingItems sammeln.
 * - Sie können begründen, warum Retry hier kein Intent ist.
 */
