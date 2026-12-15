package de.rogallab.mobile.domain.readmodels

import kotlinx.coroutines.flow.Flow

/** Liefert sortierte Listenprojektionen und Ladefehler über einen Flow. */
interface IPersonReadModel {
   // Room liefert neue Listenwerte. Der Aufrufer entscheidet
   // über die Fehlerdarstellung.
   fun observeListItems(): Flow<Result<List<PersonListItem>>>
}

/*
 * Didaktik und Lernziele
 *
 * Das ReadModel liefert genau die Daten für die Personenliste.
 * Flow beschreibt mehrere Ergebnisse über die Zeit; Result beschreibt Erfolg
 * oder Fehler eines Ergebnisses. Schreiboperationen gehören zum Repository.
 */
