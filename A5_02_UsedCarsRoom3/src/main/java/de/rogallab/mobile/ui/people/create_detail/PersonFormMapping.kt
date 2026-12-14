package de.rogallab.mobile.ui.people.create_detail

import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.sanitizeEmailInput
import de.rogallab.mobile.shared.domain.utilities.sanitizePhoneInput

// Eine leere Angabe wird beim Mapping zu null.
// fun String.toNullableInput(): String? {
//    val value = trim()
//    return if (value.isEmpty()) null else value
// }
// takeUnless drückt die Umwandlung ohne eigenen if-Zweig aus.
fun String.toNullableInput(): String? =
   // takeUnless liefert null, wenn der bereinigte String leer ist.
   trim().takeUnless(String::isEmpty)

// Erzeugt für Save eine normalisierte Kopie des Formulars.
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
// Dazu werden leere optionale Kontaktwerte als null abgebildet.
fun PersonForm.toPerson(): Person = Person(
   id = id,
   firstName = firstName,
   lastName = lastName,
   email = email.toNullableInput(),
   phone = phone.toNullableInput(),
   imagePath = imagePath,
)
