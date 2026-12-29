package de.rogallab.mobile.ui.people.list

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.readmodels.PersonListItem

@Immutable
data class PeopleUiState(
   val isLoading: Boolean = false,
   val listItems: List<PersonListItem> = emptyList(),
   val loadFailure: String? = null,
)

/*
 * Didaktik
 * Der UiState enthält alles, was der Screen dauerhaft zeigt. Dazu gehören
 * Liste, Ladeanzeige und Ladefehler. Nach einer Drehung des Geräts zeigt
 * Compose dieselben Werte erneut.
 *
 * Eine Rückfrage oder eine Meldung erscheint dagegen nur einmal. Im UiState
 * würde sie nach der Drehung noch einmal erscheinen. Sie ist deshalb ein
 * Effect.
 *
 * Die Liste enthält PersonListItems und keine Entities. Der Screen erhält nur
 * die Werte, die er anzeigt.
 *
 * Lernziele
 * - Sie können zwischen UiState und Effect wählen.
 */
