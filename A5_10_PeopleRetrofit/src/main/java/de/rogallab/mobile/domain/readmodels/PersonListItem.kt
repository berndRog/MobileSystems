package de.rogallab.mobile.domain.readmodels

/**
 * Nach Konvention unveränderbare Anzeigeprojektion mit bereits zusammengesetztem Namen
 * Die ID verbindet Zeilenaktionen mit Domain-Operationen; dies ist kein bearbeitbares Formular.
 */
data class PersonListItem(
   val id: String,
   val fullName: String,
   val email: String?,
   val phone: String?,
   val imagePath: String?,
)