package de.rogallab.mobile.ui.article

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.domain.repositories.IArticleRepository
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import kotlinx.coroutines.launch

class ArticleViewModel(
   val article: Article,                          // bleibt im Visit gleich: kein UiState nötig
   private val _repository: IArticleRepository,   // Artikel speichern (Room)
   strings: IStringProvider,                      // Texte aus Ressourcen, ohne Context
   effectDelegate: EffectDelegate<ArticleEffect>, // Effects; by reicht sie ohne eigenen Code weiter
) : ViewModel(), IEffectSource<ArticleEffect> by effectDelegate {

   private val _effects = EffectDispatcher<ArticleEffect>(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = strings,
      _errorEffect = { ArticleEffect.ShowError(it) },
      _messageEffect = { ArticleEffect.ShowMessage(it) },
      _tag = "<-ArticleViewModel",
   )

   fun onIntent(intent: ArticleIntent) {
      when (intent) {
         ArticleIntent.Save -> save()
      }
   }

   private fun save() {
      viewModelScope.launch {
         _repository.save(article)
            .onSuccess {
               _effects.showMessage(R.string.message_article_saved)
            }
            .onFailure { throwable ->
               _effects.showError(R.string.error_article_save, throwable)
            }
      }
   }
}

/*
 * Didaktik
 * Dieses ViewModel lädt nichts. Die News API kann keinen einzelnen Artikel
 * liefern. Der ganze Artikel kommt deshalb mit dem ArticleKey. In A5_01 reicht
 * eine ID, denn dort lädt der Editor die Person aus Room.
 *
 * Save schreibt den Artikel in die lokale Sammlung. Die Ansicht bleibt danach
 * offen. Erfolg und Fehler sind kurze Meldungen und deshalb Effects.
 *
 * Lernziele
 * - Sie können entscheiden, ob ein Key eine ID oder ein ganzes Objekt enthält.
 * - Sie können erkennen, wann ein ViewModel keinen UiState braucht.
 */
