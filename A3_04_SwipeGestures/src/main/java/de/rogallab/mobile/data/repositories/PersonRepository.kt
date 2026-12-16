package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.shared.data.local.IPersonDao
import de.rogallab.mobile.shared.data.local.dtos.PersonDto
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlin.coroutines.cancellation.CancellationException

// resultOf liefert Fehler als Result.failure und wirft Cancellation weiter.
class PersonRepository(
   private val _personDao: IPersonDao,
) : IPersonRepository {
   override fun observeAll(): Flow<Result<List<Person>>> =
      _personDao.observeAll()
         .map { dtos -> Result.success(dtos.map(PersonDto::toPerson)) }
         .catch { throwable ->
            if (throwable is CancellationException) throw throwable
            emit(Result.failure(throwable))
         }

   override suspend fun findById(id: String): Result<Person?> =
      resultOf(block = { _personDao.findById(id)?.toPerson() })

   override suspend fun create(person: Person): Result<Unit> =
      resultOf(block = { _personDao.insert(person.toPersonDto()) })

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(block = { _personDao.update(person.toPersonDto()) })

   override suspend fun remove(id: String): Result<Unit> =
      resultOf(block = {
         // Das DAO aus Shared löscht nur ein ganzes DTO. Deshalb liest das
         // Repository die Zeile zuerst.
         val dto = _personDao.findById(id)
            ?: throw NoSuchElementException("Person $id not found")
         _personDao.delete(dto)
      })
}

/*
 * Didaktik und Lernziele
 *
 * - Die Repository-Schnittstelle liefert dieselben Result-Werte wie in A3_03.
 * - CancellationException beendet Coroutines und wird nicht zum Ladefehler.
 */
