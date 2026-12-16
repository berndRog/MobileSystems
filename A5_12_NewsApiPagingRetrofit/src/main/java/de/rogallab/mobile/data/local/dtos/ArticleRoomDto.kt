package de.rogallab.mobile.data.local.dtos

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "Article")
data class ArticleRoomDto(
   // Die News API liefert keine ID. Die URL kennzeichnet einen Artikel.
   @PrimaryKey val url: String,
   val sourceName: String,
   val author: String?,
   val title: String,
   val description: String?,
   val content: String?,
   val publishedAt: String,
   val imageUrl: String?,
)

/*
 * Didaktik
 * ArticleRoomDto beschreibt eine Zeile der Tabelle Article. Das Projekt hat
 * zwei DTOs für einen Artikel. ArticleRemoteDto passt zum JSON der API, dieses
 * hier zur Tabelle. Beide können sich unabhängig voneinander ändern.
 *
 * Lernziele
 * - Sie können ein DTO für Room von einem DTO für REST unterscheiden.
 * - Sie können einen natürlichen Primary Key erkennen.
 */
