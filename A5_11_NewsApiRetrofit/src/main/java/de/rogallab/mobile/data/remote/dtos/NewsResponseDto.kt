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