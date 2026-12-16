package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.data.local.IPersonDao
import de.rogallab.mobile.shared.domain.utilities.resultOf

// Der Shared-DAO liefert Unit. resultOf übersetzt Fehler in Result.failure.
class PersonRepository(
   private val _personDao: IPersonDao,
) : IPersonRepository {
   override suspend fun findById(id: String): Result<Person?> =
      resultOf(block = { _personDao.findById(id)?.toPerson() })

   override suspend fun create(person: Person): Result<Unit> =
      resultOf(block = { _personDao.insert(person.toPersonDto()) })

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(block = { _personDao.update(person.toPersonDto()) })

   override suspend fun remove(id: String): Result<Unit> =
      resultOf(block = {
         // Room löscht über den Primärschlüssel des DTO.
         val dto = _personDao.findById(id)
            ?: throw NoSuchElementException("Person $id not found")
         _personDao.delete(dto)
      })
}
