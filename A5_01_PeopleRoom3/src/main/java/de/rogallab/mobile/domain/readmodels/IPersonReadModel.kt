package de.rogallab.mobile.domain.readmodels

import kotlinx.coroutines.flow.Flow

/** Read-only port supplying ordered display projections and observable load failures. */
interface IPersonReadModel {
   // Room changes produce new list values; consumers decide how to render failures.
   fun observeListItems(): Flow<Result<List<PersonListItem>>>
}

/*
 * Didaktik und Lernziele
 *
 * Das ReadModel liefert genau die Daten für die Personenliste.
 * Flow beschreibt mehrere Ergebnisse über die Zeit; Result beschreibt Erfolg
 * oder Fehler eines Ergebnisses. Schreiboperationen gehören zum Repository.
 */
