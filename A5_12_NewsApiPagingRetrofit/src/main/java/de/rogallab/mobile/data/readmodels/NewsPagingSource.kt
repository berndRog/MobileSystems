package de.rogallab.mobile.data.readmodels

import androidx.paging.PagingSource
import androidx.paging.PagingState
import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.mapping.toArticleOrNull
import de.rogallab.mobile.data.remote.INewsWebservice
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import kotlinx.coroutines.CancellationException

// Jede Suche erhält eine eigene PagingSource.
class NewsPagingSource(
   private val _webservice: INewsWebservice,
   private val _searchText: String,
   private val _exceptionMapper: NetworkExceptionMapper,
) : PagingSource<Int, Article>() {

   override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Article> {
      // Die erste Seite hat noch keinen key.
      val page = params.key ?: 1
      return try {
         // Die Seitengröße bleibt immer gleich. Sonst passen die Seitennummern
         // der API nicht mehr.
         val response = _webservice.getEverything(
            searchText = _searchText.trim(),
            page = page,
            pageSize = Globals.pageSize,
         )
         // Die API kann auch mit HTTP 200 einen Fehler melden.
         check(response.status != "error") { "NewsAPI returned status=error" }

         // Das Mapping verwirft Artikel ohne URL. Für das Ende zählt deshalb
         // die Antwort vor dem Mapping.
         val rawCount = response.articles.size
         // totalResults kann größer sein als die Zahl der Treffer, die der
         // kostenlose Zugang liefert.
         val available = minOf(response.totalResults, Globals.maxResults)
         val endReached = rawCount == 0 ||
            page * Globals.pageSize >= available

         LoadResult.Page(
            data = response.articles.mapNotNull { it.toArticleOrNull() },
            prevKey = if (page == 1) null else page - 1,
            nextKey = if (endReached) null else page + 1,
         )
      }
      // Ein Abbruch ist kein Ladefehler.
      catch (exception: CancellationException) { throw exception }
      catch (exception: Exception) {
         LoadResult.Error(_exceptionMapper.map(exception))
      }
   }

   // Nach einem Refresh beginnt Paging bei der Seite, die gerade sichtbar war.
   override fun getRefreshKey(state: PagingState<Int, Article>): Int? {
      val anchor = state.anchorPosition ?: return null
      val page = state.closestPageToPosition(anchor) ?: return null
      return page.prevKey?.plus(1) ?: page.nextKey?.minus(1)
   }
}

/*
 * Didaktik
 * Eine PagingSource lädt genau eine Seite pro Aufruf. Sie nennt dazu die Nummer
 * der nächsten Seite. Wann eine Seite gebraucht wird, entscheidet Paging. Der
 * eigene Code enthält deshalb keine Schleife und keinen Zähler.
 *
 * nextKey = null bedeutet: Es gibt keine weitere Seite. Die App darf nicht
 * einfach die Artikel zählen, die sie anzeigt. Das Mapping entfernt manche
 * davon. Die Liste würde dann zu früh enden.
 *
 * load wirft bei einem Fehler keine Exception. Es liefert LoadResult.Error. Die
 * bereits geladenen Seiten bleiben dadurch erhalten. Nur Cancellation läuft
 * weiter, denn sie ist kein Fehler.
 *
 * Lernziele
 * - Sie können eine PagingSource für eine API mit Seitennummern schreiben.
 * - Sie können das Ende der Daten sicher erkennen.
 * - Sie können Fehler als LoadResult.Error zurückgeben.
 */
