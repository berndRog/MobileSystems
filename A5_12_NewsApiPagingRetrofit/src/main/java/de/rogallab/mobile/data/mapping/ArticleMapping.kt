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
   // Ohne URL lässt sich ein Artikel weder öffnen noch speichern. Er entfällt.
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
 * Didaktik
 * Jede Schicht verwendet ihr eigenes Modell. ArticleRemoteDto passt zum JSON,
 * ArticleRoomDto zur Tabelle und Article zur Domain. Das Mapping verbindet die
 * drei Modelle.
 *
 * Daten aus einer fremden API sind oft lückenhaft. Jedes Feld kann fehlen. Das
 * Mapping räumt deshalb an dieser Grenze auf. Es entfernt Leerzeichen am Rand,
 * macht aus leeren Texten null und verwirft Artikel ohne URL. Danach braucht
 * die App diese Fälle nicht mehr zu prüfen.
 *
 * Das Mapping aus der Tabelle kopiert nur Werte. Diese Daten sind schon
 * geprüft.
 *
 * Lernziele
 * - Sie können Daten zwischen den Schichten mit Extension Functions abbilden.
 * - Sie können Daten einer fremden API an einer Stelle bereinigen.
 */
