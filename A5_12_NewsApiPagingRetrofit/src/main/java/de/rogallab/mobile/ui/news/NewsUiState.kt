package de.rogallab.mobile.ui.news

import androidx.compose.runtime.Immutable

@Immutable
data class NewsUiState(
   val searchText: String = "",
   val hasSearched: Boolean = false,
   val isSubmitting: Boolean = false,
)
