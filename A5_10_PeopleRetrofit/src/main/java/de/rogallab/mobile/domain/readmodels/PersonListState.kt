package de.rogallab.mobile.domain.readmodels

/** Display projections and load status can coexist with a retained-data error. */
data class PersonListState(
   val listItems: List<PersonListItem> = emptyList(),
   val error: Throwable? = null,
   val isLoading: Boolean = false,
)
