package de.rogallab.mobile.ui.people.list

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.entities.Person

@Immutable
data class PeopleUiState(
   val isLoading: Boolean = false,
   val people: List<Person> = emptyList(),
   val loadFailure: String? = null,
)

/*
 * Didaktik
 * Der UiState enthält alles, was der Screen dauerhaft zeigt. Dazu gehören
 * Liste, Ladeanzeige und Ladefehler. Nach einer Drehung des Geräts zeigt
 * Compose dieselben Werte erneut.
 *
 * Beim Löschen steht das Ergebnis nur im Log. Es gehört zu einer einzelnen
 * Aktion und nicht zum dauerhaften Zustand.
 *
 * Lernziele
 * - Sie können begründen, welche Werte in den UiState gehören.
 */
