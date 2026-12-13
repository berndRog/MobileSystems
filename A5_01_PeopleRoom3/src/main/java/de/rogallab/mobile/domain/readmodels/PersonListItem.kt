package de.rogallab.mobile.domain.readmodels

/**
 * Immutable-by-convention display projection, including the already assembled name.
 * The id connects row actions to domain operations; this is not an editable form.
 */
data class PersonListItem(
   val id: String,
   val fullName: String,
   val email: String?,
   val phone: String?,
   val imagePath: String?,
)