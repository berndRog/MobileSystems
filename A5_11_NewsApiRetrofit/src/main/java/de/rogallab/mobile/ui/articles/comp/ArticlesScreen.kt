package de.rogallab.mobile.ui.articles.comp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.ui.components.SwipeCard
import de.rogallab.mobile.ui.articles.ArticlesIntent
import de.rogallab.mobile.ui.articles.ArticlesUiState
import de.rogallab.mobile.ui.common.ArticleCard

@Composable
fun ArticlesScreen(
   state: ArticlesUiState,
   onIntent: (ArticlesIntent) -> Unit,
   modifier: Modifier = Modifier,
) {
   val detailDescription = stringResource(R.string.article_open)
   val deleteDescription = stringResource(R.string.article_delete)

   Column(
      modifier = modifier.fillMaxSize(),
   ) {
      val loadFailure = state.loadFailure
      if (loadFailure != null) {
         Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
         ) {
            Text(text = loadFailure)
            Button(
               enabled = !state.isLoading,
               onClick = { onIntent(ArticlesIntent.RetryLoad) },
            ) {
               if (state.isLoading) {
                  CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
               } else {
                  Text(text = stringResource(R.string.action_retry))
               }
            }
         }
      }
      else if (state.isLoading) {
         Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
         ) {
            CircularProgressIndicator()
         }
      }
      else if (state.articles.isEmpty()) {
         Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
         ) {
            Text(text = stringResource(R.string.articles_empty))
         }
      }
      else {
         LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
               start = 16.dp,
               top = 8.dp,
               end = 16.dp,
               bottom = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
         ) {
            items(
               items = state.articles,
               // Mit der URL erkennt Compose eine Zeile auch nach einer
               // Änderung.
               key = { article -> article.url },
            ) { article ->
               SwipeCard(
                  onOpen = { onIntent(ArticlesIntent.Detail(article)) },
                  onRemove = { onIntent(ArticlesIntent.RequestRemove(article.url)) },
                  openContentDescription = detailDescription,
                  deleteContentDescription = deleteDescription,
               ) {
                  ArticleCard(
                     article = article,
                     onClick = { onIntent(ArticlesIntent.Detail(article)) },
                  )
               }
            }
         }
      }
   }
}

/*
 * Didaktik
 * Auch dieser Screen unterscheidet laden, Fehler, leere Sammlung und Liste.
 *
 * SwipeCard meldet nur die Geste. Sie löscht nichts. Der Screen sendet dafür
 * RequestRemove. Die Zeile verschwindet erst, wenn Room eine neue Liste
 * liefert.
 *
 * Lernziele
 * - Sie können eine LazyColumn mit stabilen Keys aufbauen.
 * - Sie können eine Geste in einen Intent übersetzen.
 */
