package de.rogallab.mobile.data.readmodels

import androidx.paging.PagingSource
import androidx.paging.PagingState
import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.mapping.toArticleOrNull
import de.rogallab.mobile.data.remote.INewsWebservice
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import kotlinx.coroutines.CancellationException

/** Eine Instanz gehört zu einer abgeschickten Suche und einer Paging-Generation. */
class NewsPagingSource(
   private val webservice: INewsWebservice,
   private val searchText: String,
   private val exceptionMapper: NetworkExceptionMapper,
) : PagingSource<Int, Article>() {

   override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Article> {
      val page = params.key ?: 1  // Refresh: key == null → page 1
      return try {
         // Seitennummern erfordern eine feste HTTP-Seitengröße, auch bei Refresh-Ladevorgängen.
         val response = webservice.getEverything(
            searchText = searchText.trim(),
            page = page,
            pageSize = Globals.pageSize,
         )
         check(response.status != "error") { "NewsAPI returned status=error" }

         val rawCount = response.articles.size
         // Developer-Plan: NewsAPI liefert höchstens 100 Ergebnisse je Suche
         val available = minOf(response.totalResults, Globals.maxResults)
         val endReached = rawCount == 0 ||
            page * Globals.pageSize >= available

         LoadResult.Page(
            data = response.articles.mapNotNull { it.toArticleOrNull() },
            prevKey = if (page == 1) null else page - 1,
            nextKey = if (endReached) null else page + 1,
         )
      }
      catch (exception: CancellationException) { throw exception }
      catch (exception: Exception) {
         LoadResult.Error(exceptionMapper.map(exception))
      }
   }

   override fun getRefreshKey(state: PagingState<Int, Article>): Int? {
      val anchor = state.anchorPosition ?: return null
      val page = state.closestPageToPosition(anchor) ?: return null
      return page.prevKey?.plus(1) ?: page.nextKey?.minus(1)
   }
}

/*
 * Didaktik und Lernziele
 *
 * PagingSource übersetzt Seitenanforderungen in denselben Retrofit-Endpunkt
 * wie A5_11. Die Seitengröße bleibt konstant; totalResults und die ungefilterte
 * Antwort bestimmen das Ende. Mapping darf die Seitenzählung nicht verkürzen.
 * LoadResult.Error erhält die klassifizierte Ursache, Cancellation bleibt
 * Kontrollfluss. Lokalisierte Texte werden erst in Shared/UI aufgelöst.
 * Initial Load, Append, Refresh und Retry nutzen denselben Webservice-Vertrag:
 * language = "de" und sortBy = "publishedAt" bleiben für jeden Aufruf erhalten.
 */
