package de.rogallab.mobile.ui.articles

import de.rogallab.mobile.domain.entities.Article

sealed interface ArticlesIntent {
   data object RetryLoad : ArticlesIntent
   data class Detail(val article: Article) : ArticlesIntent
   // RequestRemove fragt nur nach. Erst ConfirmRemove löscht.
   data class RequestRemove(val url: String) : ArticlesIntent
   data class ConfirmRemove(val url: String) : ArticlesIntent
}
