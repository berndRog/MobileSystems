package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.peopledata.data.local.IPersonDao
import de.rogallab.mobile.peopledata.data.local.dtos.PersonDto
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
         // Ein Fehler beendet den Flow. Retry startet eine neue Beobachtung.
         .catch { throwable ->
            // Ein Abbruch der Coroutine ist kein Lesefehler.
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
 * es mit Person, nach innen mit PersonDto. ViewModels kennen dadurch weder SQL
 * noch Tabellen.
 *
 * An dieser Grenze wird aus einer Exception ein Result. Bei einzelnen Zugriffen
 * übernimmt das resultOf, beim Flow der Operator catch. Der Vertrag steht im
 * Interface. Deshalb brauchen die ViewModels kein try und kein catch.
 *
 * observeAll liefert einen Flow. Room sendet nach jedem Write eine neue Liste.
 * Die anderen Funktionen laufen einmal und liefern ein einzelnes Ergebnis.
 *
 * Das DAO kommt aus PeopleData. Seine Writes liefern keine Zahl der
 * betroffenen Zeilen. Ein Update ohne Treffer fällt hier deshalb nicht auf.
 *
 * Lernziele
 * - Sie können Fehler an der Grenze zu Room in ein Result umwandeln.
 * - Sie können die Aufgabe eines Repository beschreiben.
 */
