package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.domain.entities.Person
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Maintains the shared in-memory snapshot of all persons.
 *
 * Simulates the observable data source provided by Room.
 * Repository operations update the snapshot explicitly.
 * Read models observe the snapshot and derive projections.
 */
class PersonSnapshotStore {

   private val _stateFlow =
      MutableStateFlow<Result<List<Person>>>(Result.success(emptyList()))
   val stateFlow = _stateFlow.asStateFlow()

   // Replace the complete snapshot after a GET request.
   fun replace(people: List<Person>) {
      _stateFlow.value = Result.success(sortedByName(people))
   }

   // Publish a failure of the observation pipeline.
   fun fail(throwable: Throwable) {
      _stateFlow.value = Result.failure(throwable)
   }

   // Insert or replace a person after a successful request.
   fun upsert(person: Person) {
      _stateFlow.update { result ->
         result.map { people ->
            val updatedPeople =  people        // List<PersonDto>
               .filter { it.id != person.id }
               .toMutableList()                // MutableList<PersonDto>
               .apply { add(person) }          //    .add(...)
            sortedByName(updatedPeople)
         }
      }
   }

   // Remove a person after a successful DELETE request.
   fun remove(id: String) {
      _stateFlow.update { result ->
         result.map { people ->
            people.filter { it.id != id }
         }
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
 * Der PersonSnapshotStore verwaltet einen gemeinsamen
 * reaktiven Personenbestand im Arbeitsspeicher.
 *
 * Das Repository aktualisiert den Bestand nach erfolgreichen
 * HTTP-Operationen. Das ReadModel beobachtet den Bestand.
 *
 * replace() ersetzt den vollständigen Personenbestand.
 * upsert() fügt eine Person ein oder ersetzt sie.
 * remove() entfernt eine Person.
 * fail() veröffentlicht einen Fehlerzustand.
 *
 * StateFlow.update() ermöglicht atomare Zustandsänderungen.
 * Result.map() verarbeitet ausschließlich erfolgreiche Ergebnisse
 * und erhält einen vorhandenen Fehlerzustand.
 *
 * Der MutableStateFlow bleibt privat. Nach außen wird nur
 * ein lesbarer StateFlow bereitgestellt.
 *
 * Damit wird die reaktive Datenquelle von Room für eine
 * REST-basierte Persistenz im Arbeitsspeicher nachgebildet.
 *
 * Änderungen anderer REST-Clients werden nicht automatisch
 * erkannt.
 */