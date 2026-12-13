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
 * Implementiert den Domain-Schreibport und den Einzelabruf einer Person mit Room.
 * DTO-Mapping und DAO-Ergebnisprüfung bleiben hier; Bildsessions gehören zu den Use Cases.
 * resultOf überführt Exceptions in Fehler-Results und wirft Coroutine-Abbrüche weiter.
 */
class PersonRepository(
   private val _personDao: IPersonDao,
) : IPersonRepository {
   // Eine fehlende Zeile als Result.success(null) erhalten.
   override suspend fun findById(id: String): Result<Person?> =
      resultOf(
         block = { _personDao.findById(id)?.toPerson() }
      )

   override suspend fun create(person: Person): Result<Unit> =
      resultOf(
         block = {
            val rowId = _personDao.insert(person.toPersonDto())
            // Ein erfolgloses Insert-Ergebnis als Operationsfehler behandeln.
            checkInserted(rowId)
            Alog.d(TAG, "create: $person")
         }
      )

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(
         block = {
            val rowsAffected = _personDao.update(person.toPersonDto())
            // Keine betroffene Zeile bedeutet, dass das gewünschte Update nicht ausgeführt wurde.
            checkUpdated(rowsAffected)
            Alog.d(TAG, "update: $person")
         }
      )

   override suspend fun remove(person: Person): Result<Unit> =
      resultOf(
         block = {
            val rowsAffected = _personDao.delete(person.toPersonDto())
            // Der Use Case startet das Bild-Cleanup erst nach erfolgreicher Prüfung.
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
