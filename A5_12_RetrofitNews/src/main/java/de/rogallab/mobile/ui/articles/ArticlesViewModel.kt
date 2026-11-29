package de.rogallab.mobile.ui.articles

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.delay
import de.rogallab.mobile.AppTiming
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IArticleRepository
import de.rogallab.mobile.domain.entities.Article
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

class ArticlesViewModel(
   private val _articleRepository: IArticleRepository,
   private val _stringProvider: IStringProvider,
   private val _effectDelegate: EffectDelegate<ArticlesEffect>,
   private val _timing: AppTiming = AppTiming(),
) : ViewModel(), IEffectSource<ArticlesEffect> by _effectDelegate {

   // Reuse the existing scope and transport; suspend calls preserve effect order.
   private val _effects = EffectDispatcher<ArticlesEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { ArticlesEffect.ShowError(it) },
      _messageEffect = { ArticlesEffect.ShowMessage(it) },
      _tag = "<-ArticlesViewModel",
   )

   // Holds the current snapshot of articles stored in Room.
   private val _stateFlow = MutableStateFlow(ArticlesUiState())
   val stateFlow: StateFlow<ArticlesUiState> = _stateFlow.asStateFlow()

   init {
      observeArticles()
   }

   fun onIntent(intent: ArticlesIntent) {
      when (intent) {
         is ArticlesIntent.Detail -> {
            _effects.launchEmit(ArticlesEffect.NavigateToArticle(intent.article))
         }
         is ArticlesIntent.RequestRemove -> requestRemove(intent.url)
         is ArticlesIntent.ConfirmRemove -> remove(intent.url)
      }
   }

   private fun observeArticles() {
      viewModelScope.launch {
         // Room emits a new list after every successful save or remove operation.
         delay(_timing.delayRead)

         _articleRepository.observeAll().collect { result ->
            result.onSuccess { articles ->
               _stateFlow.update { state: ArticlesUiState ->
                  state.copy(
                     articles = articles,
                     isLoading = false,
                  )
               }
            }.onFailure { throwable ->
               _stateFlow.update { state: ArticlesUiState -> state.copy(isLoading = false) }
               val fallback = _stringProvider.getString(R.string.error_articles_load)
               val error = throwable.userMessageOr(fallback, _stringProvider)
               _effects.showError(error, throwable)
            }
         }
      }
   }

   private fun requestRemove(url: String) {
      viewModelScope.launch {
         _effects.emit(ArticlesEffect.ConfirmRemove(
               message = _stringProvider.getString(R.string.confirm_article_delete),
               actionLabel = _stringProvider.getString(R.string.action_confirm),
               url = url,
            ))
      }
   }

   private fun remove(url: String) {
      viewModelScope.launch {
         // A confirmed delete is one direct repository operation.
         delay(_timing.delayWrite)

         _articleRepository.remove(url)
            .onSuccess {
               _effects.showMessage(R.string.message_article_deleted)
            }
            .onFailure { throwable ->
               val fallback = _stringProvider.getString(R.string.error_article_delete)
               val error = throwable.userMessageOr(fallback, _stringProvider)
               _effects.showError(error, throwable)
            }
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * - userMessageOr(...) löst klassifizierte Netzwerkfehler zentral in Shared/UI auf.
 *   Andere Fehler behalten den fachlichen Fallback. Der Dispatcher erhält das
 *   ursprüngliche Throwable für Logging; technische Texte gelangen nicht in die UI.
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
