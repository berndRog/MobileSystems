package de.rogallab.mobile.ui.people.create_detail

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
fun PersonForm.normalized(): PersonForm = copy(
      firstName = firstName.trim(),
      lastName = lastName.trim(),
      email = sanitizeEmailInput(email.trim()),
      phone = sanitizePhoneInput(phone.trim()),
   )

// Domain → Formular: null wird zu "", damit TextFields einen String haben.
fun Person.toPersonForm(): PersonForm = PersonForm(
   id = id,
   firstName = firstName,
   lastName = lastName,
   email = email.orEmpty(),
   phone = phone.orEmpty(),
   imagePath = imagePath,
)

// Formular → Domain: erst nach erfolgreicher Validierung aufrufen.
// "" wird zu null, die Person ist danach gültig.
fun PersonForm.toPerson(): Person = Person(
   id = id,
   firstName = firstName,
   lastName = lastName,
   email = email.toNullableInput(),
   phone = phone.toNullableInput(),
   imagePath = imagePath,
)
