package de.rogallab.mobile.data.local.dtos

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "Article")
data class ArticleRoomDto(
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
 * Didaktik und Lernziele
 *
 * - ArticleRoomDto beschreibt die Zeilen der lokalen Room-Tabelle.
 *   Die URL dient als natürlicher Primärschlüssel und verhindert doppelte
 *   gespeicherte Artikel.
 *
 * Lernziele:
 *
 * - Ein lokales Persistenzmodell unabhängig vom Domain-Modell definieren.
 * - Einen fachlich geeigneten Primärschlüssel auswählen.
 */
