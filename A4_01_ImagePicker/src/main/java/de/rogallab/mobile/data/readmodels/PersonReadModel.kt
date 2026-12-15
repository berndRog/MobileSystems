package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.shared.data.local.IPersonDao
import de.rogallab.mobile.shared.data.local.dtos.PersonDto
import de.rogallab.mobile.data.mapping.toPersonListItem
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlin.coroutines.cancellation.CancellationException

/**
 * Bildet die sortierten Room-Abfrageergebnisse auf Listenprojektionen ab.
 * Nach Schreiboperationen veröffentlicht die beobachtete Abfrage
 * die aktualisierten Daten.
 */
class PersonReadModel(
   private val _personDao: IPersonDao,
   private val _dispatcherIo: CoroutineDispatcher,
) : IPersonReadModel {

   // flowOn legt den Dispatcher für die vorgelagerte Verarbeitung
   // und das Mapping fest.
   override fun observeListItems(): Flow<Result<List<PersonListItem>>> =
      _personDao.observeAll()
         .map { dtos -> Result.success(dtos.map(PersonDto::toPersonListItem)) }
         .flowOn(_dispatcherIo)
         // Scheitert die Collection, liefert sie ein Fehler-Result.
         // Retry startet eine neue Collection.
         .catch { throwable ->
            if (throwable is CancellationException) throw throwable
            emit(Result.failure(throwable))
         }

}

/*
 * Didaktik und Lernziele
 *
 * Die Leseseite erzeugt PersonListItem direkt aus den Room-Daten.
 * Flow transportiert Datenänderungen zur Liste, ohne dass Compose
 * SQL kennen muss. map erzeugt die Projektionen, flowOn verschiebt
 * die vorgelagerte Verarbeitung, catch macht Ladefehler sichtbar.
 * Cancellation beendet die Collection unverändert.
 */
