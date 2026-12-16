package de.rogallab.mobile.data.remote.dtos

import kotlinx.serialization.Serializable

// Jedes Feld kann im JSON fehlen oder null sein. Das Mapping prüft die Werte.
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
