package de.rogallab.mobile.ui.people.list

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.readmodels.PersonListItem

/**
 * Hält Anzeigeprojektionen und Ladestatus für die Liste.
 * Bei einem Ladefehler bleiben die letzten Projektionen erhalten.
 * Der Adapter entscheidet über die Darstellung.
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
 * - Die Liste beobachtet Anzeigeprojektionen statt editierbarer
 *    Domain-Entitäten.
 * - isLoading und loadFailure bestimmen die Darstellung und das Retry-Angebot.
 * - Eine Löschbestätigung ist ein Effect und verändert diesen
 *    State nicht vorzeitig.
 */
