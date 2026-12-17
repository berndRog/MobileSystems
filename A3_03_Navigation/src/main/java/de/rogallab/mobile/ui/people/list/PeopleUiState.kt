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
 * Eine Meldung oder ein Wechsel zum Editor gilt dagegen nur einmal. Im
 * UiState würde beides nach der Drehung noch einmal ausgelöst. Darum
 * sind es Effects.
 *
 * Lernziele
 * - Sie können zwischen UiState und Effect wählen.
 */
