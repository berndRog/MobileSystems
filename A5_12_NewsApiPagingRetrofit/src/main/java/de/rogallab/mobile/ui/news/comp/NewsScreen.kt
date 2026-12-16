package de.rogallab.mobile.ui.news.comp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.ui.common.ArticleCard
import de.rogallab.mobile.ui.news.NewsIntent
import de.rogallab.mobile.ui.news.NewsUiState

@Composable
fun NewsScreen(
   state: NewsUiState,
   articles: LazyPagingItems<Article>,
   errorMessage: (Throwable) -> String,
   onRetry: () -> Unit,
   onIntent: (NewsIntent) -> Unit,
   modifier: Modifier = Modifier,
) {
   val focusManager = LocalFocusManager.current
   // Ohne Fokus schließt sich die Tastatur. So sind die Treffer sichtbar.
   val search = {
      focusManager.clearFocus()
      onIntent(NewsIntent.Search)
   }

   Column(
      modifier = modifier.fillMaxSize(),
   ) {
      OutlinedTextField(
         value = state.searchText,
         onValueChange = { value ->
            onIntent(NewsIntent.SearchTextChanged(value))
         },
         modifier = Modifier
            .fillMaxWidth()
            .testTag("newsSearchField")
            .padding(horizontal = 16.dp, vertical = 8.dp),
         label = { Text(stringResource(R.string.search_hint)) },
         singleLine = true,
         trailingIcon = {
            IconButton(onClick = search) {
               Icon(
                  imageVector = Icons.Default.Search,
                  contentDescription = stringResource(R.string.action_search),
               )
            }
         },
         keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
         keyboardActions = KeyboardActions(
            onSearch = { search() }
         ),
      )

      // Paging behält die alten Treffer, bis die erste Seite einer neuen Suche
      // da ist. Deshalb entscheidet refresh, ob der Screen die Liste zeigt.
      val refresh = articles.loadState.refresh
      when {
         // PagingData.empty() sendet keinen LoadState. Vor der ersten Suche
         // bliebe refresh deshalb bei Loading.
         !state.hasSearched -> Unit
         refresh is LoadState.Loading -> {
            Column(
               modifier = Modifier.fillMaxSize(),
               verticalArrangement = Arrangement.Center,
               horizontalAlignment = Alignment.CenterHorizontally,
            ) {
               CircularProgressIndicator()
            }
         }
         refresh is LoadState.Error -> {
            Column(
               modifier = Modifier.fillMaxSize().padding(24.dp),
               verticalArrangement = Arrangement.Center,
               horizontalAlignment = Alignment.CenterHorizontally,
            ) {
               PagingError(message = errorMessage(refresh.error), onRetry = onRetry)
            }
         }
         articles.itemCount == 0 -> {
            Column(
               modifier = Modifier.fillMaxSize().padding(24.dp),
               verticalArrangement = Arrangement.Center,
               horizontalAlignment = Alignment.CenterHorizontally,
            ) {
               Text(text = stringResource(R.string.news_empty))
            }
         }
         else -> {
            // Eine neue Suche erzeugt die LazyColumn neu. Sie beginnt oben.
            LazyColumn(
               modifier = Modifier.fillMaxSize().testTag("newsPagingList"),
               contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp),
               verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
               // Die API kann eine URL doppelt liefern. Ein doppelter Key führt
               // zum Absturz. Ohne eigenen Key verwendet Compose die Position.
               items(count = articles.itemCount) { index ->
                  // Dieser Zugriff meldet Paging die Position. So lädt es
                  // rechtzeitig die nächste Seite.
                  articles[index]?.let { article ->
                     ArticleCard(article = article, onClick = { onIntent(NewsIntent.Detail(article)) })
                  }
               }
               // Am Ende der Liste steht der Zustand der nächsten Seite.
               when (val append = articles.loadState.append) {
                  is LoadState.Loading ->
                     item {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                           CircularProgressIndicator()
                        }
                     }
                  is LoadState.Error ->
                     item { PagingError(message = errorMessage(append.error), onRetry = onRetry) }
                  is LoadState.NotLoading -> Unit
               }
            }
         }
      }
   }
}

@Composable
private fun PagingError(
   message: String,
   onRetry: () -> Unit,
) {
   Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
   ) {
      Text(message)
      Button(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
   }
}

/*
 * Didaktik
 * Paging kennt zwei wichtige Ladezustände. refresh gehört zur ersten Seite,
 * append zu jeder weiteren. Der Nutzer erlebt beide ganz verschieden.
 *
 * Bei refresh gibt es noch keine passenden Treffer. Ladeanzeige oder Fehler
 * stehen deshalb anstelle der Liste. Bei append gibt es schon Treffer. Sie
 * bleiben sichtbar, und der Zustand steht am Ende der Liste.
 *
 * Suchsymbol und Suchtaste der Tastatur lösen dieselbe Funktion aus. Das
 * Schließen der Tastatur gehört zur UI. Das ViewModel weiß davon nichts.
 *
 * Lernziele
 * - Sie können refresh und append in der Oberfläche unterscheiden.
 * - Sie können LazyPagingItems in einer LazyColumn anzeigen.
 * - Sie können einen Fehler beim Nachladen zeigen, ohne Treffer zu verlieren.
 */
