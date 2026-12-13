package de.rogallab.mobile.data.mapping

import de.rogallab.mobile.data.local.dtos.ArticleRoomDto
import de.rogallab.mobile.data.remote.dtos.ArticleRemoteDto
import de.rogallab.mobile.domain.entities.Article

fun ArticleRoomDto.toArticle(): Article =
   Article(
      url = url,
      sourceName = sourceName,
      author = author,
      title = title,
      description = description,
      content = content,
      publishedAt = publishedAt,
      imageUrl = imageUrl,
   )

fun Article.toArticleRoomDto(): ArticleRoomDto =
   ArticleRoomDto(
      url = url,
      sourceName = sourceName,
      author = author,
      title = title,
      description = description,
      content = content,
      publishedAt = publishedAt,
      imageUrl = imageUrl,
   )

fun ArticleRemoteDto.toArticleOrNull(): Article? {
   // Articles without a URL are discarded.
   val articleUrl = url?.trim().orEmpty()
   if (articleUrl.isBlank()) return null

   return Article(
      url = articleUrl,
      sourceName = source?.name?.trim().orEmpty(),
      author = author?.trim()?.takeUnless(String::isBlank),
      title = title?.trim().orEmpty(),
      description = description?.trim()?.takeUnless(String::isBlank),
      content = content?.trim()?.takeUnless(String::isBlank),
      publishedAt = publishedAt?.trim().orEmpty(),
      imageUrl = urlToImage?.trim()?.takeUnless(String::isBlank),
   )
}

/*
 * Didaktik und Lernziele
 *
 * - Die Mapping-Funktionen halten Remote-DTO, Room-DTO und Domain-Entität
 *   voneinander getrennt. Jede Schicht kann ihr eigenes Modell entwickeln.
 *
 * - Daten der externen API werden an der Systemgrenze normalisiert. Optionale
 *   leere Strings werden zu null; Datensätze ohne identifizierende URL entfallen.
 *
 * Lernziele:
 *
 * - Modelle unterschiedlicher Schichten explizit ineinander überführen.
 * - Unzuverlässige externe Daten vor Eintritt in die Domain bereinigen.
 */
