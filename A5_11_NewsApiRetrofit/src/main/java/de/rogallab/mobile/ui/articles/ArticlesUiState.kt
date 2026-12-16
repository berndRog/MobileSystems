package de.rogallab.mobile.ui.articles

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.entities.Article

@Immutable
data class ArticlesUiState(
   val articles: List<Article> = emptyList(),
   // Die Beobachtung beginnt mit dem ViewModel. Deshalb ist der Startwert true.
   val isLoading: Boolean = true,
   val loadFailure: String? = null,
)
