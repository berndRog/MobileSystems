package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.data.mapping.toSellerCarItem
import de.rogallab.mobile.data.repositories.CarRepository
import de.rogallab.mobile.data.repositories.PersonRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import kotlin.coroutines.cancellation.CancellationException
import de.rogallab.mobile.shared.domain.utilities.resultOf
import de.rogallab.mobile.domain.readmodels.ICarReadModel
import de.rogallab.mobile.domain.readmodels.CarListItem
import de.rogallab.mobile.domain.readmodels.CarSelectItem
import de.rogallab.mobile.domain.readmodels.SellerCarItem

class CarReadModel(
   private val _repository: CarRepository,
   private val _people: PersonRepository,
   private val _dispatcherIo: CoroutineDispatcher,
) : ICarReadModel {
   // combine wartet auf beide initialen Ladevorgänge; LEFT JOIN erhält Fahrzeuge ohne Verkäufer.
   override fun observeListItems(): Flow<Result<List<CarListItem>>> =
      combine(_repository.observeAll(), _people.observeAll()) { cars, people ->
         resultOf(block = {
            val sellers = people.getOrThrow().associateBy { it.id }
            cars.getOrThrow().map { car ->
               CarListItem(car.id, car.displayName, car.primaryImagePath, car.price,
                  sellers[car.personId]?.fullName)
            }
         })
      }.flowOn(_dispatcherIo)
         .catch { throwable ->
            if (throwable is CancellationException) throw throwable
            emit(Result.failure(throwable))
         }

   override fun observeSelectItems(): Flow<Result<List<CarSelectItem>>> =
      _repository.observeAll()
         .map { result -> result.map { cars -> cars.map { CarSelectItem(it.id, it.displayName) } } }
         .flowOn(_dispatcherIo)
         .catch { throwable ->
            if (throwable is CancellationException) throw throwable
            emit(Result.failure(throwable))
         }

   override suspend fun findBySellerId(sellerId: String): Result<List<SellerCarItem>> =
      resultOf(block = { _repository.findByPersonId(sellerId).getOrThrow().map { it.toSellerCarItem() } })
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
