package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.Person

/**
 * Domain port for loading one person and writing validated snapshots.
 * Success with null from findById means absence; other failures use Result.
 * Implementations propagate cancellation. Reactive list reads use IPersonReadModel.
 * remove deletes the server record; the use case coordinates local file cleanup.
 */
interface IPersonRepository {
   suspend fun findById(id: String): Result<Person?>

   suspend fun create(person: Person): Result<Unit>
   suspend fun update(person: Person): Result<Unit>
   suspend fun remove(person: Person): Result<Unit>
}