package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.peopledata.data.local.IPersonDao
import de.rogallab.mobile.peopledata.data.local.dtos.PersonDto
import de.rogallab.mobile.data.mapping.toPersonListItem
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlin.coroutines.cancellation.CancellationException

class PersonReadModel(
   private val _personDao: IPersonDao,
   private val _dispatcherIo: CoroutineDispatcher,
) : IPersonReadModel {

   // flowOn verlagert Abfrage und Mapping auf den IO-Dispatcher.
   override fun observeListItems(): Flow<Result<List<PersonListItem>>> =
      _personDao.observeAll()
         .map { dtos -> Result.success(dtos.map(PersonDto::toPersonListItem)) }
         .flowOn(_dispatcherIo)
         // Ein Fehler beendet den Flow. Retry startet eine neue Collection.
         .catch { throwable ->
            // Ein Abbruch der Coroutine ist kein Lesefehler.
            if (throwable is CancellationException) throw throwable
            emit(Result.failure(throwable))
         }

}

/*
 * Didaktik
 * Lesen und Schreiben sind hier getrennt. Das Repository lädt und schreibt
 * einzelne Personen. Das ReadModel beobachtet die ganze Liste. Beide
 * verwenden dasselbe DAO.
 *
 * Der Flow endet nicht nach der ersten Liste. Room sendet nach jedem Write
 * weitere Werte. map bildet die Tabellenzeilen auf PersonListItem ab. flowOn
 * verlagert diese Arbeit auf den IO-Dispatcher.
 *
 * Ein Fehler würde den Flow mit einer Exception beenden. catch macht daraus
 * ein Fehler-Result. Das ViewModel kann es wie jedes andere Result behandeln.
 *
 * Lernziele
 * - Sie können einen Flow aus Room abbilden und Fehler als Result liefern.
 * - Sie können die Wirkung von map, flowOn und catch erklären.
 */
