package de.rogallab.mobile.domain.entities

import kotlinx.serialization.Serializable

// Die Navigation speichert den Artikel als Teil des ArticleKey.
@Serializable
data class Article(
   val url: String,
   val sourceName: String = "",
   val author: String? = null,
   val title: String = "",
   val description: String? = null,
   val content: String? = null,
   val publishedAt: String = "",
   val imageUrl: String? = null,
)

/*
 * Didaktik
 * Article ist das fachliche Modell der App. Es kennt weder Room noch Retrofit.
 * Suche, Sammlung und Ansicht verwenden dasselbe Modell. Die Listen zeigen fast
 * alle Felder. Ein eigenes Modell für die Liste lohnt sich deshalb nicht.
 *
 * Nur die URL ist Pflicht. Für andere Felder gibt es Standardwerte, denn die
 * News API liefert sie nicht immer.
 *
 * Lernziele
 * - Sie können eine Entity von DTOs unterscheiden.
 * - Sie können entscheiden, ob eine Liste ein eigenes Modell braucht.
 */
