package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.Person

/**
 * Domain-Port zum Laden einer Person und zum Schreiben validierter Datenstände.
 * Ein erfolgreiches null aus findById bedeutet Abwesenheit; andere Fehler verwenden Result.
 * Implementierungen geben Cancellation weiter. Reaktive Listenabfragen verwenden IPersonReadModel.
 * remove löscht den Serverdatensatz; der Use Case koordiniert die lokale Dateibereinigung.
 */
interface IPersonRepository {
   suspend fun findById(id: String): Result<Person?>

   suspend fun create(person: Person): Result<Unit>
   suspend fun update(person: Person): Result<Unit>
   suspend fun remove(person: Person): Result<Unit>
}