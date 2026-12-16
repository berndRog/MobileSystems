package de.rogallab.mobile.data.remote.dtos

import kotlinx.serialization.Serializable

// Die Antwort enthält den Status, die Trefferzahl und eine Seite mit Artikeln.
@Serializable
data class NewsResponseDto(
   val status: String = "",
   val totalResults: Int = 0,
   val articles: List<ArticleRemoteDto> = emptyList(),
)
