package de.rogallab.mobile.ui.news

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.entities.Article

@Immutable
data class NewsUiState(
   val searchText: String = "",
   val articles: List<Article> = emptyList(),
   val isLoading: Boolean = false,
   val loadFailure: String? = null,
   // Damit unterscheidet der Screen „noch nicht gesucht“ von „keine Treffer“.
   val hasSearched: Boolean = false,
)

/*
 * Didaktik
 * Der UiState enthält alles, was der Screen dauerhaft zeigt. Dazu gehören
 * Suchtext, Treffer, Ladeanzeige und Ladefehler. Nach einer Drehung des Geräts
 * zeigt Compose dieselben Werte erneut.
 *
 * Eine leere Liste allein sagt zu wenig. Sie kann bedeuten, dass noch niemand
 * gesucht hat, dass es keine Treffer gibt oder dass die Suche gescheitert ist.
 * Erst hasSearched und loadFailure machen den Unterschied sichtbar.
 *
 * Lernziele
 * - Sie können die Zustände einer Suche in einem UiState abbilden.
 */
