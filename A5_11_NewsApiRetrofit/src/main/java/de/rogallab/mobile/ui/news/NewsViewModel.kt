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

   // Nur das ViewModel schreibt den UiState. Der Adapter sammelt den lesbaren
   // StateFlow und reicht seinen Wert an den Screen weiter.
   private val state = MutableStateFlow(NewsUiState())
   val stateFlow: StateFlow<NewsUiState> = state.asStateFlow()
   private var searchJob: Job? = null

   // Der zentrale Einstieg ordnet die Intents der passenden Listenaktion zu.
   fun onIntent(intent: NewsIntent) {
      when (intent) {
         is NewsIntent.SearchTextChanged -> changeSearchText(intent.value)
         NewsIntent.Search -> search()
         NewsIntent.RetryLoad -> if (state.value.loadFailure != null) search()
         is NewsIntent.Detail -> effectsOut.launchEmit(NewsEffect.NavigateToArticle(intent.article))
      }
   }

   private fun changeSearchText(searchText: String) =
      state.update { it.copy(searchText = searchText) }

   private fun search() {
      // Ein leerer Suchtext ändert weder die Treffer noch eine laufende Suche.
      val searchText = state.value.searchText.trim()
      if (searchText.isBlank()) {
         effectsOut.launchShowError(R.string.error_search_required)
         return
      }

      // Eine neue Suche ersetzt die laufende. Die abgebrochene Suche ändert
      // den UiState nicht mehr.
      searchJob?.cancel()
      state.update {
         it.copy(articles = emptyList(), isLoading = true, loadFailure = null, hasSearched = true)
      }
      searchJob = viewModelScope.launch {
         readModel.search(searchText).onSuccess { articles ->
            state.update { it.copy(articles = articles, isLoading = false) }
         }.onFailure { throwable ->
            Alog.e("<-NewsViewModel", "Failed to search news", throwable)
            // Das ReadModel klassifiziert technische Fehler.
            // Das ViewModel wählt den lokalisierten Meldungstext.
            val fallback = strings.getString(R.string.error_news_load)
            val message = throwable.userMessageOr(fallback, strings)
            state.update { it.copy(loadFailure = message, isLoading = false) }
         }
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * Der Search-Intent löst einen One-Shot Read für den aktuellen Suchtext aus.
 * Das ViewModel hält Suchtext, Treffer, Ladezustand und Ladefehler im
 * StateFlow. Ein leerer Suchtext und das Öffnen eines Artikels sind
 * einmalige Effects.
 *
 * Eine neue Suche bricht die laufende ab. Nur die neueste Suche schreibt
 * deshalb Treffer, Ladezustand und Ladefehler. RetryLoad wiederholt die
 * Suche nach einem Ladefehler mit dem aktuellen Suchtext.
 *
 * Lernziele
 * - Rohwerte aus der UI und den Suchtext für den Request unterscheiden.
 * - Einen Such-Intent über einen ReadModel-Port ausführen
 *    und Ergebnisse mit copy übernehmen.
 * - Ein Result mit onSuccess und onFailure auswerten.
 * - Die Lebensdauer einer ViewModel-Coroutine erklären und eine laufende
 *    Suche durch eine neue ersetzen.
 */
