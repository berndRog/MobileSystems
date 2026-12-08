package de.rogallab.mobile.ui.article.comp

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.ui.article.ArticleEffect
import de.rogallab.mobile.ui.article.ArticleIntent
import de.rogallab.mobile.ui.article.ArticleViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleAdapter(
   viewModel: ArticleViewModel,
   allowSave: Boolean,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   entryId: String,
   onBack: () -> Unit,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
) {
   EffectHandler(viewModel.effects) { effect ->
      when (effect) {
         is ArticleEffect.ShowMessage -> onMessage(effect.message)
         is ArticleEffect.ShowError -> onError(effect.message)
      }
   }

   Scaffold(
      modifier = Modifier.fillMaxSize().imePadding(),
      topBar = {
         TopAppBar(
            title = { Text(stringResource(R.string.article_title)) },
            navigationIcon = {
               IconButton(onClick = onBack) {
                  Icon(Icons.AutoMirrored.Filled.ArrowBack,
                     contentDescription = stringResource(R.string.action_back))
               }
            },
         )
      },
      snackbarHost = {
         if (isActiveDestination) {
            SnackbarHost(snackbarHostState, modifier = Modifier.testTag("articleSnackbarHost:$entryId"))
         }
      },
      floatingActionButton = {
         if (allowSave) {
            FloatingActionButton(
               modifier = Modifier.testTag("articleSaveFab"),
               onClick = { viewModel.onIntent(ArticleIntent.Save) },
            ) {
               Icon(Icons.Default.BookmarkAdd,
                  contentDescription = stringResource(R.string.action_save_article))
            }
         }
      },
   ) { innerPadding ->
      ArticleScreen(
         article = viewModel.article,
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
 * Das Artikel-Scaffold kennt FAB und Snackbar und koordiniert deren Abstand.
 * Es besitzt keine BottomNavigation. Zurück führt zum jeweiligen Herkunfts-Tab.
 * Der gemeinsame Controller-Scope bleibt in AppNavigation und überlebt dieses Ziel.
 * Nur der aktive Besuch komponiert einen Host; identische Artikel können mehrere
 * unabhängige Besuche besitzen. Standard-Inset-Verarbeitung und konsumiertes Padding
 * ersetzen manuelle Abstände. Die WebView bleibt im Screen unverändert eingebunden.
 */
