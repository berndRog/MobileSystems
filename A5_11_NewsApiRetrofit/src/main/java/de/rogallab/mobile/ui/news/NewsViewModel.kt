package de.rogallab.mobile.ui.news

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.delay
import de.rogallab.mobile.AppTiming
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.INewsReadModel
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.ui.network.userMessageOr
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.shared.domain.IEffectSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class NewsViewModel(
   private val _newsReadModel: INewsReadModel,
   private val _stringProvider: IStringProvider,
   private val _effectDelegate: EffectDelegate<NewsEffect>
) : ViewModel(), IEffectSource<NewsEffect> by _effectDelegate {

   private val _effects = EffectDispatcher<NewsEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { NewsEffect.ShowError(it) },
      _tag = "<-NewsViewModel",
   )

   // Nur das ViewModel schreibt den UiState. Der Adapter sammelt den lesbaren
   // StateFlow und reicht seinen Wert an den Screen weiter.
   private val _stateFlow = MutableStateFlow(NewsUiState())
   val stateFlow: StateFlow<NewsUiState> = _stateFlow.asStateFlow()

   // Der zentrale Einstieg ordnet die Intents der passenden Listenaktion zu.
   fun onIntent(intent: NewsIntent) {
      when (intent) {
         is NewsIntent.SearchTextChanged -> changeSearchText(intent.value)
         NewsIntent.Search -> search()
         is NewsIntent.Detail -> _effects.launchEmit(NewsEffect.NavigateToArticle(intent.article))
      }
   }

   private fun changeSearchText(searchText: String) =
      _stateFlow.update { state ->
         state.copy(searchText = searchText)
      }

   private fun search() {
      // 1. Den Suchtext für diesen Request normalisieren und leer ablehnen.
      val searchText = _stateFlow.value.searchText.trim()
      if (searchText.isBlank()) {
         _effects.launchShowError(R.string.error_search_required)
         return
      }

      // 2. Den erfassten Text im viewModelScope suchen. Weitere Eingaben
      //    ändern den Text dieses Requests nicht.
      _stateFlow.update { state: NewsUiState -> state.copy(isLoading = true) }
      viewModelScope.launch {
         // Das ReadModel klassifiziert technische Fehler.
         // Das ViewModel wählt den lokalisierten Meldungstext.
         try {
            val articles = _newsReadModel.search(searchText).getOrThrow()
            // 3. Nach dem suspendierenden Abruf den Abbruch prüfen.
            //    update liest den aktuellen UiState, damit copy
            //    nur die Treffer ersetzt.
            currentCoroutineContext().ensureActive()
            _stateFlow.update { state -> state.copy(articles = articles) }
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            val fallback = _stringProvider.getString(R.string.error_news_load)
            val error = exception.userMessageOr(fallback, _stringProvider)
            _effects.showError(error, exception)
         }
         finally {
            _stateFlow.update { state -> state.copy(isLoading = false) }
         }
      }
   }



}

/*
 * Didaktik und Lernziele
 *
 * Der Search-Intent löst einen One-Shot Read für den aktuellen Suchtext aus.
 * Das ViewModel hält Suchtext, Treffer und Ladezustand im StateFlow.
 * Die Snackbar bei einem Fehler und das Öffnen eines Artikels
 * sind einmalige Effects.
 *
 * Jeder gültige Search-Intent startet seine eigene Coroutine im viewModelScope.
 * Mehrere Antworten können in anderer Reihenfolge eintreffen als die Requests.
 * Jede erfolgreiche Suche kann ihre Treffer übernehmen, auch wenn inzwischen
 * eine neuere Suche gestartet wurde. Jede Coroutine setzt das gemeinsame
 * Ladeflag in finally zurück, auch wenn weitere Requests noch laufen.
 *
 * Lernziele
 * - Rohwerte aus der UI und den Suchtext für den Request unterscheiden.
 * - Einen Such-Intent über einen ReadModel-Port ausführen
 *    und Ergebnisse mit copy übernehmen.
 * - Über getOrThrow auf Fehler reagieren und Cancellation weiterreichen.
 * - Lokalisierte Fehlermeldungen als einmalige Effects anfordern.
 * - Die Lebensdauer einer ViewModel-Coroutine und die Folgen
 *    überlappender Requests erklären.
 */
