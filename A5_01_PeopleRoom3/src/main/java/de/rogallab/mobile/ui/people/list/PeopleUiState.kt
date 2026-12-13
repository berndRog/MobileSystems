package de.rogallab.mobile.ui.people.list

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.readmodels.PersonListItem

/**
 * Dauerhafte Listendarstellungsdaten, unabhängig von Snackbar- und Navigationsereignissen.
 * Ein Ladefehler kann neben erhaltenen Items bestehen; der Adapter stellt den Fehler dar.
 */
@Immutable
data class PeopleUiState(
   val isLoading: Boolean = false,
   val listItems: List<PersonListItem> = emptyList(),
   val loadFailure: String? = null,
)

/*
 * Didaktik und Lernziele
 *
 * - Die Liste beobachtet Anzeigeprojektionen statt editierbarer Domain-Entitäten.
 * - isLoading und loadFailure bestimmen die Darstellung und das Retry-Angebot.
 * - Eine Löschbestätigung ist ein Effect und verändert diesen State nicht vorzeitig.
 */
