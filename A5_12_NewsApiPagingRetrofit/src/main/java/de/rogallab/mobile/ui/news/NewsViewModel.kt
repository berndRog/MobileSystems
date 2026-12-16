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

   // A revision permits an explicit repeat of the same submitted query.
   private data class SearchQuery(
      val text: String,
      val revision: Long,
   )
   private val query = MutableStateFlow<SearchQuery?>(null)
   val articles: Flow<PagingData<Article>> = query
      .flatMapLatest { search ->
         if (search == null) flowOf(PagingData.empty())
         else readModel.searchPaged(search.text)
      }.cachedIn(viewModelScope)

   fun onIntent(intent: NewsIntent) {
      when (intent) {
         is NewsIntent.SearchTextChanged ->
            state.update { it.copy(searchText = intent.value) }
         NewsIntent.Search -> {
            val text = state.value.searchText.trim()
            if (text.isBlank()) effectsOut.launchShowError(R.string.error_search_required)
            else {
               state.update { it.copy(hasSearched = true) }
               query.value = SearchQuery(text, (query.value?.revision ?: 0) + 1)
            }
         }
         is NewsIntent.Detail -> effectsOut.launchEmit(NewsEffect.NavigateToArticle(intent.article))
      }
   }

   // LoadState errors are persistent UI feedback, not repeated Snackbar effects.
   fun loadErrorMessage(error: Throwable): String =
      error.userMessageOr(strings.getString(R.string.error_news_load), strings)
}

/*
 * Didaktik und Lernziele
 *
 * Eingabetext und abgeschickte Suche sind getrennt. Nur Search startet einen
 * neuen Pager; flatMapLatest beendet den vorherigen Suchdatenstrom. cachedIn
 * erhält geladene Seiten im ViewModel über den Wechsel zur Detailansicht.
 * PagingData enthält Artikel, NewsUiState nur den Formularzustand.
 * LoadState steuert Ladeanzeige und Retry; Navigation bleibt ein Effect.
 * Shared/UI lokalisiert Fehler, technische Ursachen bleiben für Diagnose erhalten.
 */
