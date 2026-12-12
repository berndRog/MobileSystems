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

/*
 * Didaktik und Lernziele
 *
 * Der Response bildet den NewsAPI-Vertrag einschließlich status, code und message ab.
 * Diese Metadaten bleiben auch bei HTTP 200 für API-Vertragsprüfungen verfügbar.
 * Unbekannte JSON-Felder werden durch die gemeinsame Json-Konfiguration ignoriert.
 */
