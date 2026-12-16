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
   val article: Article,
   private val repository: IArticleRepository,
   strings: IStringProvider,
   effectDelegate: EffectDelegate<ArticleEffect>,
) : ViewModel(), IEffectSource<ArticleEffect> by effectDelegate {

   // Der Dispatcher erzeugt Meldungs-Effects im Scope des ViewModels.
   private val effectsOut = EffectDispatcher<ArticleEffect>(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = strings,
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
         repository.save(article)
            .onSuccess {
               effectsOut.showMessage(R.string.message_article_saved)
            }
            .onFailure { throwable ->
               effectsOut.showError(R.string.error_article_save, throwable)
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
