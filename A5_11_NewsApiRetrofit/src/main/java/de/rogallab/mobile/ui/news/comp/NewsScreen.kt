package de.rogallab.mobile.ui.news.comp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import de.rogallab.mobile.R
import de.rogallab.mobile.ui.common.ArticleCard
import de.rogallab.mobile.ui.news.NewsIntent
import de.rogallab.mobile.ui.news.NewsUiState

@Composable
fun NewsScreen(
   state: NewsUiState,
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

      // Das Suchfeld bleibt immer sichtbar. Darunter steht genau einer der
      // folgenden Zustände.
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
               onClick = { onIntent(NewsIntent.RetryLoad) },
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
      else if (state.hasSearched && state.articles.isEmpty()) {
         Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
         ) {
            Text(text = stringResource(R.string.news_empty))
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
               // Mit der URL erkennt Compose eine Zeile auch in einer neuen
               // Liste.
               key = { article -> article.url },
            ) { article ->
               ArticleCard(
                  article = article,
                  onClick = { onIntent(NewsIntent.Detail(article)) },
               )
            }
         }
      }
   }
}

/*
 * Didaktik
 * Der Screen zeigt nur den UiState an. Er entscheidet nicht, was eine Suche
 * bedeutet. Das ViewModel tut das.
 *
 * Suchsymbol und Suchtaste der Tastatur lösen dieselbe Funktion aus. Das
 * Schließen der Tastatur gehört zur UI. Das ViewModel weiß davon nichts.
 *
 * Unter dem Suchfeld gibt es vier Fälle: laden, Fehler, keine Treffer und
 * Liste. Jeder Fall zeigt dem Nutzer etwas anderes. Eine leere Fläche würde ihn
 * im Unklaren lassen.
 *
 * Lernziele
 * - Sie können Laden, Fehler, leeres Ergebnis und Liste unterscheiden.
 * - Sie können Aufgaben der UI vom ViewModel trennen.
 */
