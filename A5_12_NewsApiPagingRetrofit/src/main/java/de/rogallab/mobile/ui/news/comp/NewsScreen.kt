package de.rogallab.mobile.ui.news.comp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Button
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import de.rogallab.mobile.domain.entities.Article
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.R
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
            IconButton(onClick = { onIntent(NewsIntent.Search) }) {
               Icon(
                  imageVector = Icons.Default.Search,
                  contentDescription = stringResource(R.string.action_search),
               )
            }
         },
         keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
         keyboardActions = KeyboardActions(
            onSearch = { onIntent(NewsIntent.Search) }
         ),
      )


      LazyColumn(
         modifier = Modifier.fillMaxSize().testTag("newsPagingList"),
         contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp),
         verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
         // Index-Keys tolerieren doppelte URLs in einer veränderlichen API mit Seitennummern.
         items(count = articles.itemCount) { index ->
            articles[index]?.let { article ->
               ArticleCard(article = article, onClick = { onIntent(NewsIntent.Detail(article)) })
            }
         }
         val refresh = articles.loadState.refresh
         val append = articles.loadState.append
         when {
            refresh is LoadState.Loading || append is LoadState.Loading ->
               item { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                  CircularProgressIndicator()
               } }
            refresh is LoadState.Error ->
               item { PagingError(message = errorMessage(refresh.error), onRetry = onRetry) }
            append is LoadState.Error ->
               item { PagingError(message = errorMessage(append.error), onRetry = onRetry) }
            state.hasSearched && articles.itemCount == 0 ->
               item { Text(stringResource(R.string.news_empty)) }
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
 * Didaktik und Lernziele
 *
 * Der Screen rendert Suche, Paging-Artikel und LoadState einschließlich Retry.
 * Scaffold, Toolbar, BottomNavigation und Snackbar gehören zum Adapter.
 * Der übergebene Modifier wird einmal am äußeren Layout angewendet.
 * LazyColumn erhält ihren speicherbaren Scrollzustand über den NavEntry-Decorator;
 * cachedIn hält die dazugehörigen Seiten nur während der ViewModel-Lebensdauer.
 */
