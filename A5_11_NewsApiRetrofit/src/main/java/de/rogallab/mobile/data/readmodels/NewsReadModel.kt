package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.data.mapping.toArticleOrNull
import de.rogallab.mobile.data.remote.INewsWebservice
import de.rogallab.mobile.data.remote.dtos.ArticleRemoteDto
import de.rogallab.mobile.domain.readmodels.INewsReadModel
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.resultOf

/**
 * Führt einen One-Shot Read für die NewsAPI-Suche aus. Ein Aufruf verarbeitet
 * die angeforderte Seite und liefert nur die auf Article abbildbaren Treffer.
 */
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
            // 1. Retrofit führt den HTTP-Request aus und liefert
            //    ein deserialisiertes DTO.
            // : NewsResponseDto
            val newsResponseDto = _newsWebservice.getEverything(
               searchText = searchText.trim(),
               page = page
            )
            // newsResponseDto.status : String
            // newsResponseDto.articles : List<ArticleRemoteDto>

            // 2. Den API-Status getrennt vom HTTP-Status prüfen. Der lokale
            //    Fehlertext übernimmt keine Details aus der Response.
            check(newsResponseDto.status != "error") { "NewsAPI returned status=error" }
            // 3. Nur DTOs mit einer nicht leeren URL übernehmen. Eine leere
            //    Trefferliste ist ein gültiges Ergebnis.
            newsResponseDto.articles
               .mapNotNull { dto: ArticleRemoteDto ->
                  dto.toArticleOrNull()    // ArticleRemoteDto -> Article
               }
               // 4. Die API kann eine URL doppelt liefern. Die LazyColumn
               //    verträgt aber keinen doppelten Key.
               .distinctBy { article -> article.url }   // List<Article>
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
 * Standardmäßig fragt der Webservice die Sprache de ab und verwendet die
 * Sortierung publishedAt. Shared maskiert vertrauliche Header unabhängig vom
 * Logging-Level; die übertragenen Header und ConnectionPolicy bleiben gleich.
 *
 * resultOf und NetworkExceptionMapper erhalten Fehlerursache und HTTP-Status.
 * Cancellation wird unverändert weitergeworfen. Lokalisierte Meldungen gehören
 * weiterhin an die Präsentationsgrenze; Servertexte werden nicht angezeigt.
 *
 * Wie das PersonReadModel in A5_10 führt die Suche einen direkten
 * Webservice-Aufruf aus. Das lokale ArticleRepository bleibt für Speichern
 * und Löschen in Room erhalten. search liefert pro Aufruf ein Result mit den
 * Artikeln der angeforderten Seite.
 */
