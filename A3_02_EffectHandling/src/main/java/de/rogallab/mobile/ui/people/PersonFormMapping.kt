package de.rogallab.mobile.ui.people

import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.sanitizeEmailInput
import de.rogallab.mobile.shared.domain.utilities.sanitizePhoneInput

// Leeren Textfeldinhalt auf den nullable Domain-Wert abbilden.
// fun String.toNullableInput(): String? {
//    val value = trim()
//    return if (value.isEmpty()) null else value
// }
// Idiomatisches Kotlin
fun String.toNullableInput(): String? =
   trim().takeUnless(String::isEmpty) // String::isEmpty liefert null

// Alle bearbeitbaren Werte vor der abschließenden Speicherprüfung normalisieren.
internal fun Person.normalized(): Person =
   copy(
      firstName = firstName.trim(),
      lastName = lastName.trim(),
      email = email?.toNullableInput()?.let(::sanitizeEmailInput)?.toNullableInput(),
      phone = phone?.toNullableInput()?.let(::sanitizePhoneInput)?.toNullableInput(),
      imagePath = imagePath?.toNullableInput()
   )
 
