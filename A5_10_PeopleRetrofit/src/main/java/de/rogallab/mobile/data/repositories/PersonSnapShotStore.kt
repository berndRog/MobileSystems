package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.domain.entities.Person
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Maintains the shared in-memory snapshot of all persons.
 *
 * Simulates the observable data source provided by Room.
 * Repository operations update the snapshot after successful requests.
 * Read models observe the snapshot and derive projections.
 *
 * Request failures do not change the snapshot.
 * Loading states and error messages are managed outside this store.
 */
class PersonSnapshotStore {

   private val _stateFlow = MutableStateFlow<List<Person>>(emptyList())
   val stateFlow = _stateFlow.asStateFlow()

   // Replace and sort the complete snapshot after a successful GET request.
   fun replace(people: List<Person>) {
      _stateFlow.value = sortedByName(people)
   }

   // Insert or replace a person by ID after a successful request.
   fun upsert(person: Person) {
      _stateFlow.update { people ->
         val updatedPeople = people        // List<Person>
            .filter { it.id != person.id } // Remove any existing entry.
            .toMutableList()               // MutableList<Person>
            .apply { add(person) }         // Add the current person.
         sortedByName(updatedPeople)
      }
   }

   // Remove a person by ID after a successful DELETE request.
   fun remove(id: String) {
      _stateFlow.update { people ->
         people.filter { it.id != id }
      }
   }

   // Sort by last name, then first name, ignoring case.
   private fun sortedByName(people: List<Person>): List<Person> =
      people.sortedWith(
         compareBy<Person> { it.lastName.lowercase() }
            .thenBy { it.firstName.lowercase() }
      )
}

/*
 * Didaktik und Lernziele
 *
 * Der PersonSnapshotStore verwaltet einen gemeinsamen,
 * reaktiven Personenbestand im Arbeitsspeicher.
 * Der Anfangszustand ist eine leere Liste.
 *
 * Das Repository aktualisiert den Bestand nach erfolgreichen
 * HTTP-Operationen. ReadModels beobachten den Bestand und
 * leiten daraus ihre jeweiligen Projektionen ab.
 *
 * replace() ersetzt und sortiert den vollständigen Bestand.
 * upsert() fügt eine Person ein oder ersetzt sie anhand ihrer ID.
 * remove() entfernt eine Person anhand ihrer ID.
 *
 * Fehlgeschlagene HTTP-Aufrufe verändern den Bestand nicht.
 * Der zuletzt bekannte Personenbestand bleibt erhalten.
 * Fehler werden über die jeweiligen Repository-Aufrufe gemeldet.
 * Ladezustand und Fehlermeldungen verwaltet das ReadModel.
 *
 * MutableStateFlow.update() ermöglicht atomare
 * Zustandsänderungen für upsert() und remove().
 * Die vorhandene Liste wird dabei nicht verändert,
 * sondern durch eine neu erzeugte Liste ersetzt.
 *
 * Der MutableStateFlow bleibt privat. Nach außen wird nur
 * ein lesbarer StateFlow bereitgestellt.
 *
 * Damit wird ein beobachtbarer lokaler Bestand ähnlich wie
 * bei Room bereitgestellt, hier jedoch nur im Arbeitsspeicher.
 * Die dauerhafte Speicherung erfolgt über die REST-API.
 *
 * Änderungen anderer REST-Clients werden erst durch erneutes
 * Laden vom Server sichtbar.
 */