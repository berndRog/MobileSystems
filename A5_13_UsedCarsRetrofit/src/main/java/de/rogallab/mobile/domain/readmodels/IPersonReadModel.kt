package de.rogallab.mobile.domain.readmodels

interface IPersonReadModel {
   // Jeder Aufruf fragt den Server genau einmal.
   suspend fun selectListItems(): Result<List<PersonListItem>>

   // Personen für die Auswahl von Verkäufer und Fahrer
   suspend fun selectSelectItems(): Result<List<PersonSelectItem>>
}

/*
 * Didaktik
 * Das Interface gehört zur Domain, die Implementierung zu Retrofit. Die
 * ViewModels kennen nur das Interface. Im Test ersetzt ein Fake den Server.
 *
 * In A5_02 liefern die ReadModels einen Flow. Room meldet damit jede
 * Änderung. Hier liefert eine suspend-Funktion genau ein Ergebnis. Wann neu
 * geladen wird, entscheidet das ViewModel.
 *
 * Lernziele
 * - Sie können die Aufgaben von ReadModel und Repository trennen.
 * - Sie können Flow und suspend-Funktion nach der Datenquelle auswählen.
 */
