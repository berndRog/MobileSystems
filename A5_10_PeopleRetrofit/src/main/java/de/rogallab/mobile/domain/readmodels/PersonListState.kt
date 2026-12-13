package de.rogallab.mobile.domain.readmodels

/** Anzeigeprojektionen und Ladestatus können bei erhaltenen Daten neben einem Fehler bestehen. */
data class PersonListState(
   val listItems: List<PersonListItem> = emptyList(),
   val error: Throwable? = null,
   val isLoading: Boolean = false,
)
