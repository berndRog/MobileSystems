package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.data.local.IPersonDao
import de.rogallab.mobile.shared.data.local.dtos.PersonDto
import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.domain.IPersonRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlin.collections.map
import kotlin.coroutines.cancellation.CancellationException

class PersonRepository(
   private val _personDao: IPersonDao  // Constructor Injection
) : IPersonRepository {

   override fun observeAll(): Flow<Result<List<Person>>> =
      _personDao.observeAll()
         .map { dtos ->
            Result.success(dtos.map(PersonDto::toPerson))
         }
         // Flow.catch behandelt Fehler aus vorgelagerten Operationen, jedoch keine Exceptions für
         // Flow-Cancellation. Deshalb wird CancellationException normal weitergegeben.
         .catch { throwable ->
            emit(Result.failure(throwable))
         }

   override suspend fun findById(id: String): Result<Person?> =
      try {
         Result.success(_personDao.findById(id)?.toPerson())
      }
      // CancellationException nicht behandeln, sondern an den Aufrufer weitergeben.
      // viewModelScope verarbeitet den Abbruch und beendet die Coroutine.
      catch (e: CancellationException) {
         throw e
      }
      // Andere Exceptions behandeln und ein Fehler-Result zurückgeben.
      catch (e: Throwable) {
         Result.failure(e)
      }

   override suspend fun create(person: Person): Result<Unit> =
      try {
         Result.success(_personDao.insert(person.toPersonDto()))
      }
      catch (e: CancellationException) {
         throw e
      }
      catch (e: Throwable) {
         Result.failure(e)
      }

   override suspend fun update(person: Person): Result<Unit> =
      try {
         Result.success(_personDao.update(person.toPersonDto()))
      }
      catch (e: CancellationException) {
         throw e
      }
      catch (e: Throwable) {
         Result.failure(e)
      }

   override suspend fun remove(person: Person): Result<Unit> =
      try {
         Result.success(_personDao.delete(person.toPersonDto()))
      }
      catch (e: CancellationException) {
         throw e
      }
      catch (e: Throwable) {
         Result.failure(e)
      }

}