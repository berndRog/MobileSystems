package de.rogallab.mobile.ui.navigation

import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.domain.entities.Article
import kotlinx.serialization.Serializable
import java.util.UUID

/** Navigation-history owner; existing ArticleKey.sourceTab remains serialized for compatibility. */
@Serializable
enum class TopLevel(val index: Int) { NEWS(0), ARTICLES(1) }

@Serializable
data object NewsKey : NavKey

@Serializable
data object ArticlesKey : NavKey

@Serializable
data class ArticleKey(
   val article: Article,
   val allowSave: Boolean,
   // Older saved keys used allowSave to distinguish the two source lists.
   // New navigation calls always supply the actual source tab explicitly.
   val sourceTab: Int = if (allowSave) 0 else 1,
   // One visit is one entry, even when the same article is opened again.
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey

/*
 * Didaktik und Lernziele
 *
 * Die URL identifiziert den Artikel, entryId dagegen einen konkreten Besuch.
 * sourceTab ordnet diesen Besuch seinem Herkunfts-Backstack zu.
 * Beide Werte werden mit dem Key gespeichert und bei Wiederherstellung erhalten.
 * Wertgleiche wiederhergestellte Keys bezeichnen denselben Entry; ein neuer
 * Besuch erhält eine neue ID. Fachliche Artikel- und Room-Identität bleiben gleich.
 */
