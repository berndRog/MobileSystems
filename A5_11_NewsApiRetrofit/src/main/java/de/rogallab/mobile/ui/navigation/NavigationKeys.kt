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

// Top-Level-Keys der Anwendung. Shared definiert die Schnittstelle
// in TopLevelKey.kt.
@Serializable
data object NewsKey : TopLevelKey {
   // Icons und Labels werden über Getter bereitgestellt
   // und nicht mit den Keys serialisiert.
   override val icon get() = Icons.Filled.Search
   override val labelRes get() = R.string.nav_news
}

@Serializable
data object ArticlesKey : TopLevelKey {
   override val icon get() = Icons.Filled.Bookmarks
   override val labelRes get() = R.string.nav_saved
}

// Die Reihenfolge bestimmt die BottomNavigation. Der erste Key
// ist die Startdestination.
// Die Konfiguration bleibt für die Zuordnung der gespeicherten Backstacks
// und Decorators stabil.
val topLevelKeys: List<TopLevelKey> = listOf(NewsKey, ArticlesKey)

@Serializable
data class ArticleKey(
   val article: Article,
   // Das aufrufende Ziel bestimmt, ob dieser Visit den Save-FAB anbietet.
   val allowSave: Boolean,
   // entryId unterscheidet Visits desselben Artikels und bleibt
   // bei State Restoration erhalten.
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey

/*
 * Didaktik und Lernziele
 *
 * Diese Datei enthält die app-spezifischen Keys. News ist die Startseite
 * (erster Tab). Die Reihenfolge muss für die positionsgebundene
 * Wiederherstellung von Backstacks und Decorators stabil bleiben.
 * Icon und Text sind Getter ohne Backing Field und werden nicht serialisiert.
 * NavigationBarItem verwendet dasselbe Icon und hebt die Auswahl
 * über selected hervor.
 *
 * Die URL identifiziert den Artikel. entryId unterscheidet konkrete Visits,
 * auch wenn sie denselben Artikel zeigen. Ein neuer Key erzeugt eine neue ID.
 * State Restoration kann Modell, Save-Option und gespeicherte
 * ID rekonstruieren. Die Tab-Auswahl und Historien verwaltet
 * der Navigationszustand in Shared.
 */
