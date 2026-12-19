package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.peopledata.data.local.IPersonDao
import de.rogallab.mobile.shared.domain.utilities.resultOf

// resultOf liefert Fehler als Result.failure und wirft Cancellation weiter.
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
         // Das DAO aus PeopleData löscht nur ein ganzes DTO. Daher liest das
         // Repository die Zeile zuerst.
         val dto = _personDao.findById(id)
            ?: throw NoSuchElementException("Person $id not found")
         _personDao.delete(dto)
      })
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
 * Das DAO kommt aus PeopleData. Seine Writes liefern keine Zahl der
 * betroffenen Zeilen. Ein Update ohne Treffer fällt hier deshalb nicht auf.
 *
 * Anlegen, Ändern und Löschen sind hier einfache Aufgaben. Das ViewModel
 * verwendet das Repository deshalb ohne Use Case. Ein Use Case lohnt sich
 * erst, wenn mehrere fachliche Schritte zusammengehören.
 *
 * Lernziele
 * - Sie können Fehler an der Grenze zu Room in ein Result umwandeln.
 * - Sie können die Aufgabe eines Repository beschreiben.
 * - Sie können begründen, wann ein Use Case entfallen darf.
 */
