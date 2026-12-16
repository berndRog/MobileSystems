package de.rogallab.mobile.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Search
import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.ui.navigation.multiple.TopLevelKey
import java.util.UUID
import kotlinx.serialization.Serializable

// Getter speichern keinen Wert. Icon und Text werden deshalb nicht mit dem Key
// gesichert.
@Serializable
data object NewsKey : TopLevelKey {
   override val icon get() = Icons.Filled.Search
   override val labelRes get() = R.string.nav_news
}

@Serializable
data object ArticlesKey : TopLevelKey {
   override val icon get() = Icons.Filled.Bookmarks
   override val labelRes get() = R.string.nav_saved
}

// Die Reihenfolge gilt auch für die BottomNavigation. Der erste Key ist das
// Startziel.
val topLevelKeys: List<TopLevelKey> = listOf(NewsKey, ArticlesKey)

@Serializable
data class ArticleKey(
   val article: Article,
   // Aus der Suche lässt sich ein Artikel speichern, aus der Sammlung nicht.
   val allowSave: Boolean,
   // Jeder Visit erhält eine eigene ID, auch beim selben Artikel.
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey

/*
 * Didaktik
 * Dieses Projekt hat zwei Tabs. Jeder Tab besitzt einen eigenen Backstack. Ein
 * TopLevelKey ist das erste Ziel eines Tabs und liefert Icon und Text für die
 * BottomNavigation.
 *
 * ArticleKey enthält den ganzen Artikel. Die News API kann einen einzelnen
 * Artikel nicht noch einmal liefern. Kann eine App ihre Daten anhand einer ID
 * laden, gehört nur die ID in den Key.
 *
 * Die Keys sind Serializable. Android kann die Backstacks dadurch sichern und
 * nach dem Ende des Prozesses wiederherstellen.
 *
 * Lernziele
 * - Sie können Ziele und ihre Parameter als Keys beschreiben.
 * - Sie können TopLevelKeys von anderen Keys unterscheiden.
 * - Sie können begründen, welche Daten in einen Key gehören.
 */
