package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.Person

// Fehler liegen im Result. Cancellation wird als Exception weitergeworfen.
interface IPersonRepository {
   // Ein erfolgreicher Abruf mit null bedeutet, dass die Person fehlt.
   suspend fun findById(id: String): Result<Person?>
   suspend fun create(person: Person): Result<Unit>
   suspend fun update(person: Person): Result<Unit>
   suspend fun remove(id: String): Result<Unit>
}
