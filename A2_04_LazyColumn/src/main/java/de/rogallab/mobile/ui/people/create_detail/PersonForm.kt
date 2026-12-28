package de.rogallab.mobile.ui.people.create_detail

import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.newUuid

// PersonForm hält die Eingaben genau so, wie sie getippt wurden.
data class PersonForm(
   val firstName: String = "",
   val lastName: String = "",
   val id: String = newUuid(),
)

/*
 * Didaktik
 * Während des Tippens sind Leerzeichen am Rand normal. Für „Anna Lena“ steht
 * zwischendurch „Anna “ im Feld. Das Formular nimmt solche Zwischenstände
 * deshalb unverändert auf.
 *
 * Erst toPerson macht aus den Eingaben eine Person. Dabei fallen die
 * Leerzeichen am Rand weg. Leerzeichen innerhalb des Namens bleiben.
 *
 * Lernziele
 * - Sie können Eingabewerte und fertige Daten in zwei Modellen trennen.
 */
