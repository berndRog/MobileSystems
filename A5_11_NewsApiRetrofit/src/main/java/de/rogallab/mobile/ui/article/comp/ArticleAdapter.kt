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
   allowSave: Boolean,                   // nur aus der Suche: Speichern erlaubt
   snackbarHostState: SnackbarHostState, // State ↓ (Host und Controller gehören AppNavigation)
   isActiveDestination: Boolean,         // nur aktiver Entry: Eingaben und Meldungen
   entryId: String,                      // eigene ID je Visit (Test-Tag)
   onBack: () -> Unit,                   // Event ↑ (zurück)
   onMessage: (String) -> Unit,          // Event ↑ (Text an die Snackbar)
   onError: (String) -> Unit,            // Event ↑ (Fehler an die Snackbar)
) {
   // Snackbar und Navigator in AppNavigation: Effects als Callbacks weiter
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
                  Icon(
                     imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                     contentDescription = stringResource(R.string.action_back),
                  )
               }
            },
         )
      },
      snackbarHost = {
         // nur der aktive Entry zeigt Meldungen (Animation zeigt zwei)
         if (isActiveDestination) {
            SnackbarHost(snackbarHostState, modifier = Modifier.testTag("articleSnackbarHost:$entryId"))
         }
      },
      floatingActionButton = {
         // Artikel aus der Sammlung ist schon gespeichert
         if (allowSave) {
            FloatingActionButton(
               modifier = Modifier.testTag("articleSaveFab"),
               onClick = { viewModel.onIntent(ArticleIntent.Save) },
            ) {
               Icon(
                  imageVector = Icons.Default.BookmarkAdd,
                  contentDescription = stringResource(R.string.action_save_article),
               )
            }
         }
      },
   ) { innerPadding ->
      ArticleScreen(
         article = viewModel.article,
         modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding), // Insets nicht doppelt rechnen
      )
   }
}

/*
 * Didaktik
 * Der Adapter stellt TopAppBar, FAB und Snackbar bereit. Das Scaffold hält die
 * Abstände zwischen ihnen selbst ein.
 *
 * Suche und Sammlung öffnen dieselbe Ansicht. Nur der Button zum Speichern
 * unterscheidet sich. Darüber entscheidet allowSave aus dem ArticleKey.
 *
 * Lernziele
 * - Sie können einen Screen aus zwei Stellen der App wiederverwenden.
 */
