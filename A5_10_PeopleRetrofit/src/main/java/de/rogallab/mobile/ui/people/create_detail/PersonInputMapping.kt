package de.rogallab.mobile.ui.people.create_detail

import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.sanitizeEmailInput
import de.rogallab.mobile.shared.domain.utilities.sanitizePhoneInput

// Trim optional text and return null when takeUnless receives a true predicate.
// String::isEmpty tests the value; takeUnless performs the nullable conversion.
fun String.toNullableInput(): String? =
   trim().takeUnless(String::isEmpty) // Blank optional input has no domain value.

// Produce a new form for Save validation; input handlers do not call this function.
// Name trimming preserves inner spaces, including double names.
fun PersonForm.normalized(): PersonForm = copy(
      firstName = firstName.trim(),
      lastName = lastName.trim(),
      email = sanitizeEmailInput(email.trim()),
      phone = sanitizePhoneInput(phone.trim()),
   )

// Domain to form: represent absent optional values as empty TextField strings.
fun Person.toPersonForm(): PersonForm = PersonForm(
   id = id,
   firstName = firstName,
   lastName = lastName,
   email = email.orEmpty(),
   phone = phone.orEmpty(),
   imagePath = imagePath,
)

// Form to domain: the caller must normalize and validate before invoking this mapper.
// Optional contact values become null; mapping itself does not establish validity.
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
