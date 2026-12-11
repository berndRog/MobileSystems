package de.rogallab.mobile.ui.article.comp

import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import de.rogallab.mobile.domain.entities.Article

/** Renders the article; layout chrome, navigation and save actions belong to the adapter. */
@Composable
fun ArticleScreen(
   article: Article,
   modifier: Modifier = Modifier,
) {
   AndroidView(
      modifier = modifier.fillMaxSize(),
      factory = { context ->
         WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
               ViewGroup.LayoutParams.MATCH_PARENT,
               ViewGroup.LayoutParams.MATCH_PARENT,
            )
            webViewClient = WebViewClient()
            settings.loadWithOverviewMode = true
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            loadUrl(article.url)
         }
      },
      update = { webView ->
         if (webView.url != article.url) {
            webView.loadUrl(article.url)
         }
      },
   )
}
