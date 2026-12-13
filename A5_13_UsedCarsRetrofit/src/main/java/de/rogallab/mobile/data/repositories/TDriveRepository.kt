package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.mapping.toTestDrive
import de.rogallab.mobile.data.mapping.toTestDriveDto
import de.rogallab.mobile.data.remote.ITDriveWebservice
import de.rogallab.mobile.data.remote.dtos.TDriveDto
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import retrofit2.HttpException

class TDriveRepository(
   private val _webservice: ITDriveWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : ITDriveRepository {
   private val _state = MutableStateFlow<Result<List<TDrive>>>(Result.success(emptyList()))

   private val _requests = Mutex()
   private var _hasLoaded = false
   @Volatile private var _refreshAttempt = 0L
   private var _lastRefresh: Result<Unit> = Result.success(Unit)

   fun observeAll(): Flow<Result<List<TDrive>>> = flow {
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
            val loaded = sorted(_webservice.getAll().map(TDriveDto::toTestDrive))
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

   override suspend fun findById(id: String): Result<TDrive?> =
      _requests.withLock {
         try {
            val tDrive = _webservice.getById(id).toTestDrive()
            upsert(tDrive)
            Result.success(tDrive)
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

   override suspend fun create(tDrive: TDrive): Result<Unit> = write {
      upsert(_webservice.create(tDrive.toTestDriveDto()).toTestDrive())
   }

   override suspend fun update(tDrive: TDrive): Result<Unit> = write {
      upsert(_webservice.update(tDrive.id, tDrive.toTestDriveDto()).toTestDrive())
   }

   override suspend fun remove(tDrive: TDrive): Result<Unit> = write {
      val response = _webservice.delete(tDrive.id)
      if (!response.isSuccessful) throw HttpException(response)
      _state.value = Result.success(
         _state.value.getOrDefault(emptyList()).filterNot { it.id == tDrive.id }
      )
   }


   private fun upsert(tDrive: TDrive) {
      val values = _state.value.getOrDefault(emptyList()).filterNot { it.id == tDrive.id } + tDrive
      _state.value = Result.success(sorted(values))
   }

   private fun sorted(values: List<TDrive>) = values.sortedWith(
      compareBy<TDrive> { it.isCompleted }.thenBy { it.start }
   )

   private suspend fun write(block: suspend () -> Unit): Result<Unit> =
      _requests.withLock {
         try {
            block()
            Result.success(Unit)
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
 * - Dieser Snapshot ist der einzige beobachtbare TDrive-Bestand.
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
