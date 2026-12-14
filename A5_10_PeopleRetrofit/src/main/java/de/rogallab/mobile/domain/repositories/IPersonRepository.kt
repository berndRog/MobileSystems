package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.Person

/**
 * Definiert das Laden einer Person und fachliche Schreiboperationen.
 * Result.success(null) aus findById bedeutet, dass es zur ID keinen Datensatz
 * gibt. Fehler werden als Result gemeldet. Cancellation wird weitergegeben.
 * IPersonReadModel führt Listenabrufe aus. remove löscht die Person auf dem
 * Server. Der Use Case koordiniert eine mögliche lokale Bildbereinigung.
 */
interface IPersonRepository {
   suspend fun findById(id: String): Result<Person?>

   suspend fun create(person: Person): Result<Unit>
   suspend fun update(person: Person): Result<Unit>
   suspend fun remove(person: Person): Result<Unit>
}