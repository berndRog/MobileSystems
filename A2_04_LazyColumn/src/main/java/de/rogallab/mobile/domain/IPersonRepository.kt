package de.rogallab.mobile.domain

import de.rogallab.mobile.domain.entities.Person
import kotlinx.coroutines.flow.Flow

// erwartbare Fehler als Result.failure; CancellationException weiter
interface IPersonRepository {
   // Room sendet nach jedem Write eine neue Liste.
   fun observeAll(): Flow<Result<List<Person>>>
   // Success mit null bedeutet: Room kennt diese ID nicht.
   suspend fun findById(id: String): Result<Person?>

   suspend fun create(person: Person): Result<Unit>
   suspend fun update(person: Person): Result<Unit>
   suspend fun remove(id: String): Result<Unit>
}