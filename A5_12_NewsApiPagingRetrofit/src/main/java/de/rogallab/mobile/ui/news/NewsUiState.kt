package de.rogallab.mobile.ui.news

import androidx.compose.runtime.Immutable

@Immutable
data class NewsUiState(
   val searchText: String = "",
   // Damit unterscheidet der Screen „noch nicht gesucht“ von „keine Treffer“.
   val hasSearched: Boolean = false,
)

/*
 * Didaktik
 * Der UiState ist hier kleiner als in A5_11. Treffer, Ladeanzeige und Fehler
 * fehlen. Sie kommen von Paging. Ein zweites Mal im UiState wären sie doppelt
 * vorhanden und könnten voneinander abweichen.
 *
 * Übrig bleibt, was Paging nicht weiß: der Text im Suchfeld und ob schon jemand
 * gesucht hat.
 *
 * Lernziele
 * - Sie können entscheiden, welche Daten in den UiState gehören.
 */
