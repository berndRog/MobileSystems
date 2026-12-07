package de.rogallab.mobile.data.remote.dtos

import kotlinx.serialization.Serializable

@Serializable
data class NewsResponseDto(
   val status: String = "",
   val totalResults: Int = 0,
   val articles: List<ArticleRemoteDto> = emptyList(),
   //val code: String? = null,    // errorCode   -> statusCode = 401 unauthorized
   //val message: String? = null, // errorMessage
)