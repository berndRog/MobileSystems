package de.rogallab.mobile.ui.news

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.INewsReadModel
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.shared.ui.network.userMessageOr
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class NewsViewModel(
   private val _readModel: INewsReadModel,
   private val _strings: IStringProvider,
   effectDelegate: EffectDelegate<NewsEffect>,
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<NewsEffect> by effectDelegate {

   private val _effects = EffectDispatcher<NewsEffect>(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = _strings,
      _errorEffect = { NewsEffect.ShowError(it) },
      _tag = "<-NewsViewModel",
   )

   private val _stateFlow = MutableStateFlow(NewsUiState())
   val stateFlow: StateFlow<NewsUiState> = _stateFlow.asStateFlow()
   private var _searchJob: Job? = null

   // onIntent ist der einzige Eingang für Aktionen der UI.
   fun onIntent(intent: NewsIntent) {
      when (intent) {
         is NewsIntent.SearchTextChange -> changeSearchText(intent.searchText)
         NewsIntent.Search -> search()
         NewsIntent.RetryLoad -> {
            val state = _stateFlow.value
            if (state.loadFailure != null && !state.isLoading) search(retrying = true)
         }
         is NewsIntent.Detail -> _effects.launchEmit(NewsEffect.NavigateToArticle(intent.article))
      }
   }

   private fun changeSearchText(searchText: String) =
      _stateFlow.update { it.copy(searchText = searchText) }

   private fun search(retrying: Boolean = false) {
      // Ein leerer Suchtext bricht eine laufende Suche nicht ab.
      val searchText = _stateFlow.value.searchText.trim()
      if (searchText.isBlank()) {
         _effects.launchShowError(R.string.error_search_required)
         return
      }

      // Eine neue Suche ersetzt die laufende. Die abgebrochene Suche ändert den
      // UiState nicht mehr.
      _searchJob?.cancel()
      _stateFlow.update {
         it.copy(
            articles = emptyList(),
            isLoading = true,
            loadFailure = if (retrying) it.loadFailure else null,
            hasSearched = true,
         )
      }
      _searchJob = viewModelScope.launch {
         _readModel.search(searchText).onSuccess { articles ->
            _stateFlow.update { it.copy(articles = articles, isLoading = false, loadFailure = null) }
         }.onFailure { throwable ->
            Alog.e("<-NewsViewModel", "Failed to search news", throwable)
            // Für Netzwerkfehler gibt es eigene Texte. Alle anderen Fehler
            // erhalten den allgemeinen Text.
            val fallback = _strings.getString(R.string.error_news_load)
            val message = throwable.userMessageOr(fallback, _strings)
            _stateFlow.update { it.copy(loadFailure = message, isLoading = false) }
         }
      }
   }
}

/*
 * Didaktik
 * Das ViewModel trennt Tippen und Suchen. SearchTextChange ändert nur den Text
 * im UiState. Erst Search sendet einen Request. Ein Request pro Buchstabe würde
 * das Kontingent der API schnell verbrauchen.
 *
 * Der Nutzer kann schon wieder suchen, während die erste Antwort noch fehlt.
 * Antworten kommen nicht immer in der Reihenfolge der Anfragen an. Ohne cancel
 * könnten alte Treffer die neuen ersetzen.
 *
 * Nach cancel wirft search eine CancellationException. Dann läuft weder
 * onSuccess noch onFailure. Nur die neueste Suche ändert also Treffer,
 * Ladeanzeige und Fehler.
 *
 * Ein Ladefehler bleibt im UiState sichtbar. Retry sucht noch einmal mit dem
 * Text, der gerade im Suchfeld steht. Ein leerer Suchtext ist dagegen nur eine
 * kurze Meldung und deshalb ein Effect.
 *
 * Lernziele
 * - Sie können eine Eingabe von der ausgelösten Aktion trennen.
 * - Sie können eine laufende Coroutine durch eine neue ersetzen.
 * - Sie können ein Result mit onSuccess und onFailure verarbeiten.
 */
