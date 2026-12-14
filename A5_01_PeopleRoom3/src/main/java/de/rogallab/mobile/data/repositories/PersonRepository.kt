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
 * Lädt einzelne Personen und führt Schreiboperationen mit Room aus.
 * Das Repository konvertiert DTOs und prüft das Schreibergebnis.
 * Use Cases koordinieren die Bildbearbeitung. resultOf meldet Fehler als Result
 * und gibt Coroutine-Abbrüche weiter.
 */
class PersonRepository(
   private val _personDao: IPersonDao,
) : IPersonRepository {
   // Fehlt die Zeile, bleibt das Ergebnis erfolgreich und enthält null.
   override suspend fun findById(id: String): Result<Person?> =
      resultOf(
         block = { _personDao.findById(id)?.toPerson() }
      )

   override suspend fun create(person: Person): Result<Unit> =
      resultOf(
         block = {
            val rowId = _personDao.insert(person.toPersonDto())
            // Der Rückgabewert des DAO zeigt, ob eine Zeile eingefügt wurde.
            checkInserted(rowId)
            Alog.d(TAG, "create: $person")
         }
      )

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(
         block = {
            val rowsAffected = _personDao.update(person.toPersonDto())
            // Die Prüfung meldet eine fehlende Aktualisierung als Fehler.
            checkUpdated(rowsAffected)
            Alog.d(TAG, "update: $person")
         }
      )

   override suspend fun remove(person: Person): Result<Unit> =
      resultOf(
         block = {
            val rowsAffected = _personDao.delete(person.toPersonDto())
            // Der Use Case veranlasst die Bildbereinigung
            // erst nach erfolgreicher Löschung der Zeile.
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
 * Result vereinheitlicht Fehlerergebnisse, während Cancellation
 * weitergegeben wird. Die Listenbeobachtung liegt im ReadModel;
 * Bild-Commit und Dateicleanup liegen in Use Cases beziehungsweise Bildsession.
 * Dadurch bleiben die Zuständigkeiten sichtbar.
 */
