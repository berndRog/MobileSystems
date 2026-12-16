package de.rogallab.mobile.ui.news

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.INewsReadModel
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.shared.ui.network.userMessageOr
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update

@OptIn(ExperimentalCoroutinesApi::class)
class NewsViewModel(
   private val readModel: INewsReadModel,
   private val strings: IStringProvider,
   effectDelegate: EffectDelegate<NewsEffect>,
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<NewsEffect> by effectDelegate {
   private val effectsOut = EffectDispatcher<NewsEffect>(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = strings,
      _errorEffect = { NewsEffect.ShowError(it) },
      _tag = "<-NewsViewModel",
   )
   private val state = MutableStateFlow(NewsUiState())
   val stateFlow: StateFlow<NewsUiState> = state.asStateFlow()

   // Ein StateFlow meldet denselben Wert nicht zweimal. Mit revision lässt sich
   // derselbe Text noch einmal suchen.
   private data class SearchQuery(
      val text: String,
      val revision: Long,
   )
   private val query = MutableStateFlow<SearchQuery?>(null)
   // flatMapLatest beendet die alte Suche, sobald eine neue beginnt. cachedIn
   // hält die geladenen Seiten, solange das ViewModel lebt.
   val articles: Flow<PagingData<Article>> = query
      .flatMapLatest { search ->
         if (search == null) flowOf(PagingData.empty())
         else readModel.searchPaged(search.text)
      }.cachedIn(viewModelScope)

   // onIntent ist der einzige Eingang für Aktionen der UI.
   fun onIntent(intent: NewsIntent) {
      when (intent) {
         is NewsIntent.SearchTextChanged ->
            state.update { it.copy(searchText = intent.value) }
         NewsIntent.Search -> {
            val text = state.value.searchText.trim()
            // Ein leerer Suchtext bricht eine laufende Suche nicht ab.
            if (text.isBlank()) effectsOut.launchShowError(R.string.error_search_required)
            else {
               state.update { it.copy(hasSearched = true) }
               query.value = SearchQuery(text, (query.value?.revision ?: 0) + 1)
            }
         }
         is NewsIntent.Detail -> effectsOut.launchEmit(NewsEffect.NavigateToArticle(intent.article))
      }
   }

   // Für Netzwerkfehler gibt es eigene Texte. Alle anderen Fehler erhalten den
   // allgemeinen Text.
   fun loadErrorMessage(error: Throwable): String =
      error.userMessageOr(strings.getString(R.string.error_news_load), strings)
}

/*
 * Didaktik
 * Das ViewModel trennt Tippen und Suchen. SearchTextChanged ändert nur den Text
 * im UiState. Erst Search setzt query und startet damit eine Suche.
 *
 * In A5_11 bricht searchJob.cancel die alte Suche ab. Hier übernimmt
 * flatMapLatest diese Aufgabe. Beides verhindert, dass alte Treffer die neuen
 * ersetzen.
 *
 * articles steht neben dem UiState und nicht darin. PagingData ist kein
 * fertiger Wert, sondern ein Strom von Seiten. Compose sammelt ihn getrennt.
 *
 * Ohne cachedIn ginge die Liste verloren, sobald der Nutzer einen Artikel
 * öffnet. Bei der Rückkehr müsste die App alle Seiten neu laden. Nach einem
 * Ende der App durch Android sind die Seiten trotzdem weg. cachedIn hält sie
 * nur im Speicher.
 *
 * Lernziele
 * - Sie können eine Suche mit flatMapLatest durch eine neue ersetzen.
 * - Sie können erklären, wozu cachedIn dient.
 * - Sie können begründen, warum PagingData nicht im UiState steht.
 */
