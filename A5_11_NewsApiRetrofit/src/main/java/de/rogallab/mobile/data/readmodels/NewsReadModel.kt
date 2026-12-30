package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.data.mapping.toArticleOrNull
import de.rogallab.mobile.data.remote.INewsWebservice
import de.rogallab.mobile.data.remote.dtos.ArticleRemoteDto
import de.rogallab.mobile.domain.readmodels.INewsReadModel
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.resultOf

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
            val newsResponseDto = _newsWebservice.getEverything(
               searchText = searchText.trim(),
               page = page,
            )

            // Die API kann auch mit HTTP 200 einen Fehler melden.
            check(newsResponseDto.status != "error") { "NewsAPI returned status=error" }
            newsResponseDto.articles
               .mapNotNull { dto: ArticleRemoteDto ->
                  dto.toArticleOrNull()
               }
               // Die API kann eine URL doppelt liefern. Eine LazyColumn
               // verträgt aber keinen doppelten Key.
               .distinctBy { article -> article.url }
         },
         mapException = _networkExceptionMapper::map,
      )
}

/*
 * Didaktik
 * Die Suche braucht kein Repository. Sie liest nur, und ein Aufruf liefert
 * genau eine Antwort. Das ReadModel ruft dafür den Webservice direkt auf. Das
 * ArticleRepository ist für die gespeicherten Artikel zuständig.
 *
 * Ein Fehler kann an drei Stellen auftreten: im Netzwerk, im HTTP-Status und im
 * Inhalt der Antwort. resultOf macht aus jeder Exception ein Result. Der
 * NetworkExceptionMapper ordnet die Netzwerkfehler ein. So kann die UI einen
 * passenden Text zeigen.
 *
 * Eine leere Trefferliste ist kein Fehler. Sie ist ein Erfolg ohne Artikel.
 *
 * Lernziele
 * - Sie können eine suspend-Funktion für einen einmaligen Abruf schreiben.
 * - Sie können einen Fehler von einem leeren Ergebnis unterscheiden.
 * - Sie können begründen, wann ein ReadModel ohne Repository genügt.
 */
