package de.rogallab.mobile.domain.readmodels

import kotlinx.coroutines.flow.Flow

interface IPersonReadModel {
   // Ein Lesefehler kommt als Result.failure im Flow an.
   fun observeListItems(): Flow<Result<List<PersonListItem>>>

   // Personen für die Auswahl von Verkäufer und Fahrer
   fun observeSelectItems(): Flow<Result<List<PersonSelectItem>>>
}

/*
 * Didaktik
 * Das Interface gehört zur Domain, die Implementierung zu Room. Das
 * PeopleViewModel kennt nur das Interface. Im Test ersetzt ein Fake die
 * Datenbank.
 *
 * Der Rückgabetyp verbindet zwei Ideen. Der Flow beschreibt mehrere Ergebnisse
 * über die Zeit. Das Result beschreibt Erfolg oder Fehler eines einzelnen
 * Ergebnisses.
 *
 * Einzelabruf und Write gehören zum Repository.
 *
 * Lernziele
 * - Sie können die Aufgaben von ReadModel und Repository trennen.
 * - Sie können den Typ Flow<Result<List<T>>> erklären.
 */
