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

// Top-level keys of this app (TopLevelKey is defined in TopLevelKey.kt).
@Serializable
data object NewsKey : TopLevelKey {
   // Getters without backing fields: UI data is not serialized with the key.
   override val icon get() = Icons.Filled.Search
   override val labelRes get() = R.string.nav_news
}

@Serializable
data object ArticlesKey : TopLevelKey {
   override val icon get() = Icons.Filled.Bookmarks
   override val labelRes get() = R.string.nav_saved
}

// This order defines the bottom bar; the first key is the start destination.
// Keep it stable: back stacks and decorators are restored by composition position.
val topLevelKeys: List<TopLevelKey> = listOf(NewsKey, ArticlesKey)

@Serializable
data class ArticleKey(
   val article: Article,
   val allowSave: Boolean,
   // One visit is one entry, even when the same article is opened again.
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
