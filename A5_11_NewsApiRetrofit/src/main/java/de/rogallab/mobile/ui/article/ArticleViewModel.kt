package de.rogallab.mobile.ui.article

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
import kotlinx.coroutines.launch

class ArticleViewModel(
   val article: Article,
   private val _articleRepository: IArticleRepository,
   private val _stringProvider: IStringProvider,
   private val _effectDelegate: EffectDelegate<ArticleEffect>
) : ViewModel(), IEffectSource<ArticleEffect> by _effectDelegate {

   // Der Dispatcher erzeugt Meldungs-Effects im Scope des ViewModels.
   private val _effects = EffectDispatcher<ArticleEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { ArticleEffect.ShowError(it) },
      _messageEffect = { ArticleEffect.ShowMessage(it) },
      _tag = "<-ArticleViewModel",
   )

   // Der zentrale Einstieg ordnet den Save-Intent dem lokalen
   // Schreibzugriff zu.
   fun onIntent(intent: ArticleIntent) {
      when (intent) {
         ArticleIntent.Save -> save()
      }
   }

   // Für den Visit bleibt der Artikel fest. Der Save-Intent schreibt lokal
   // und meldet das Ergebnis, während die Ansicht geöffnet bleibt.
   private fun save() {
      viewModelScope.launch {
         _articleRepository.save(article)
            .onSuccess {
               _effects.showMessage(R.string.message_article_saved)
            }
            .onFailure { throwable ->
               val fallback = _stringProvider.getString(R.string.error_article_save)
               val error = throwable.userMessageOr(fallback, _stringProvider)
               _effects.showError(error, throwable)
            }
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * ArticleKey liefert den Artikel als Parameter. Der Inhalt bleibt für diesen
 * Visit gleich. Der Save-Intent schreibt den Artikel in die lokale Sammlung.
 * Der Adapter gibt die Rückmeldung an den gemeinsamen Snackbar-Host weiter.
 *
 * Lernziele
 * - Einen fachlichen Artikel für einen Navigation-Visit bereitstellen.
 * - Den lokalen Schreibzugriff an den viewModelScope binden und sein Result
 *   als einmaligen Effect an den Adapter übergeben.
 * - Das Speichern eines Artikels und das Schließen seiner
 *    Ansicht getrennt auslösen.
 */
