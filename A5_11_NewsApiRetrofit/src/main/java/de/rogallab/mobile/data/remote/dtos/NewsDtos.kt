package de.rogallab.mobile.data.remote.dtos

import kotlinx.serialization.Serializable

@Serializable
data class NewsResponseDto(
   val status: String = "",
   val code: String? = null,
   val message: String? = null,
   val totalResults: Int = 0,
   val articles: List<ArticleRemoteDto> = emptyList(),
)

@Serializable
data class ArticleRemoteDto(
   val source: SourceDto? = null,
   val author: String? = null,
   val title: String? = null,
   val description: String? = null,
   val url: String? = null,
   val urlToImage: String? = null,
   val publishedAt: String? = null,
   val content: String? = null,
)

@Serializable
data class SourceDto(
   val id: String? = null,
   val name: String? = null,
)

/*
 * Didaktik und Lernziele
 *
 * - @Serializable nutzt die gemeinsame Json-Konfiguration aus Shared.
 *   Die Feldnamen entsprechen dem JSON-Vertrag, daher ist kein @SerialName nötig.
 * - Unbekannte Eigenschaften werden ignoriert; nullable Felder besitzen Defaults.
 *   publishedAt bleibt ein ISO-8601-String und wird nicht in einen anderen Typ gewandelt.
 * - status, code und message beschreiben auch API-spezifische Fehler.
 *   Sie erweitern die gemeinsame NetworkException-Hierarchie nicht.
 * - Die DTOs spiegeln den externen JSON-Vertrag der NewsAPI wider. Viele Felder
 *   sind nullable, weil externe Antworten nicht dieselben Garantien wie die
 *   anwendungsinterne Domain geben.
 *
 * Lernziele:
 *
 * - Remote-DTOs als transportorientierte Modelle erkennen.
 * - Unsichere externe Daten erst beim Mapping normalisieren und validieren.
 */
