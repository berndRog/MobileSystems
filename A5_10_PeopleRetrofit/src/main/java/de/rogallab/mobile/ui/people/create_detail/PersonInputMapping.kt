package de.rogallab.mobile.ui.people.create_detail

import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.sanitizeEmailInput
import de.rogallab.mobile.shared.domain.utilities.sanitizePhoneInput

// Optionalen Text trimmen; bei wahrem Prädikat in takeUnless null zurückgeben.
// String::isEmpty prüft den Wert; takeUnless übernimmt die nullable Umwandlung.
fun String.toNullableInput(): String? =
   trim().takeUnless(String::isEmpty) // Eine leere optionale Eingabe besitzt keinen Domain-Wert.

// Ein neues Formular zur Save-Validierung erzeugen; Eingabe-Handler rufen dies nicht auf.
// Das Kürzen äußerer Leerzeichen erhält innere Leerzeichen einschließlich Doppelnamen.
fun PersonForm.normalized(): PersonForm = copy(
      firstName = firstName.trim(),
      lastName = lastName.trim(),
      email = sanitizeEmailInput(email.trim()),
      phone = sanitizePhoneInput(phone.trim()),
   )

// Domain zu Formular: Fehlende optionale Werte als leere TextField-Strings darstellen.
fun Person.toPersonForm(): PersonForm = PersonForm(
   id = id,
   firstName = firstName,
   lastName = lastName,
   email = email.orEmpty(),
   phone = phone.orEmpty(),
   imagePath = imagePath,
)

// Formular zu Domain: Der Aufrufer muss vor dem Mapping normalisieren und validieren.
// Optionale Kontaktdaten werden null; das Mapping selbst prüft ihre Gültigkeit nicht.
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
