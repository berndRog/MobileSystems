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

// resultOf liefert Fehler als Result.failure und wirft Cancellation weiter.
// Die check-Funktionen erkennen einen Write ohne Wirkung.
class PersonRepository(
   private val _personDao: IPersonDao,
) : IPersonRepository {
   override suspend fun findById(id: String): Result<Person?> =
      resultOf(block = { _personDao.findById(id)?.toPerson() })

   override suspend fun create(person: Person): Result<Unit> =
      resultOf(
         block = {
            checkInserted(_personDao.insert(person.toPersonDto()))
         },
      )

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(
         block = {
            checkUpdated(_personDao.update(person.toPersonDto()))
         },
      )

   override suspend fun remove(id: String): Result<Unit> =
      resultOf(
         block = {
            checkDeleted(_personDao.deleteById(id))
         },
      )
}

/*
 * Didaktik
 * Das Repository ist die Grenze zwischen Domain und Room. Nach außen arbeitet
 * es mit Person, nach innen mit PersonDto. ViewModels kennen dadurch weder
 * SQL noch Tabellen.
 *
 * An dieser Grenze wird aus einer Exception ein Result. resultOf übernimmt
 * die Umwandlung. Der Vertrag steht im Interface. Deshalb brauchen die
 * ViewModels kein try und kein catch.
 *
 * Room meldet auch dann keinen Fehler, wenn ein Update keine Zeile trifft.
 * Die check-Funktionen prüfen deshalb die Zahl der Zeilen. Ohne sie würde die
 * App einen Erfolg melden, obwohl nichts gespeichert ist.
 *
 * Ein lokaler Write braucht nur einen Aufruf des DAO. Das ViewModel verwendet
 * das Repository deshalb ohne Use Case. Ein Use Case lohnt sich erst, wenn
 * mehrere Schritte zusammengehören.
 *
 * Lernziele
 * - Sie können Fehler an der Grenze zu Room in ein Result umwandeln.
 * - Sie können die Aufgabe eines Repository beschreiben.
 * - Sie können begründen, wann ein Use Case entfallen darf.
 */
