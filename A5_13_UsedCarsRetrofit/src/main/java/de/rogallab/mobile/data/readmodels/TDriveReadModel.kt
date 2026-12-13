package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.data.repositories.CarRepository
import de.rogallab.mobile.data.repositories.PersonRepository
import de.rogallab.mobile.data.repositories.TDriveRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import kotlin.coroutines.cancellation.CancellationException
import de.rogallab.mobile.shared.domain.utilities.resultOf
import de.rogallab.mobile.domain.readmodels.ITDriveReadModel
import de.rogallab.mobile.domain.readmodels.TDriveListItem

class TDriveReadModel(
   private val _repository: TDriveRepository,
   private val _people: PersonRepository,
   private val _cars: CarRepository,
   private val _dispatcherIo: CoroutineDispatcher,
) : ITDriveReadModel {
   // Erforderliche Beziehungen erst nach Abschluss aller initialen Ladevorgänge auflösen.
   override fun observeListItems(): Flow<Result<List<TDriveListItem>>> =
      combine(_repository.observeAll(), _people.observeAll(), _cars.observeAll()) { drives, people, cars ->
         resultOf(block = {
            val drivers = people.getOrThrow().associateBy { it.id }
            val vehicles = cars.getOrThrow().associateBy { it.id }
            drives.getOrThrow().map { drive ->
               val driver = requireNotNull(drivers[drive.personId]) {
                  "Missing driver ${drive.personId} for test drive ${drive.id}"
               }
               val car = requireNotNull(vehicles[drive.carId]) {
                  "Missing car ${drive.carId} for test drive ${drive.id}"
               }
               TDriveListItem(drive.id, driver.fullName, car.displayName, drive.start, drive.isCompleted)
            }
         })
      }.flowOn(_dispatcherIo)
         .catch { throwable ->
            if (throwable is CancellationException) throw throwable
            emit(Result.failure(throwable))
         }
}

/*
 * Didaktik und Lernziele
 *
 * - Die Domain-Verträge entsprechen A5_02; Retrofit ersetzt die Datenbeschaffung.
 * - Repositories halten die einzigen Bestände und koordinieren initiale GETs und Retry.
 * - ReadModels projizieren ohne N+1-Abfragen oder eigene Bestandslisten.
 * - Namensänderungen erscheinen aus denselben Snapshots in allen Projektionen.
 * - Fehler bleiben Result.failure; Cancellation wird weitergereicht.
 */
