package de.rogallab.mobile.ui.articles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Article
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
   private val _repository: IArticleRepository, // Sammlung beobachten, Artikel löschen (Room)
   private val _strings: IStringProvider,       // Texte aus Ressourcen, ohne Context
   // Effects; by reicht sie ohne eigenen Code weiter
   effectDelegate: EffectDelegate<ArticlesEffect>,
) : ViewModel(), IEffectSource<ArticlesEffect> by effectDelegate {

   private val _effects = EffectDispatcher<ArticlesEffect>(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = _strings,
      _errorEffect = { ArticlesEffect.ShowError(it) },
      _messageEffect = { ArticlesEffect.ShowMessage(it) },
      _tag = "<-ArticlesViewModel",
   )

   private val _stateFlow = MutableStateFlow(ArticlesUiState())
   val stateFlow: StateFlow<ArticlesUiState> = _stateFlow.asStateFlow()
   private var _observation: Job? = null

   init {
      observeArticles()
   }

   fun onIntent(intent: ArticlesIntent) {
      when (intent) {
         ArticlesIntent.RetryLoad -> {
            val state = _stateFlow.value
            if (state.loadFailure != null && !state.isLoading) observeArticles()
         }
         is ArticlesIntent.Detail -> {
            _effects.launchEmit(ArticlesEffect.NavigateToArticle(intent.article))
         }
         is ArticlesIntent.RequestRemove -> requestRemove(intent.url)
         is ArticlesIntent.ConfirmRemove -> remove(intent.url)
      }
   }

   private fun observeArticles() {
      _observation?.cancel() // Retry: alte Beobachtung beenden
      _stateFlow.update { it.copy(isLoading = true) }
      _observation = viewModelScope.launch {
         _repository.observeAll().collect { result ->
            result
               .onSuccess { articles ->
                  _stateFlow.update { it.copy(articles = articles, isLoading = false, loadFailure = null) }
               }
               .onFailure { throwable ->
                  Alog.e("<-ArticlesViewModel", "Failed to observe articles", throwable)
                  val message = _strings.getString(R.string.error_articles_load)
                  _stateFlow.update { it.copy(loadFailure = message, isLoading = false) }
               }
         }
      }
   }

   private fun requestRemove(url: String) {
      val article = findArticle(url) ?: return
      // ohne Titel: Rückfrage nennt Quelle oder URL
      val label = article.title.ifBlank { null }
         ?: article.sourceName.ifBlank { null }
         ?: url
      _effects.launchEmit(
         ArticlesEffect.ConfirmRemove(
            message = _strings.getString(R.string.confirm_article_delete, label),
            actionLabel = _strings.getString(R.string.action_confirm),
            url = url,
         ),
      )
   }

   private fun remove(url: String) {
      if (findArticle(url) == null) return
      viewModelScope.launch {
         _repository.remove(url)
            .onSuccess {
               _effects.showMessage(R.string.message_article_deleted)
            }
            .onFailure { throwable ->
               _effects.showError(R.string.error_article_delete, throwable)
            }
      }
   }

   // Liste kann sich seit der Geste geändert haben
   private fun findArticle(url: String): Article? {
      val article = _stateFlow.value.articles.find { it.url == url }
      if (article == null) {
         _effects.launchShowError(R.string.error_article_not_found)
      }
      return article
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
