package de.rogallab.mobile.ui.news

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.entities.Article

/**
 * Momentaufnahme für die Darstellung der Suche. Der Suchtext kann sich ändern,
 * während die Treffer noch zu einem früheren Request gehören.
 */
@Immutable
data class NewsUiState(
   val searchText: String = "",
   val articles: List<Article> = emptyList(),
   val isLoading: Boolean = false,
   val loadFailure: String? = null,
   val hasSearched: Boolean = false,
)
