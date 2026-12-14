package de.rogallab.mobile.ui.people.create_detail

import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.sanitizeEmailInput
import de.rogallab.mobile.shared.domain.utilities.sanitizePhoneInput

// Entfernt Leerzeichen an den Rändern optionaler Texte.
// takeUnless liefert null, wenn der bereinigte String leer ist.
fun String.toNullableInput(): String? =
   // So bleibt eine fehlende optionale Angabe in der Domain nullable.
   trim().takeUnless(String::isEmpty)

// Erzeugt für Save eine normalisierte Kopie des Formulars.
// Leerzeichen innerhalb eines Namens bleiben erhalten.
fun PersonForm.normalized(): PersonForm = copy(
      firstName = firstName.trim(),
      lastName = lastName.trim(),
      email = sanitizeEmailInput(email.trim()),
      phone = sanitizePhoneInput(phone.trim()),
   )

// Fehlende optionale Domain-Werte erscheinen im Textfeld als leerer String.
fun Person.toPersonForm(): PersonForm = PersonForm(
   id = id,
   firstName = firstName,
   lastName = lastName,
   email = email.orEmpty(),
   phone = phone.orEmpty(),
   imagePath = imagePath,
)

// Der Aufrufer normalisiert und validiert das Formular vor diesem Mapping.
// Optionale Kontaktwerte werden zu null, wenn die Eingabe leer bleibt.
fun PersonForm.toPerson(): Person = Person(
   id = id,
   firstName = firstName,
   lastName = lastName,
   email = email.toNullableInput(),
   phone = phone.toNullableInput(),
   imagePath = imagePath,
)

/*
 * Didaktik und Lernziele
 *
 * Die Mapper verbinden Formular und Domain, ohne Persistenz auszuführen.
 * normalized() erzeugt den normalisierten Wert für den UiState und die Prüfung.
 * Erst nach erfolgreicher Validierung entsteht der Domain-Snapshot für Save.
 * takeUnless zeigt die Trennung zwischen einem Boolean-Prädikat und dem
 * nullable Ergebnis einer Kotlin-Standardfunktion.
 */
