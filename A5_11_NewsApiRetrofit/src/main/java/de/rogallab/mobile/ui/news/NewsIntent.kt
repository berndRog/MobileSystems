package de.rogallab.mobile.ui.news

import de.rogallab.mobile.domain.entities.Article

sealed interface NewsIntent {
   // Tippen ändert nur den Text. Erst Search sendet einen Request.
   data class SearchTextChange(val searchText: String) : NewsIntent
   data object Search : NewsIntent
   data object RetryLoad : NewsIntent
   data class Detail(val article: Article) : NewsIntent
}
