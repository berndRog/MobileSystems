package de.rogallab.mobile.ui.people.create_detail

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.shared.domain.utilities.newUuid

@Immutable
data class PersonForm(
   val id: String = newUuid(),
   val firstName: String = "",
   val lastName: String = "",
   val email: String = "",
   val phone: String = "",
   val imagePath: String? = null,
)

/*
 * Didaktik
 * Während der Eingabe ist ein Formular oft unvollständig. Der Nachname fehlt
 * noch, oder hinter "Anna " folgt gleich ein zweiter Vorname. PersonForm darf
 * solche Werte enthalten.
 *
 * Eine Person der Domain soll dagegen gültig sein. Deshalb trennt das Projekt
 * beide Modelle. Erst Save bereitet das Formular auf, prüft es und bildet
 * daraus eine Person.
 *
 * Textfelder brauchen einen String. Deshalb sind E-Mail und Telefon hier leer
 * statt null.
 *
 * Lernziele
 * - Sie können Formularwerte von einer gültigen Person unterscheiden.
 */
