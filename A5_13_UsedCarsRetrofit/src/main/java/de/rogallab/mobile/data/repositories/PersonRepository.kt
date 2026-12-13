package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.data.remote.dtos.PersonDto
import de.rogallab.mobile.data.remote.isRemoteImageUrl
import de.rogallab.mobile.data.remote.toImageRequestPart
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import retrofit2.HttpException

class PersonRepository(
   private val _webservice: IPersonWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : IPersonRepository {

   // Retrofit-GET-Requests liefern eine Response statt eines beobachtbaren Datenbank-Flows.
   // Dieser StateFlow hält den aktuellen In-Memory-Beobachtungszustand für observeAll().
   private val _peopleStateFlow: MutableStateFlow<Result<List<Person>>> =
      MutableStateFlow(Result.success(emptyList()))

   private val _requests = Mutex()
   private var _hasLoaded = false
   @Volatile private var _refreshAttempt = 0L
   private var _lastRefresh: Result<Unit> = Result.success(Unit)

   override fun observeAll(): Flow<Result<List<Person>>> = flow {
      val result = loadSnapshot(force = false)
      if (result.isFailure) {
         emit(Result.failure(result.exceptionOrNull()!!))
         return@flow
      }
      emitAll(_peopleStateFlow)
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
            val loaded = sorted(_webservice.getAll().map(PersonDto::toPerson))
            _peopleStateFlow.value = Result.success(loaded)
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

   override suspend fun findById(id: String): Result<Person?> =
      _requests.withLock {
         try {
            // Eine Person vom Server per GET laden und den Beobachtungszustand synchronisieren.
            val person = _webservice.getById(id).toPerson()
            upsertPerson(person)
            Alog.d(TAG, "findById: $person")
            Result.success(person)
         }
         catch (exception: CancellationException) {
            throw exception
         }
         catch (exception: HttpException) {
            // HTTP 404 entspricht dem gültigen Ergebnis „Person nicht vorhanden“.
            if (exception.code() == 404) Result.success(null)
            else Result.failure(_networkExceptionMapper.map(exception))
         }
         catch (throwable: Throwable) {
            Result.failure(_networkExceptionMapper.map(throwable))
         }
      }

   override suspend fun create(person: Person): Result<Unit> =
      _requests.withLock {
         try {
            // Einen möglichen Dateiteil vor dem Anlegen der Ressource validieren und erstellen.
            val imagePart = person.imagePath
               ?.takeUnless(String::isBlank)
               ?.takeUnless(String::isRemoteImageUrl)
               ?.toImageRequestPart()

            // ImageUrl wird in PeopleImagesApi vom Server verwaltet und ist deshalb nicht
            // Bestandteil der JSON-Create-Operation.
            val created = _webservice
               .create(person.copy(imagePath = null).toPersonDto())
               .toPerson()

            val persisted = try {
               if (imagePart == null) created
               else _webservice.uploadImage(created.id, imagePart).toPerson()
            }
            catch (exception: CancellationException) {
               rollbackCreate(created.id)
               throw exception
            }
            catch (throwable: Throwable) {
               // Create wiederholbar halten, wenn der zweite Request fehlschlägt.
               rollbackCreate(created.id)
               throw throwable
            }

            upsertPerson(persisted)
            Alog.d(TAG, "create: $persisted")
            Result.success(Unit)
         }
         catch (exception: CancellationException) {
            throw exception
         }
         catch (throwable: Throwable) {
            Result.failure(_networkExceptionMapper.map(throwable))
         }
      }

   override suspend fun update(person: Person): Result<Unit> =
      _requests.withLock {
         try {
            // Das JSON-Update ändert nur Person-Eigenschaften. PeopleImagesApi erhält
            // seine aktuelle ImageUrl, bis einer der separaten Bild-Endpunkte aufgerufen wird.
            val jsonUpdated = _webservice.update(
               id = person.id,
               person = person.copy(imagePath = null).toPersonDto(),
            ).toPerson()

            val imagePath = person.imagePath?.takeUnless(String::isBlank)
            val updated = when {
               imagePath == null ->
                  _webservice.deleteImage(person.id).toPerson()

               imagePath.isRemoteImageUrl() ->
                  jsonUpdated

               else ->
                  _webservice
                     .uploadImage(person.id, imagePath.toImageRequestPart())
                     .toPerson()
            }

            // Den lokalen Beobachtungszustand durch das autoritative Serverergebnis ersetzen.
            upsertPerson(updated)
            Alog.d(TAG, "update: $updated")
            Result.success(Unit)
         }
         catch (exception: CancellationException) {
            throw exception
         }
         catch (throwable: Throwable) {
            Result.failure(_networkExceptionMapper.map(throwable))
         }
      }

   // POST Person und POST Image sind zwei unabhängige HTTP-Operationen. Wenn der
   // zweite Request fehlschlägt, die neu angelegte Person entfernen, damit Save wiederholbar bleibt.
   private suspend fun rollbackCreate(id: String) {
      try {
         val response = _webservice.delete(id)
         if (!response.isSuccessful)
            Alog.e(TAG, "rollback create failed: HTTP ${response.code()}")
      }
      catch (throwable: Throwable) {
         Alog.e(TAG, "rollback create failed: ${throwable.message}")
      }
   }

   override suspend fun remove(person: Person): Result<Unit> =
      _requests.withLock {
         try {
            // DELETE liefert keinen Person-Body; deshalb wird der Beobachtungszustand explizit geändert.
            val response = _webservice.delete(person.id)
            if (!response.isSuccessful)
               throw HttpException(response)

            removePersonFromState(person.id)
            Alog.d(TAG, "remove: $person")
            Result.success(Unit)
         }
         catch (exception: CancellationException) {
            throw exception
         }
         catch (throwable: Throwable) {
            Result.failure(_networkExceptionMapper.map(throwable))
         }
      }

   private fun upsertPerson(person: Person) {
      val people = _peopleStateFlow.value.getOrDefault(emptyList())
      val updated = people.filterNot { it.id == person.id } + person
      _peopleStateFlow.value = Result.success(sorted(updated))
   }

   // Nach einem erfolgreichen DELETE-Request eine Person aus dem Beobachtungszustand entfernen.
   private fun removePersonFromState(id: String) {
      val people = _peopleStateFlow.value.getOrDefault(emptyList())
      _peopleStateFlow.value = Result.success(
         people.filterNot { person: Person -> person.id == id }
      )
   }

   // Dieselbe sichtbare Reihenfolge wie auf dem Server und im Room-Beispiel erhalten.
   private fun sorted(people: List<Person>): List<Person> =
      people.sortedWith(
         compareBy<Person> { person -> person.lastName.lowercase() }
            .thenBy { person -> person.firstName.lowercase() }
      )

   companion object {
      private const val TAG = "<-PersonRepository"
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Dieser Snapshot ist der einzige beobachtbare Person-Bestand.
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
