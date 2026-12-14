package de.rogallab.mobile.ui.articles

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.delay
import de.rogallab.mobile.AppTiming
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IArticleRepository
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

   // Der Dispatcher erzeugt Meldungs-Effects im Scope des ViewModels.
   private val _effects = EffectDispatcher<ArticlesEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { ArticlesEffect.ShowError(it) },
      _messageEffect = { ArticlesEffect.ShowMessage(it) },
      _tag = "<-ArticlesViewModel",
   )

   // Zustandskopien aus der Collection bleiben über den StateFlow lesbar.
   private val _stateFlow = MutableStateFlow(ArticlesUiState())
   val stateFlow: StateFlow<ArticlesUiState> = _stateFlow.asStateFlow()

   // Die Beobachtung beginnt mit dem ViewModel und gehört
   // nicht zu einem Tab-Callback.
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
         delay(_timing.delayRead)

         // Room führt die beobachtete Abfrage nach Änderungen an der
         // Artikeltabelle erneut aus.
         _articleRepository.observeAll().collect { result ->
            result.onSuccess { articles ->
               _stateFlow.update { state ->
                  state.copy(articles = articles, isLoading = false)
               }
            }.onFailure { throwable ->
               _stateFlow.update { state -> state.copy(isLoading = false) }
               val fallback = _stringProvider.getString(R.string.error_articles_load)
               val error = throwable.userMessageOr(fallback, _stringProvider)
               _effects.showError(error, throwable)
            }
         }
      }
   }

   // Die Anfrage speichert die URL im Effect.
   // Erst die bestätigte Aktion löscht.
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
         // Die bestätigte Aktion übergibt die URL an das lokale Repository.
         delay(_timing.delayWrite)

         _articleRepository.remove(url)
            .onSuccess {
               // Neue Listenwerte kommen aus dem Room-Flow.
               // Der Effect meldet Erfolg.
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
 * Der Room-Flow liefert beim Sammeln die gespeicherte Artikelliste.
 * Das ViewModel übernimmt Ergebnisse als neue UiState-Werte. Die Liste folgt so
 * den Änderungen der Datenbank über die Collection im viewModelScope.
 *
 * Lernziele
 * - Eine reaktive Room-Abfrage von einem einmaligen REST-Request unterscheiden.
 * - Die Artikel-URL vom Löschwunsch über die Snackbar-Bestätigung
 *    bis zum DAO verfolgen.
 * - Ladezustand, Listeninhalt und einmalige Rückmeldung als getrennte Teile
 *    des MVI-Ablaufs erklären.
 */
