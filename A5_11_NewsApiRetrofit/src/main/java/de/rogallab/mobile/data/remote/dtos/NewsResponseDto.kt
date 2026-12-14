package de.rogallab.mobile.data.remote.dtos

import kotlinx.serialization.Serializable

// Die JSON-Response enthält Metadaten und die DTOs der angeforderten Seite.
// Das ReadModel wertet status und articles aus.
@Serializable
data class NewsResponseDto(
   val status: String = "",
   val totalResults: Int = 0,
   val articles: List<ArticleRemoteDto> = emptyList(),
   //val code: String? = null,    // errorCode   -> statusCode = 401 unauthorized
   //val message: String? = null, // errorMessage
)