package de.rogallab.mobile.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Search
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Article
import kotlinx.serialization.Serializable
import java.util.UUID

/** A top-level destination: root of its own back stack and one item in the bottom bar. */
sealed interface TopLevelKey : NavKey {
   val selectedIcon: ImageVector
   val unselectedIcon: ImageVector
   @get:StringRes val labelRes: Int
}

@Serializable
data object NewsKey : TopLevelKey {
   // Getters without backing fields: UI data is not serialized with the key.
   override val selectedIcon get() = Icons.Filled.Search
   override val unselectedIcon get() = Icons.Outlined.Search
   override val labelRes get() = R.string.nav_news
}

@Serializable
data object ArticlesKey : TopLevelKey {
   override val selectedIcon get() = Icons.Filled.Bookmarks
   override val unselectedIcon get() = Icons.Outlined.Bookmarks
   override val labelRes get() = R.string.nav_saved
}

/** Order of the tabs in the bottom bar; the first one is the start tab. */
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
 * Top-Level-Ziele sind eigene NavKeys (TopLevelKey). Sie sind Wurzel ihres Backstacks
 * und beschreiben zugleich ihren Eintrag in der BottomNavigation (Icons, Text).
 * Ein neuer Tab erfordert nur einen neuen Key und einen Eintrag in topLevelKeys.
 * Icons und Texte sind Getter ohne Backing Field und werden nicht serialisiert.
 *
 * Die URL identifiziert den Artikel, entryId dagegen einen konkreten Besuch.
 * Ein erneuter Besuch desselben Artikels erhält eine neue ID.
 */
