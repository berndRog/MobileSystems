package de.rogallab.mobile.domain.readmodels

/**
 * Hält Listenprojektionen, Ladestatus und einen möglichen Ladefehler.
 * Bereits geladene Daten können bei einem Fehler erhalten bleiben.
 */
data class PersonListState(
   val listItems: List<PersonListItem> = emptyList(),
   val error: Throwable? = null,
   val isLoading: Boolean = false,
)
