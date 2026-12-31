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
   state: NewsUiState,                  // State ↓ (Suchtext, Treffer, Laden, Fehler)
   articles: LazyPagingItems<Article>,  // State ↓ (Seiten und Ladezustand)
   errorMessage: (Throwable) -> String, // Fehlertext vom ViewModel
   onRetry: () -> Unit,                 // Event ↑ (Seite erneut laden)
   onIntent: (NewsIntent) -> Unit,      // Event ↑ (jede Aktion als Intent)
   modifier: Modifier = Modifier,
) {
   val focusManager = LocalFocusManager.current
   // ohne Fokus schließt die Tastatur: Treffer werden sichtbar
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
            onIntent(NewsIntent.SearchTextChange(value))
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
            onSearch = { search() },
         ),
      )

      // alte Treffer bleiben bis zur ersten neuen Seite: refresh entscheidet
      val refresh = articles.loadState.refresh
      when {
         !state.hasSearched -> Unit // empty() sendet keinen LoadState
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
            // neue Suche: neue LazyColumn, beginnt oben
            LazyColumn(
               modifier = Modifier.fillMaxSize().testTag("newsPagingList"),
               contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp),
               verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
               // URLs können doppelt kommen: kein eigener Key, sonst Absturz
               items(count = articles.itemCount) { index ->
                  // Zugriff meldet die Position: Paging lädt rechtzeitig nach
                  articles[index]?.let { article ->
                     ArticleCard(article = article, onClick = { onIntent(NewsIntent.Detail(article)) })
                  }
               }
               // am Ende: Zustand der nächsten Seite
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
