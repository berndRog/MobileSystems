package de.rogallab.mobile.domain.readmodels

/**
 * Enthält Anzeigewerte der Personenliste einschließlich des zusammengesetzten
 * Namens. Die ID ordnet Listenaktionen dem betreffenden Datensatz zu.
 */
data class PersonListItem(
   val id: String,
   val fullName: String,
   val email: String?,
   val phone: String?,
   val imagePath: String?,
)