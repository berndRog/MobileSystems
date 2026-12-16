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
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<ArticlesEffect> by effectDelegate {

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
 * Didaktik
 * Die gespeicherten Artikel liegen in Room. Das ViewModel beobachtet sie über
 * einen Flow. Nach jedem Write sendet Room eine neue Liste. Das gilt auch, wenn
 * die Artikelansicht im anderen Tab einen Artikel speichert.
 *
 * In diesem Projekt stehen beide Wege nebeneinander. NewsViewModel fragt den
 * Server einmal und erhält eine Antwort. ArticlesViewModel beobachtet Room und
 * erhält jede Änderung.
 *
 * Deshalb entfernt remove den Artikel nicht selbst aus dem UiState. Es löscht
 * nur die Zeile in Room.
 *
 * Löschen braucht zwei Intents. RequestRemove fragt über einen Effect nach.
 * Erst ConfirmRemove löscht. Dazwischen entscheidet der Nutzer in der Snackbar.
 *
 * Lernziele
 * - Sie können einen Flow aus Room mit einem UiState verbinden.
 * - Sie können Beobachten und einmaliges Abrufen vergleichen.
 * - Sie können eine Rückfrage vor dem Löschen umsetzen.
 */
