package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.mapping.toCar
import de.rogallab.mobile.data.mapping.toCarDto
import de.rogallab.mobile.data.remote.ICarWebservice
import de.rogallab.mobile.data.remote.isRemoteImageUrl
import de.rogallab.mobile.data.remote.toImageRequestPart
import de.rogallab.mobile.data.remote.dtos.CarDto
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import java.net.URI
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import retrofit2.HttpException

class CarRepository(
   private val _webservice: ICarWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : ICarRepository {
   private val _state = MutableStateFlow<Result<List<Car>>>(Result.success(emptyList()))

   private val _requests = Mutex()
   private var _hasLoaded = false
   @Volatile private var _refreshAttempt = 0L
   private var _lastRefresh: Result<Unit> = Result.success(Unit)

   fun observeAll(): Flow<Result<List<Car>>> = flow {
      val result = loadSnapshot(force = false)
      if (result.isFailure) {
         emit(Result.failure(result.exceptionOrNull()!!))
         return@flow
      }
      emitAll(_state)
   }

   // Einen bereits gefüllten Snapshot explizit aktualisieren.
   suspend fun refresh(): Result<Unit> = loadSnapshot(force = true)

   private suspend fun loadSnapshot(force: Boolean): Result<Unit> {
      val observedAttempt = _refreshAttempt
      return _requests.withLock {
         // Gleichzeitige Aufrufer teilen den abgeschlossenen Versuch, auch bei Fehlern.
         if (_refreshAttempt != observedAttempt) return@withLock _lastRefresh
         if (!force && _hasLoaded && _lastRefresh.isSuccess) return@withLock Result.success(Unit)
         _lastRefresh = try {
            val loaded = sorted(_webservice.getAll().map(CarDto::toCar))
            _state.value = Result.success(loaded)
            _hasLoaded = true
            Result.success(Unit)
         } catch (exception: CancellationException) {
            throw exception
         } catch (throwable: Throwable) {
            // Die letzte erfolgreiche Liste erhalten, einschließlich von einem späteren Upsert unabhängiger Einträge.
            Result.failure(_networkExceptionMapper.map(throwable))
         }
         _refreshAttempt++
         _lastRefresh
      }
   }

   override suspend fun findById(id: String): Result<Car?> =
      _requests.withLock {
         try {
            Result.success(_webservice.getById(id).toCar().also(::upsert))
         }
         catch (exception: CancellationException) {
            throw exception
         }
         catch (exception: HttpException) {
            if (exception.code() == 404) Result.success(null)
            else Result.failure(_networkExceptionMapper.map(exception))
         }
         catch (throwable: Throwable) {
            Result.failure(_networkExceptionMapper.map(throwable))
         }
      }

   suspend fun findByPersonId(personId: String): Result<List<Car>> = request {
      _webservice.getByPersonId(personId).map(CarDto::toCar)
   }

   override suspend fun create(car: Car): Result<Unit> = request {
      val localImages = car.imagePaths.filterNot(String::isRemoteImageUrl)
      localImages.forEach(String::toImageRequestPart)

      val created = _webservice.create(
         car.copy(imagePaths = emptyList()).toCarDto()
      )
      try {
         var persisted = created
         localImages.forEach { imagePath ->
            persisted = _webservice.uploadImage(
               created.id,
               imagePath.toImageRequestPart(),
            )
         }
         upsert(persisted.toCar())
      }
      catch (exception: Throwable) {
         runCatching { _webservice.delete(created.id) }
         throw exception
      }
   }

   override suspend fun update(car: Car): Result<Unit> = request {
      var persisted = _webservice.update(
         car.id,
         car.copy(imagePaths = emptyList()).toCarDto(),
      )

      val desiredRemoteUrls = car.imagePaths.filter(String::isRemoteImageUrl).toSet()
      persisted.imageUrls
         .filterNot(desiredRemoteUrls::contains)
         .forEach { imageUrl ->
            persisted = _webservice.deleteImage(
               car.id,
               requireNotNull(URI(imageUrl).path.substringAfterLast('/').takeIf(String::isNotBlank)),
            )
         }

      car.imagePaths
         .filterNot(String::isRemoteImageUrl)
         .forEach { imagePath ->
            persisted = _webservice.uploadImage(
               car.id,
               imagePath.toImageRequestPart(),
            )
         }
      upsert(persisted.toCar())
   }

   override suspend fun remove(car: Car): Result<Unit> = request {
      val response = _webservice.delete(car.id)
      if (!response.isSuccessful) throw HttpException(response)
      _state.value = Result.success(
         _state.value.getOrDefault(emptyList()).filterNot { it.id == car.id }
      )
   }


   private fun upsert(car: Car) {
      val cars = _state.value.getOrDefault(emptyList()).filterNot { it.id == car.id } + car
      _state.value = Result.success(sorted(cars))
   }

   private fun sorted(cars: List<Car>) = cars.sortedWith(
      compareBy<Car> { it.manufacturer.lowercase() }.thenBy { it.model.lowercase() }
   )

   private suspend fun <T> request(block: suspend () -> T): Result<T> =
      _requests.withLock {
         try {
            Result.success(block())
         }
         catch (exception: CancellationException) {
            throw exception
         }
         catch (throwable: Throwable) {
            Result.failure(_networkExceptionMapper.map(throwable))
         }
      }

}

/*
 * Didaktik und Lernziele
 *
 * - Dieser Snapshot ist der einzige beobachtbare Car-Bestand.
 * - ReadModels projizieren oder kombinieren ihn ohne zusätzliche Bestandslisten.
 * - Der erste Collector lädt; weitere Collector verwenden den geladenen Snapshot.
 * - Nach einem Ladefehler startet eine neue Collection den Retry nur für diese Quelle.
 * - Ein lokaler Mutex serialisiert HTTP-Zugriffe und Snapshot-Änderungen. Ein
 *   verspäteter GET kann dadurch keinen neueren Schreibzustand überschreiben.
 * - Gleichzeitige Ladeversuche teilen über die Versuchszählung ihr Ergebnis.
 * - Refresh-Fehler verändern den letzten erfolgreichen Bestand nicht.
 * - HTTP 404 bleibt bei findById ein erfolgreiches null. Netzwerkfehler behalten
 *   Status und Ursache; Cancellation bleibt Kontrollfluss.
 * - Bestehende Upload- und Kompensationsabläufe bleiben erhalten. Ihre
 *   weitergehende Absicherung gehört zu WP6.
 */
