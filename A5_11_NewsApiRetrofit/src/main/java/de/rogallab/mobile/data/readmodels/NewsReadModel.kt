package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.mapping.toArticleOrNull
import de.rogallab.mobile.data.remote.INewsWebservice
import de.rogallab.mobile.data.remote.dtos.ArticleRemoteDto
import de.rogallab.mobile.domain.INewsReadModel
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.resultOf

/** Read-only REST access; Article already supplies the fields required by the UI. */
class NewsReadModel(
   private val _newsWebservice: INewsWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : INewsReadModel {
   override suspend fun search(
      searchText: String,
      page: Int,
   ): Result<List<Article>> =
      resultOf(
         block = {
            // Keep request normalization and DTO mapping at the read boundary.
            val newsResponseDto = _newsWebservice.getEverything(  //: NewsResponseDto
               searchText = searchText.trim(),
               page = page,
               pageSize = Globals.pageSize,
            )
            // newsResponseDto.status : String
            // newsResponseDto.articles : List<ArticleRemoteDto>

            // A successful HTTP status can still contain an API error.
            // Never expose or log the remote message, which may contain request details.
            check(newsResponseDto.status != "error") { "NewsAPI returned status=error" }
            newsResponseDto.articles.mapNotNull { dto: ArticleRemoteDto ->
               dto.toArticleOrNull()    // ArticleRemoteDto -> Article
            }                           // List<Article>

         },
         mapException = _networkExceptionMapper::map,
      )
      // return Result<List<Article>>
}

/*
 * Didaktik und Lernziele
 *
 * NewsReadModel führt ausschließlich lesende REST-Zugriffe aus. Das vorhandene
 * Webservice-Interface liefert DTOs; Mapping verwirft Datensätze ohne URL und
 * stellt Article für Suche und Detailansicht bereit. Eine zusätzliche ListItem-
 * Klasse hätte hier keine eigene Verantwortung.
 *
 * Die Query-Defaults des Webservice gelten unverändert: Sprache de und
 * Sortierung publishedAt. Shared maskiert vertrauliche Header unabhängig
 * vom Logging-Level; die übertragenen Header und ConnectionPolicy bleiben gleich.
 *
 * resultOf und NetworkExceptionMapper erhalten Fehlerursache und HTTP-Status.
 * Cancellation wird unverändert weitergeworfen. Lokalisierte Meldungen gehören
 * weiterhin an die Präsentationsgrenze; Servertexte werden nicht angezeigt.
 *
 * Anders als A5_10 benötigt die REST-Suche weder Repository noch SnapshotStore.
 * Das lokale ArticleRepository bleibt für Speichern und Löschen in Room erhalten.
 * search liefert einen Result-Snapshot pro Aufruf, keinen künstlichen Flow.
 */
