package de.rogallab.mobile.ui.people

import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.sanitizeEmailInput
import de.rogallab.mobile.shared.domain.utilities.sanitizePhoneInput

// Ein leeres optionales Feld wird in der Domain zu null.
fun String.toNullableInput(): String? =
   trim().takeUnless(String::isEmpty)

// Save entfernt Leerzeichen an den Rändern von Vor- und Nachname. Während der
// Eingabe würde das Doppelnamen stören.
internal fun Person.normalized(): Person =
   copy(
      firstName = firstName.trim(),
      lastName = lastName.trim(),
      email = email?.toNullableInput()?.let(::sanitizeEmailInput)?.toNullableInput(),
      phone = phone?.toNullableInput()?.let(::sanitizePhoneInput)?.toNullableInput(),
      imagePath = imagePath?.toNullableInput()
   )

/*
 * Didaktik
 * Ein Textfeld liefert immer einen String. In der Domain bedeutet null dagegen,
 * dass ein Wert fehlt. toNullableInput übersetzt zwischen beiden.
 *
 * normalized bereitet die Person vor dem Speichern auf. Die Funktion ändert
 * nichts, sondern liefert mit copy eine neue Person. Diese Person ist ein
 * Snapshot und gehört zu genau einem Write.
 *
 * Lernziele
 * - Sie können leere Eingaben und fehlende Werte unterscheiden.
 * - Sie können mit takeUnless einen Wert bedingt durch null ersetzen.
 */
