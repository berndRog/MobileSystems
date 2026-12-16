package de.rogallab.mobile.ui.articles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.repositories.IArticleRepository
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ArticlesViewModel(
   private val repository: IArticleRepository,
   private val strings: IStringProvider,
   effectDelegate: EffectDelegate<ArticlesEffect>,
) : ViewModel(), IEffectSource<ArticlesEffect> by effectDelegate {

   // Der Dispatcher erzeugt Meldungs-Effects im Scope des ViewModels.
   private val effectsOut = EffectDispatcher<ArticlesEffect>(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = strings,
      _errorEffect = { ArticlesEffect.ShowError(it) },
      _messageEffect = { ArticlesEffect.ShowMessage(it) },
      _tag = "<-ArticlesViewModel",
   )

   // Zustandskopien aus der Collection bleiben über den StateFlow lesbar.
   private val state = MutableStateFlow(ArticlesUiState())
   val stateFlow: StateFlow<ArticlesUiState> = state.asStateFlow()
   private var observation: Job? = null

   // Die Beobachtung beginnt mit dem ViewModel und gehört
   // nicht zu einem Tab-Callback.
   init {
      observeArticles()
   }

   fun onIntent(intent: ArticlesIntent) {
      when (intent) {
         ArticlesIntent.RetryLoad -> if (state.value.loadFailure != null) observeArticles()
         is ArticlesIntent.Detail -> {
            effectsOut.launchEmit(ArticlesEffect.NavigateToArticle(intent.article))
         }
         is ArticlesIntent.RequestRemove -> requestRemove(intent.url)
         is ArticlesIntent.ConfirmRemove -> remove(intent.url)
      }
   }

   private fun observeArticles() {
      // Retry beendet zuerst die alte Beobachtung.
      observation?.cancel()
      state.update { it.copy(isLoading = true, loadFailure = null) }
      observation = viewModelScope.launch {
         // Room führt die beobachtete Abfrage nach Änderungen an der
         // Artikeltabelle erneut aus.
         repository.observeAll().collect { result ->
            result.onSuccess { articles ->
               state.update { it.copy(articles = articles, isLoading = false) }
            }.onFailure { throwable ->
               Alog.e("<-ArticlesViewModel", "Failed to observe articles", throwable)
               val message = strings.getString(R.string.error_articles_load)
               state.update { it.copy(loadFailure = message, isLoading = false) }
            }
         }
      }
   }

   // Die Anfrage speichert die URL im Effect.
   // Erst die bestätigte Aktion löscht.
   private fun requestRemove(url: String) {
      // Die Rückfrage nennt den Titel. Fehlt er, nennt sie die Quelle
      // oder die URL.
      val article = state.value.articles.find { it.url == url }
      val label = article?.title?.ifBlank { null }
         ?: article?.sourceName?.ifBlank { null }
         ?: url
      effectsOut.launchEmit(
         ArticlesEffect.ConfirmRemove(
            message = strings.getString(R.string.confirm_article_delete, label),
            actionLabel = strings.getString(R.string.action_confirm),
            url = url,
         ),
      )
   }

   private fun remove(url: String) {
      viewModelScope.launch {
         // Die bestätigte Aktion übergibt die URL an das lokale Repository.
         repository.remove(url)
            .onSuccess {
               // Neue Listenwerte kommen aus dem Room-Flow.
               // Der Effect meldet Erfolg.
               effectsOut.showMessage(R.string.message_article_deleted)
            }
            .onFailure { throwable ->
               effectsOut.showError(R.string.error_article_delete, throwable)
            }
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * Der Room-Flow liefert beim Sammeln die gespeicherte Artikelliste.
 * Das ViewModel übernimmt Ergebnisse als neue UiState-Werte. Die Liste folgt so
 * den Änderungen der Datenbank über die Collection im viewModelScope.
 *
 * Ein Lesefehler beendet den Flow. Der Fehler bleibt im UiState sichtbar.
 * Retry startet eine neue Beobachtung.
 *
 * Lernziele
 * - Eine reaktive Room-Abfrage von einem einmaligen REST-Request unterscheiden.
 * - Die Artikel-URL vom Löschwunsch über die Snackbar-Bestätigung
 *    bis zum DAO verfolgen.
 * - Ladezustand, Listeninhalt und einmalige Rückmeldung als getrennte Teile
 *    des MVI-Ablaufs erklären.
 */
