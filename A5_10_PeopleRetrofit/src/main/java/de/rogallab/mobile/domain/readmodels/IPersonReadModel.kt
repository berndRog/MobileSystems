package de.rogallab.mobile.domain.readmodels

interface IPersonReadModel {
   // Jeder Aufruf fragt den Server genau einmal.
   suspend fun selectListItems(): Result<List<PersonListItem>>
}

/*
 * Didaktik
 * Das Interface gehört zur Domain, die Implementierung zu Retrofit. Das
 * PeopleViewModel kennt nur das Interface. Im Test ersetzt ein Fake den Server.
 *
 * Der Rückgabetyp zeigt den Unterschied zu A5_01. Dort liefert ein Flow immer
 * neue Listen. Hier liefert eine suspend-Funktion genau ein Ergebnis.
 *
 * Lernziele
 * - Sie können die Aufgaben von ReadModel und Repository trennen.
 * - Sie können Flow und suspend-Funktion nach der Datenquelle auswählen.
 */
