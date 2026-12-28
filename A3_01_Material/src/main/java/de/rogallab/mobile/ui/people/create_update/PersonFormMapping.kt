package de.rogallab.mobile.ui.people.create_update

import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.sanitizeEmailInput
import de.rogallab.mobile.shared.domain.utilities.sanitizePhoneInput

// Ein leeres optionales Feld wird in der Domain zu null.
fun String.toNullableInput(): String? =
   trim().takeUnless(String::isEmpty)

// Erst Save entfernt Leerzeichen an den Rändern.
// Während der Eingabe würde das bei Doppelnamen stören.
fun PersonForm.normalized(): PersonForm = copy(
      firstName = firstName.trim(),
      lastName = lastName.trim(),
      email = sanitizeEmailInput(email.trim()),
      phone = sanitizePhoneInput(phone.trim()),
   )

// Ein Textfeld braucht einen String. Aus null wird deshalb ein leerer Text.
fun Person.toPersonForm(): PersonForm = PersonForm(
   id = id,
   firstName = firstName,
   lastName = lastName,
   email = email.orEmpty(),
   phone = phone.orEmpty(),
   imagePath = imagePath,
)

// Save ruft dieses Mapping erst nach der Validierung auf.
fun PersonForm.toPerson(): Person = Person(
   id = id,
   firstName = firstName,
   lastName = lastName,
   email = email.toNullableInput(),
   phone = phone.toNullableInput(),
   imagePath = imagePath,
)

/*
 * Didaktik
 * Diese Funktionen verbinden Formular und Domain. Beim Laden wird aus einer
 * Person ein Formular. Beim Speichern entsteht aus dem geprüften Formular
 * wieder eine Person.
 *
 * Diese neue Person ist ein Snapshot. Sie ist unveränderlich und gehört zu
 * genau einem Write. Spätere Änderungen am Formular betreffen sie nicht.
 *
 * Das Mapping speichert nichts und prüft nichts. Deshalb lässt es sich mit
 * einfachen Unit-Tests prüfen.
 *
 * Lernziele
 * - Sie können den Weg vom Formular zum Snapshot beschreiben.
 * - Sie können mit takeUnless einen Wert bedingt durch null ersetzen.
 */
