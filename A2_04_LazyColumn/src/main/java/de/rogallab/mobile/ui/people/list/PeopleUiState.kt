package de.rogallab.mobile.ui.people.list

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.entities.Person

@Immutable
data class PeopleUiState(
   val people: List<Person> = emptyList(),
   // isLoading bleibt true, bis Room die erste Liste liefert.
   val isLoading: Boolean = false
)