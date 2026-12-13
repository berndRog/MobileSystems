package de.rogallab.mobile.domain.readmodels

import kotlinx.coroutines.flow.Flow

/** Lesender Port für geordnete Anzeigeprojektionen und beobachtbare Ladefehler */
interface IPersonReadModel {
   // Room-Änderungen erzeugen neue Listenwerte; Konsumenten entscheiden über die Fehlerdarstellung.
   fun observeListItems(): Flow<Result<List<PersonListItem>>>
}

/*
 * Didaktik und Lernziele
 *
 * Das ReadModel liefert genau die Daten für die Personenliste.
 * Flow beschreibt mehrere Ergebnisse über die Zeit; Result beschreibt Erfolg
 * oder Fehler eines Ergebnisses. Schreiboperationen gehören zum Repository.
 */
