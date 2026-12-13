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
   val state by viewModel.stateFlow.collectAsStateWithLifecycle()
   val articles = viewModel.articles.collectAsLazyPagingItems()

   EffectHandler(viewModel.effects) { effect ->
      when (effect) {
         is NewsEffect.ShowError -> onError(effect.message)
         is NewsEffect.NavigateToArticle -> onNavigateToArticle(effect.article)
      }
   }

   Scaffold(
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
         if (isActiveDestination) {
            SnackbarHost(snackbarHostState, modifier = Modifier.testTag("newsSnackbarHost"))
         }
      },
   ) { innerPadding ->
      NewsScreen(
         state = state,
         articles = articles,
         errorMessage = viewModel::loadErrorMessage,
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
 * Didaktik und Lernziele
 *
 * AppNavigation besitzt Snackbar-Zustand, Controller-Scope und Tab-Auswahl.
 * Der Adapter besitzt Scaffold, TopAppBar, aktiven Host und BottomNavigation.
 * innerPadding wird einmal angewendet und konsumiert. Der Screen rendert Inhalt.
 * imePadding am gesamten Scaffold hält BottomNavigation, Snackbar und Suchbereich
 * oberhalb der Tastatur. Die BottomNavigation bleibt auch beim Suchen erreichbar.
 * Effects und fachliche ViewModel-Verarbeitung bleiben unverändert.
 */
