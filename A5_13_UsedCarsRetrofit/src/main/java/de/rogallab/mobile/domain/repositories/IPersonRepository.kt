package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.Person

// Erwartbare Fehler liefert das Repository als Result.failure. Eine
// CancellationException wirft es weiter.
interface IPersonRepository {
   // Success mit null bedeutet: Der Server kennt diese ID nicht (HTTP 404).
   suspend fun findById(id: String): Result<Person?>
   suspend fun create(person: Person): Result<Unit>
   suspend fun update(person: Person): Result<Unit>
   suspend fun remove(id: String): Result<Unit>
}
