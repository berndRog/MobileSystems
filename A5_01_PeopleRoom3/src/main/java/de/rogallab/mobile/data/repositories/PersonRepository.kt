package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.IPersonDao
import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.data.local.checkInserted
import de.rogallab.mobile.shared.data.local.checkUpdated
import de.rogallab.mobile.shared.data.local.checkDeleted
import de.rogallab.mobile.shared.domain.utilities.resultOf
import de.rogallab.mobile.shared.domain.utilities.Alog

/**
 * Implements the domain write port and single-person lookup using Room.
 * DTO mapping and DAO result checks stay here; image sessions belong to use cases.
 * resultOf converts exceptions to failed results and rethrows coroutine cancellation.
 */
class PersonRepository(
   private val _personDao: IPersonDao,
) : IPersonRepository {
   // Preserve a missing row as Result.success(null).
   override suspend fun findById(id: String): Result<Person?> =
      resultOf(
         block = { _personDao.findById(id)?.toPerson() }
      )

   override suspend fun create(person: Person): Result<Unit> =
      resultOf(
         block = {
            val rowId = _personDao.insert(person.toPersonDto())
            // Treat an unsuccessful insert result as an operation failure.
            checkInserted(rowId)
            Alog.d(TAG, "create: $person")
         }
      )

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(
         block = {
            val rowsAffected = _personDao.update(person.toPersonDto())
            // No affected row means the intended update was not performed.
            checkUpdated(rowsAffected)
            Alog.d(TAG, "update: $person")
         }
      )

   override suspend fun remove(person: Person): Result<Unit> =
      resultOf(
         block = {
            val rowsAffected = _personDao.delete(person.toPersonDto())
            // The use case starts image cleanup only after this check succeeds.
            checkDeleted(rowsAffected)
            Alog.d(TAG, "remove: $person")
         }
      )

   companion object { private const val TAG = "<-PersonRepository" }
}

/*
 * Didaktik und Lernziele
 *
 * Das Repository verbindet den Domain-Vertrag mit Room-DTOs und DAO-Aufrufen.
 * Result vereinheitlicht Fehlerergebnisse, während Cancellation weitergegeben wird.
 * Die Listenbeobachtung liegt im ReadModel; Bild-Commit und Dateicleanup liegen
 * in Use Cases beziehungsweise Bildsession. Dadurch bleiben die Zuständigkeiten sichtbar.
 */
