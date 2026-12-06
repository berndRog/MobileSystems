package de.rogallab.mobile.ui.news

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.INewsReadModel
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.shared.ui.network.userMessageOr
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update

@OptIn(ExperimentalCoroutinesApi::class)
class NewsViewModel(
   private val _newsReadModel: INewsReadModel,
   private val _stringProvider: IStringProvider,
   private val _effectDelegate: EffectDelegate<NewsEffect>,
   private val _timing: AppTiming = AppTiming(),
) : ViewModel(), IEffectSource<NewsEffect> by _effectDelegate {
   private val _effects = EffectDispatcher<NewsEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { NewsEffect.ShowError(it) },
      _tag = "<-NewsViewModel",
   )
   private val _stateFlow = MutableStateFlow(NewsUiState())
   val stateFlow: StateFlow<NewsUiState> = _stateFlow.asStateFlow()

   // A revision permits an explicit repeat of the same submitted query.
   private data class Search(val text: String, val revision: Long)
   private val searches = MutableStateFlow<Search?>(null)
   val articles = searches.flatMapLatest { search ->
      if (search == null) flow { emit(PagingData.empty<Article>()) }
      else flow {
         delay(_timing.delayRead)
         _newsReadModel.searchPaged(search.text).collect {
            emit(it)
            _stateFlow.update { state -> state.copy(isSubmitting = false) }
         }
      }
   }.cachedIn(viewModelScope)

   fun onIntent(intent: NewsIntent) {
      when (intent) {
         is NewsIntent.SearchTextChanged ->
            _stateFlow.update { it.copy(searchText = intent.value) }
         NewsIntent.Search -> {
            val text = _stateFlow.value.searchText.trim()
            if (text.isBlank()) _effects.launchShowError(R.string.error_search_required)
            else {
               _stateFlow.update { it.copy(hasSearched = true, isSubmitting = true) }
               searches.value = Search(text, (searches.value?.revision ?: 0) + 1)
            }
         }
         is NewsIntent.Detail -> _effects.launchEmit(NewsEffect.NavigateToArticle(intent.article))
      }
   }

   // LoadState errors are persistent UI feedback, not repeated Snackbar effects.
   fun loadErrorMessage(error: Throwable): String =
      error.userMessageOr(_stringProvider.getString(R.string.error_news_load), _stringProvider)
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
