package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.peopledata.data.local.IPersonDao
import de.rogallab.mobile.peopledata.data.local.dtos.PersonDto
import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlin.coroutines.cancellation.CancellationException

class PersonRepository(
   private val _personDao: IPersonDao  // ctor injection
) : IPersonRepository {

   override fun observeAll(): Flow<Result<List<Person>>> =
      _personDao.observeAll()
         .map { dtos ->
            Result.success(dtos.map(PersonDto::toPerson))
         }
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

   override suspend fun remove(person: Person): Result<Unit> =
      resultOf(block = { _personDao.delete(person.toPersonDto()) })
}
