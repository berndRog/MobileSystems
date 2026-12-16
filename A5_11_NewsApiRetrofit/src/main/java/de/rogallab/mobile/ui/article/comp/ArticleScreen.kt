package de.rogallab.mobile.ui.article.comp

import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import de.rogallab.mobile.domain.entities.Article

@Composable
fun ArticleScreen(
   article: Article,
   modifier: Modifier = Modifier,
) {
   // WebView ist eine klassische View. AndroidView bindet sie in Compose ein.
   AndroidView(
      modifier = modifier.fillMaxSize(),
      factory = { context ->
         WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
               ViewGroup.LayoutParams.MATCH_PARENT,
               ViewGroup.LayoutParams.MATCH_PARENT,
            )
            // Links öffnen sich in dieser WebView und nicht im Browser.
            webViewClient = WebViewClient()
            settings.loadWithOverviewMode = true
            // Viele Nachrichtenseiten funktionieren nur mit JavaScript.
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            // Der Artikel bleibt für den Visit gleich. Einmal laden genügt.
            loadUrl(article.url)
         }
      },
   )
}

/*
 * Didaktik
 * Compose hat keine eigene Komponente für Webseiten. AndroidView bindet deshalb
 * eine View aus dem alten Baukasten ein. factory erzeugt sie genau einmal. Bei
 * einer Recomposition bleibt sie bestehen.
 *
 * Die Seite kommt aus dem Internet. Auch ein gespeicherter Artikel braucht
 * deshalb eine Verbindung. Room enthält nur die Daten aus der Suche.
 *
 * Lernziele
 * - Sie können eine View mit AndroidView in Compose einbinden.
 */
