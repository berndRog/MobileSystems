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

   // Reuse the existing scope and transport; suspend calls preserve effect order.
   private val effectsOut = EffectDispatcher<ArticlesEffect>(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = strings,
      _errorEffect = { ArticlesEffect.ShowError(it) },
      _messageEffect = { ArticlesEffect.ShowMessage(it) },
      _tag = "<-ArticlesViewModel",
   )

   private val state = MutableStateFlow(ArticlesUiState())
   val stateFlow: StateFlow<ArticlesUiState> = state.asStateFlow()
   private var observation: Job? = null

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
         // Room emits a new list after every successful save or remove operation.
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

   private fun requestRemove(url: String) {
      val article = state.value.articles.find { it.url == url }
      // Manche Artikel haben keinen Titel. Dann nennt die Rückfrage die Quelle
      // oder die URL.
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
         // A confirmed delete is one direct repository operation.
         repository.remove(url)
            .onSuccess {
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
 * - EffectDispatcher bereitet Meldungen auf und sendet über denselben Delegate.
 *   Persistente Fehler und fachliche Entscheidungen bleiben im ViewModel.
 * - launch-Aufrufe starten Versand aus Intents; showError, showMessage und emit
 *   bleiben im Kontext laufender Operationen und erhalten deren Reihenfolge.
 * - Result-Callbacks, try/catch/finally, Guards und technische Cleanup-Abläufe
 *   bleiben erhalten. Ein Fehler wird am Aufrufer nicht zusätzlich protokolliert.
 *
 * Lernziele:
 * - Meldungsaufbereitung von fachlicher Fehlerbehandlung unterscheiden.
 * - Coroutine-Lebensdauer und sequenziellen Versand typisierter Effects erhalten.
 *
 * - ArticlesViewModel beobachtet die lokal gespeicherten Artikel reaktiv. Nach
 *   Änderungen liefert Room über das Repository automatisch einen neuen Zustand.
 *
 * - Die Löschbestätigung ist ein UI-Effect; erst ConfirmRemove führt den
 *   Repository-Zugriff aus. Erfolg und Fehler werden ebenfalls als Effects gemeldet.
 *
 * - Ein ArticleUcRemove würde aktuell nur IArticleRepository.remove(...) ohne
 *   zusätzliche Regel weiterreichen. Deshalb bleibt der direkte Zugriff bewusst
 *   bestehen. Bei Undo, Synchronisation oder zusätzlicher Dateibereinigung wäre
 *   ein Use Case dagegen fachlich begründet.
 *
 * Lernziele:
 *
 * - Einen Room-Flow in beobachtbaren UI-State überführen.
 * - Bestätigung, Zustandsänderung und einmalige Rückmeldung trennen.
 * - Den Einsatz eines Use Cases an zusätzlicher Anwendungslogik festmachen.
 */
