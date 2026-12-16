package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.IPersonDao
import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.data.local.checkDeleted
import de.rogallab.mobile.shared.data.local.checkInserted
import de.rogallab.mobile.shared.data.local.checkUpdated
import de.rogallab.mobile.shared.domain.utilities.resultOf

class PersonRepository(
   private val _personDao: IPersonDao,
) : IPersonRepository {
   override suspend fun findById(id: String): Result<Person?> =
      resultOf(block = { _personDao.findById(id)?.toPerson() })

   override suspend fun create(person: Person): Result<Unit> =
      resultOf(block = {
         checkInserted(_personDao.insert(person.toPersonDto()))
      })

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(block = {
         checkUpdated(_personDao.update(person.toPersonDto()))
      })

   override suspend fun remove(id: String): Result<Unit> =
      resultOf(block = {
         checkDeleted(_personDao.deleteById(id))
      })
}

/*
 * Didaktik
 * Room speichert nur den Pfad. Die Datei bleibt im privaten Verzeichnis.
 *
 * Lernziele
 * - Sie können Einzelzugriffe von einer reaktiven Listenabfrage trennen.
 */
