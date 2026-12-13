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

// Top-Level-Keys dieser App (TopLevelKey ist in TopLevelKey.kt definiert).
@Serializable
data object NewsKey : TopLevelKey {
   // Getter ohne Backing Fields: UI-Daten werden nicht mit dem Key serialisiert.
   override val icon get() = Icons.Filled.Search
   override val labelRes get() = R.string.nav_news
}

@Serializable
data object ArticlesKey : TopLevelKey {
   override val icon get() = Icons.Filled.Bookmarks
   override val labelRes get() = R.string.nav_saved
}

// Diese Reihenfolge bestimmt die BottomBar; der erste Key ist die Startdestination.
// Stabil halten: Backstacks und Decorators werden anhand der Kompositionsposition wiederhergestellt.
val topLevelKeys: List<TopLevelKey> = listOf(NewsKey, ArticlesKey)

@Serializable
data class ArticleKey(
   val article: Article,
   val allowSave: Boolean,
   // Ein Besuch entspricht einem Entry, auch beim erneuten Öffnen desselben Artikels.
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey

/*
 * Didaktik und Lernziele
 *
 * Diese Datei enthält die app-spezifischen Keys. News ist die Startseite (erster Tab).
 * Die Reihenfolge muss für die positionsgebundene Wiederherstellung von Backstacks
 * und Decorators stabil bleiben.
 * Icon und Text sind Getter ohne Backing Field und werden nicht serialisiert.
 * NavigationBarItem verwendet dasselbe Icon und hebt die Auswahl über selected hervor.
 *
 * Die URL identifiziert den Artikel, entryId dagegen einen konkreten Besuch.
 * Ein erneuter Besuch desselben Artikels erhält eine neue ID.
 */
