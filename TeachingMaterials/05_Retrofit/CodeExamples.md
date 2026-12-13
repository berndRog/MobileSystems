# Vollständige Codebeispiele

REST-Referenz aus AP 6f.2b.1; die Navigation ist auf den aktuellen Shared-Stand AP 7b.4 nachgeführt. Diese Kopien sind lesbare Lehrbeispiele; produktiv bleiben die verlinkten Kotlin-Dateien maßgeblich. Jeder Auszug ist eine vollständige Datei einschließlich Imports und Didaktikblock. Laufnachweise: [Validation](Validation.md).

## HTTP-Vertrag

Projekt: A5_10_PeopleRetrofit
Pfad: [src/main/java/de/rogallab/mobile/data/remote/IPersonWebservice.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/remote/IPersonWebservice.kt)
Beschreibung/Lernziel: JSON, Multipart und Response-Verträge unterscheiden.
Version: AP 6f.2b.1, Arbeitsstand auf Basis 0215d168; SHA-256: `4e4124c2ae03ece5e750412c5aa0d6a46b6bb67e4991ed5856411e9aef961219`. Kein neuer Commit behauptet.

```kotlin
package de.rogallab.mobile.data.remote

import de.rogallab.mobile.data.remote.dtos.PersonDto
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.Part
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface IPersonWebservice {

   // Request all people
   @GET("peopleapi/v1/people")
   suspend fun getAll(): List<PersonDto>

   // Request only the number of stored people without transferring the complete list.
   @GET("peopleapi/v1/people/count")
   suspend fun countAll(): Int

   // Insert the supplied id into the {id} placeholder of the request path.
   // A successful response body is converted into one PersonDto.
   @GET("peopleapi/v1/people/{id}")
   suspend fun getById(
      @Path("id") id: String,
   ): PersonDto

   // The complete transport object is serialized as JSON.
   @POST("peopleapi/v1/people")
   suspend fun create(
      @Body person: PersonDto,
   ): PersonDto

   // PUT addresses one resource and sends the changed transport object as JSON.
   @PUT("peopleapi/v1/people/{id}")
   suspend fun update(
      @Path("id") id: String,
      @Body person: PersonDto,
   ): PersonDto

   // Only the image file uses multipart/form-data. The server returns the
   // updated person whose imageUrl now addresses the stored server image.
   @Multipart
   @POST("peopleapi/v1/people/{id}/image")
   suspend fun uploadImage(
      @Path("id") id: String,
      @Part file: MultipartBody.Part,
   ): PersonDto

   // Removing an image is a separate resource operation as well.
   @DELETE("peopleapi/v1/people/{id}/image")
   suspend fun deleteImage(
      @Path("id") id: String,
   ): PersonDto

   // DELETE has no Person response body. Response<Unit> keeps the HTTP status
   // available so the repository can verify that the request succeeded.
   @DELETE("peopleapi/v1/people/{id}")
   suspend fun delete(
      @Path("id") id: String,
   ): Response<Unit>
}

/*
 * Didaktik und Lernziele
 *
 * - IPersonWebservice beschreibt den HTTP-Vertrag zwischen Android-Client und
 *   PeopleImagesApi. Die Retrofit-Annotationen legen fest, welche HTTP-Methode,
 *   welcher Pfad und welche Parameter für einen Aufruf verwendet werden.
 *
 * - @GET, @POST, @PUT und @DELETE entsprechen unmittelbar den HTTP-Methoden der
 *   REST-API. @Path ersetzt einen Platzhalter wie {id} durch den übergebenen Wert.
 *   Die suspend-Funktionen können dadurch aus Coroutines aufgerufen werden, ohne
 *   den aufrufenden Thread während der Netzwerkoperation zu blockieren.
 *
 * - GET liefert JSON. Der kotlinx.serialization-Converter übersetzt die Antwort
 *   automatisch in List<PersonDto>, PersonDto bzw. Int. Die Retrofit-Schnittstelle
 *   arbeitet damit mit Transportobjekten und nicht mit der Domain-Entität Person.
 *
 * - countAll() ist eine gezielte Abfrage für das Client-Seeding. Statt zuerst alle
 *   Personen zu übertragen und anschließend list.size auszuwerten, liefert die
 *   WebAPI nur die Anzahl der Datensätze.
 *
 * - Create und Update verwenden weiterhin @Body. kotlinx.serialization serialisiert
 *   PersonDto als JSON. PeopleImagesApi ignoriert imageUrl beim Erzeugen und bewahrt
 *   beim Aktualisieren die vorhandene Server-URL.
 *
 * - uploadImage() bildet den einzigen Multipart-Request dieser Schnittstelle.
 *   Das Part-Feld heißt entsprechend dem Serververtrag "file" und enthält nur
 *   Dateiname, Medientyp und Binärdaten des Bildes.
 *
 * - deleteImage() entfernt die Bildressource getrennt von den Personendaten.
 *   Beide Bildoperationen liefern die aktualisierte PersonDto zurück.
 *
 * - DELETE liefert keinen PersonDto zurück. Response<Unit> wird verwendet, damit
 *   das Repository trotzdem den HTTP-Status auswerten und Fehler erkennen kann.
 *
 * - Die Rolle ähnelt IPersonDao aus A5_01: Beide Schnittstellen kapseln den Zugang
 *   zur Datenquelle. Das DAO beschreibt jedoch lokale Room-Operationen, während
 *   IPersonWebservice den entfernten HTTP-Vertrag der PeopleImagesApi beschreibt.
 */
```

## Remote-DTO

Projekt: A5_10_PeopleRetrofit
Pfad: [src/main/java/de/rogallab/mobile/data/remote/dtos/PersonDto.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/remote/dtos/PersonDto.kt)
Beschreibung/Lernziel: Serverfelder einschließlich imageUrl erkennen.
Version: AP 6f.2b.1, Arbeitsstand auf Basis 0215d168; SHA-256: `4430fc3dd9db2848770495dc0cf2cce4e076f7e796240d73b308a2678d6e3e9d`. Kein neuer Commit behauptet.

```kotlin
package de.rogallab.mobile.data.remote.dtos

import kotlinx.serialization.Serializable

// JSON representation returned by PeopleImagesApi.
@Serializable
data class PersonDto(
   val id: String,
   val firstName: String,
   val lastName: String,
   val email: String? = null,
   val phone: String? = null,
   val imageUrl: String? = null,
)

/*
 * Didaktik und Lernziele
 *
 * - PersonDto bildet den JSON-Vertrag der WebAPI ab und bleibt in der Data-Schicht.
 * - @Serializable erzeugt die für kotlinx.serialization benötigte Serialisierung.
 * - Die Domain verwendet weiterhin Person und kennt weder Retrofit noch JSON.
 * - imageUrl ist ein optionaler String in der Antwort. PeopleImagesApi verwaltet
 *   diesen Wert; Create und Update ändern ihn nicht direkt.
 */
```

## Repository-Port

Projekt: A5_10_PeopleRetrofit
Pfad: [src/main/java/de/rogallab/mobile/domain/repositories/IPersonRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/repositories/IPersonRepository.kt)
Beschreibung/Lernziel: Einzelabruf und Schreiben von Listen-Reads trennen.
Version: AP 6f.2b.1, Arbeitsstand auf Basis 0215d168; SHA-256: `512100eb184f203477b153ae6a052386d74052499348d4b32fa3deb07f765e1c`. Kein neuer Commit behauptet.

```kotlin
package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.Person

/**
 * Domain port for loading one person and writing validated snapshots.
 * Success with null from findById means absence; other failures use Result.
 * Implementations propagate cancellation. Reactive list reads use IPersonReadModel.
 * remove deletes the server record; the use case coordinates local file cleanup.
 */
interface IPersonRepository {
   suspend fun findById(id: String): Result<Person?>

   suspend fun create(person: Person): Result<Unit>
   suspend fun update(person: Person): Result<Unit>
   suspend fun remove(person: Person): Result<Unit>
}```

## Repository

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt)  
Beschreibung/Lernziel: JSON, Bildabläufe, HTTP 404 und NonCancellable-Kompensation erhalten.  
Version: AP 6f.2b.1, Arbeitsstand auf Basis 0215d168; SHA-256: `766714376d2a28a271921f944aec01ba02246e980141e53225b1432c70e35b7d`. Kein neuer Commit behauptet.

```kotlin
package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.data.remote.isRemoteImageUrl
import de.rogallab.mobile.data.remote.toImageRequestPart
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import retrofit2.HttpException

// Coordinate JSON and image requests without retaining feature data.
class PersonRepository(
   private val _webservice: IPersonWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : IPersonRepository {

   override suspend fun findById(id: String): Result<Person?> =
      resultOf(
         block = {
            try {
               // Load a single person from the server.
               val person = _webservice.getById(id).toPerson()

               Alog.d(TAG, "findById: $person")
               person
            }
            catch (exception: HttpException) {
               // HTTP 404 represents the valid result
               // "person does not exist".
               if (exception.code() == 404) null
               else throw exception
            }
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun create(person: Person): Result<Unit> =
      resultOf(
         block = {
            // Validate and build a possible file part
            // before creating the resource.
            val imagePart = person.imagePath
               ?.takeUnless(String::isBlank)
               ?.takeUnless(String::isRemoteImageUrl)
               ?.toImageRequestPart()

            // ImageUrl is managed by the server and is therefore
            // not part of the JSON create operation.
            val created = _webservice
               .create(person.copy(imagePath = null).toPersonDto())
               .toPerson()

            // Upload the image if a local image file is available.
            val persisted = try {
               if (imagePart == null) created
               else _webservice
                  .uploadImage(created.id, imagePart)
                  .toPerson()
            }
            catch (t: Throwable) {
               // Attempt to remove the newly created person
               // if the image request fails or is cancelled.
               withContext(NonCancellable) { rollbackCreate(created.id) }
               throw t
            }

            Alog.d(TAG, "create: $persisted")
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(
         block = {
            // Update the person properties.
            // The current ImageUrl is preserved by the server.
            val jsonUpdated = _webservice.update(
               id = person.id,
               person = person.copy(imagePath = null).toPersonDto(),
            ).toPerson()

            // Determine whether the image must be deleted,
            // retained or replaced.
            val imagePath = person.imagePath
               ?.takeUnless(String::isBlank)

            val updated = when {

               // No image: delete the existing server image.
               imagePath == null ->
                  _webservice.deleteImage(person.id)
                     .toPerson()

               // Remote image URL: retain the existing server image.
               imagePath.isRemoteImageUrl() ->
                  jsonUpdated

               // Local image file: upload the replacement image.
               else ->
                  _webservice
                     .uploadImage(person.id, imagePath.toImageRequestPart())
                     .toPerson()
            }

            Alog.d(TAG, "update: $updated")
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun remove(person: Person): Result<Unit> =
      resultOf(
         block = {

            // Delete the person from the server.
            val response = _webservice.delete(person.id)

            if (!response.isSuccessful)
               throw HttpException(response)

            Alog.d(TAG, "remove: $person")
         },
         mapException = _networkExceptionMapper::map,
      )

   // POST Person and POST Image are independent HTTP operations.
   // If the image request fails, attempt to delete the newly
   // created person before retrying.
   //
   // This is a best-effort compensation. Cancellation or a
   // failing DELETE can leave the server resource in place.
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

   companion object {
      private const val TAG = "<-PersonRepository"
   }
}

/*
 * Didaktik und Lernziele
 *
 * Das Repository führt Einzelabrufe und REST-Schreiboperationen aus.
 * Es hält keinen fachlichen Listenbestand. Änderungen werden durch einen
 * expliziten Listen-Read im ViewModel sichtbar.
 * JSON und Bildübertragung bleiben getrennte HTTP-Operationen.
 * Die bestehende Kompensation einschließlich NonCancellable bleibt erhalten.
 * Fehlerklassifikation, HTTP-404-Vertrag und Cancellation bleiben unverändert.
 */
```

## ReadModel-Port

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/domain/readmodels/IPersonReadModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/readmodels/IPersonReadModel.kt)  
Beschreibung/Lernziel: Suspendierender One-Shot-Vertrag.  
Version: AP 6f.2b.1, Arbeitsstand auf Basis 0215d168; SHA-256: `416598dfd70bd2cbb39945474bf936fc862c5167c1395d49baeeb1276686e5cf`. Kein neuer Commit behauptet.

```kotlin
package de.rogallab.mobile.domain.readmodels

interface IPersonReadModel {
   suspend fun selectListItems(): Result<List<PersonListItem>>
}

/*
 * Didaktik und Lernziele
 *
 * Retrofit liest einmal pro Aufruf. Der reaktive UiState gehört dem ViewModel.
 * Room verwendet dagegen weiterhin beobachtbare Abfragen.
 */
```

## ReadModel

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt)  
Beschreibung/Lernziel: Ein GET, lokale Antwortsortierung und direkte Projektion ohne Bestand.  
Version: AP 6f.2b.1, Arbeitsstand auf Basis 0215d168; SHA-256: `2e593dfbae5f97f621bb76373f6a7b6df4e97ac591cf53b719dc46426b62976c`. Kein neuer Commit behauptet.

```kotlin
package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.data.remote.dtos.PersonDto
import de.rogallab.mobile.data.mapping.toPersonListItem
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.resultOf

class PersonReadModel(
   private val _webservice: IPersonWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : IPersonReadModel {
   override suspend fun selectListItems(): Result<List<PersonListItem>> =
      resultOf(
         block = {
            // Preserve the previous case-insensitive last-name/first-name list order.
            _webservice.getAll()
               .sortedWith(
                  compareBy<PersonDto> { it.lastName.lowercase() }
                     .thenBy { it.firstName.lowercase() },
               )
               .map { it.toPersonListItem() }
         },
         mapException = _networkExceptionMapper::map,
      )
}

/*
 * Didaktik und Lernziele
 *
 * Ein Read liefert genau die Antwort eines REST-Aufrufs.
 * Remote-DTOs werden direkt auf ListItems projiziert.
 * Es gibt keinen fachlichen Bestand, Flow oder eigenen CoroutineScope.
 * resultOf reicht Cancellation weiter; der Mapper klassifiziert Netzwerkfehler.
 */
```

## Mapping-Wege

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/data/mapping/mappings.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/mapping/mappings.kt)  
Beschreibung/Lernziel: DTO direkt auf ListItem, Details über Person abbilden.  
Version: AP 6f.2b.1, Arbeitsstand auf Basis 0215d168; SHA-256: `5783325dae41f265b410d448bbe439f059674f702224f612fe8117c0932b9fae`. Kein neuer Commit behauptet.

```kotlin
package de.rogallab.mobile.data.mapping

import de.rogallab.mobile.data.remote.dtos.PersonDto
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.readmodels.PersonListItem

// Map the server image reference into the editable domain model.
fun PersonDto.toPerson(): Person =
   Person(
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imagePath = imageUrl,
      id = id,
   )

// Copy values to JSON; image writes use separate server endpoints.
fun Person.toPersonDto(): PersonDto =
   PersonDto(
      id = id,
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imageUrl = imagePath,
   )

// Project the response directly; list reads do not need a domain entity.
fun PersonDto.toPersonListItem(): PersonListItem =
   PersonListItem(
      id = id,
      fullName = "$firstName $lastName".trim(),
      email = email,
      phone = phone,
      imagePath = imageUrl,
   )

/*
 * Didaktik und Lernziele
 *
 * Listen: Remote-DTO -> ListItem -> UiState.
 * Detail und Schreiben: Remote-DTO <-> Person <-> PersonForm.
 * Die DTO-Namen und der HTTP-Vertrag bleiben unverändert.
 */
```

## Intents

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/ui/people/list/PeopleIntent.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleIntent.kt)  
Beschreibung/Lernziel: Read, CancelRead, Retry und fachliche Aktionen unterscheiden.  
Version: AP 6f.2b.1, Arbeitsstand auf Basis 0215d168; SHA-256: `a80a7103c559d07eb0de395ec89f3ed5ebe4b5e261950022dc1522a9be0206a4`. Kein neuer Commit behauptet.

```kotlin
package de.rogallab.mobile.ui.people.list

sealed interface PeopleIntent {
   data object Read : PeopleIntent
   data object CancelRead : PeopleIntent
   data object RetryLoad : PeopleIntent
   data object Create : PeopleIntent
   data class Detail(val personId: String) : PeopleIntent
   data class RequestRemove(val personId: String) : PeopleIntent
   data class ConfirmRemove(val personId: String) : PeopleIntent
}

/*
 * Didaktik und Lernziele
 *
 * Aktivierung und Retry verwenden dieselbe Leseoperation.
 * Eine Löschanforderung bleibt von ihrer Bestätigung getrennt.
 */
```

## UiState

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/ui/people/list/PeopleUiState.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleUiState.kt)  
Beschreibung/Lernziel: Anzeigezustand hinter einer StateFlow-Ansicht halten.  
Version: AP 6f.2b.1, Arbeitsstand auf Basis 0215d168; SHA-256: `98088565a5a13346993259696730a51afb6dc5c5d722e8a0d0b10fc37b082c02`. Kein neuer Commit behauptet.

```kotlin
package de.rogallab.mobile.ui.people.list

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.readmodels.PersonListItem

/**
 * Durable list rendering data, independent of Snackbar and navigation events.
 * A load failure may coexist with retained items; the adapter renders the failure.
 */
@Immutable
data class PeopleUiState(
   val isLoading: Boolean = false,
   val listItems: List<PersonListItem> = emptyList(),
   val loadFailure: String? = null,
)

/*
 * Didaktik und Lernziele
 *
 * - Die Liste beobachtet Anzeigeprojektionen statt editierbarer Domain-Entitäten.
 * - isLoading und loadFailure bestimmen die Darstellung und das Retry-Angebot.
 * - Eine Löschbestätigung ist ein Effect und verändert diesen State nicht vorzeitig.
 */
```

## Listen-ViewModel und Delete mit anschließendem Read

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt)  
Beschreibung/Lernziel: Jobs, Cancellation, persistente Fehler und Delete-Erfolg getrennt behandeln.  
Version: AP 6f.2b.1, Arbeitsstand auf Basis 0215d168; SHA-256: `eadf0b72b959d70e54af5e4bd954613533ac9371773b6865c920725547f93fe0`. Kein neuer Commit behauptet.

```kotlin
package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.usecases.PersonUcDelete
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.ui.network.userMessageOr
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

// Own the reactive list UI state; REST reads themselves are one-shot operations.
class PeopleViewModel(
   private val _readModel: IPersonReadModel,
   private val _personUcDelete: PersonUcDelete,
   private val _stringProvider: IStringProvider,
   private val _effectDelegate: EffectDelegate<PeopleEffect>,
) : ViewModel(), IEffectSource<PeopleEffect> by _effectDelegate {

   // Prepare messages without changing the operation's coroutine or effect transport.
   private val _effects = EffectDispatcher<PeopleEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { PeopleEffect.ShowError(it) },
      _messageEffect = { PeopleEffect.ShowMessage(it) },
      _tag = TAG,
   )

   private val _stateFlow = MutableStateFlow(PeopleUiState())
   val stateFlow: StateFlow<PeopleUiState> = _stateFlow.asStateFlow()
   private var _readJob: Job? = null

   fun onIntent(intent: PeopleIntent) {
      Alog.d(TAG, "intent: $intent")
      when (intent) {
         PeopleIntent.Read,
         PeopleIntent.RetryLoad -> readPeople()
         PeopleIntent.CancelRead -> cancelRead()
         PeopleIntent.Create -> _effects.launchEmit(PeopleEffect.NavigateTo(null))
         is PeopleIntent.Detail -> _effects.launchEmit(PeopleEffect.NavigateTo(intent.personId))
         is PeopleIntent.RequestRemove -> requestRemove(intent.personId)
         is PeopleIntent.ConfirmRemove -> confirmRemove(intent.personId)
      }
   }

   private fun readPeople() {
      // Main-thread intents replace an obsolete request, even while it is loading.
      _readJob?.cancel()
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }

      // Assign ownership before execution, including an immediately completed read.
      val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
         try {
            currentCoroutineContext().ensureActive()

            val result = _readModel.selectListItems()
            currentCoroutineContext().ensureActive()
            val items = result.getOrThrow()
            _stateFlow.update { it.copy(listItems = items, loadFailure = null) }
         } catch (exception: CancellationException) {
            throw exception
         } catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            val fallback = _stringProvider.getString(R.string.error_people_observe)
            val message = exception.userMessageOr(fallback, _stringProvider)
            Alog.e(TAG, message, exception)
            // Keep the last successful list; persistent read failures are not effects.
            _stateFlow.update { it.copy(loadFailure = message) }
         }
      }
      _readJob = job
      job.invokeOnCompletion {
         // Also runs when cancellation happens before the coroutine starts.
         if (_readJob === job) {
            _stateFlow.update { it.copy(isLoading = false) }
         }
      }
      job.start()
   }

   private fun cancelRead() {
      _readJob?.cancel()
      _readJob = null
      _stateFlow.update { it.copy(isLoading = false) }
   }

   // A swipe asks for confirmation before anything is deleted.
   private fun requestRemove(personId: String) {
      val item = findPerson(personId) ?: return
      viewModelScope.launch {
         val message = _stringProvider.getString(
            R.string.message_person_remove_confirm,
            item.fullName,
         )
         val actionLabel = _stringProvider.getString(R.string.action_confirm)
         _effects.emit(PeopleEffect.ConfirmRemove(message, actionLabel, item.id))
      }
   }

   // The confirmed action passes only the id; the use case reloads the person.
   private fun confirmRemove(personId: String) {
      val item = findPerson(personId) ?: return
      viewModelScope.launch {

         try {


            _personUcDelete(item.id).getOrThrow()

            // Ensure that the coroutine is still active.
            currentCoroutineContext().ensureActive()

            // A GET failure is handled independently and must not become a delete failure.
            readPeople()

            // Emit a success message.
            _effects.showMessage(R.string.message_person_removed, item.fullName)
         }

         // Preserve cooperative coroutine cancellation.
         catch(e: CancellationException) { throw e }

         // Handle Result failures and directly thrown exceptions.
         catch(e: Exception) {
            if (e is CancellationException) throw e
            currentCoroutineContext().ensureActive()

            val fallback = _stringProvider.getString(R.string.error_person_remove)
            val error = e.userMessageOr(fallback, _stringProvider)
            _effects.showError(error, e)
         }
      }
   }

   private fun findPerson(personId: String): PersonListItem? {
      val item = _stateFlow.value.listItems.find { it.id == personId }
      if (item == null) _effects.launchShowMessage(R.string.error_person_not_found)
      return item
   }

   companion object { private const val TAG = "<-PeopleViewModel" }
}

/*
 * Didaktik und Lernziele
 *
 * Der einzige fachliche Listenbestand liegt im immutable UiState.
 * Aktivierung und Retry verwenden denselben One-Shot Read, nicht einen Collector.
 * Job-Cancellation und ensureActive weisen verspätete Ergebnisse ab.
 * Nur der aktuelle Job darf isLoading zurücksetzen; auch Abbruch vor dem Start
 * gibt den Loading-Zustand zuverlässig frei. Es gibt keinen Ladeversuchszähler.
 * Delete-Erfolg startet einen eigenständigen Read. Dessen Fehler erhält ListItems
 * und wird nicht als fehlgeschlagene Löschung oder zusätzliche Snackbar behandelt.
 * EffectDispatcher, ursprüngliche Bestätigungs-ID und Schreibfehler bleiben erhalten.
 */
```

## Aktivierung und Darstellung

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt)  
Beschreibung/Lernziel: DisposableEffect von gewöhnlicher Recomposition unterscheiden; lokales Scaffold erhalten.  
Version: AP 6f.2b.1, Arbeitsstand auf Basis 0215d168; SHA-256: `1bcb47028af1f52a77b5543c9c126b52b521325065604f5503b6f41b0d9f5aed`. Kein neuer Commit behauptet.

```kotlin
package de.rogallab.mobile.ui.people.list.comp

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleUiState
import de.rogallab.mobile.ui.people.list.PeopleViewModel

// Connect list state and typed effects to the screen and host callbacks.
// AppNavigation owns Snackbar coordination; this Scaffold owns its layout.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeopleAdapter(
   viewModel: PeopleViewModel,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onConfirmRemove: (String, String, String) -> Unit,
   onNavigateTo: (String?) -> Unit,
   modifier: Modifier = Modifier,
) {
   val tag = "<-PeopleAdapter"
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // UI collection follows the lifecycle; requests belong to the ViewModel.
   val peopleUiState: PeopleUiState
      by viewModel.stateFlow.collectAsStateWithLifecycle()
   val loadFailure = peopleUiState.loadFailure

   // Only committed destination activation starts a request, never recomposition.
   DisposableEffect(viewModel, isActiveDestination) {
      if (isActiveDestination) viewModel.onIntent(PeopleIntent.Read)
      onDispose {
         if (isActiveDestination) viewModel.onIntent(PeopleIntent.CancelRead)
      }
   }

   // Collect transient effects through LaunchedEffect while composed. Forward them
   // to the host instead of storing navigation or Snackbar requests in UiState.
   EffectHandler(viewModel.effects) { peopleEffect ->
      when (peopleEffect) {
         is PeopleEffect.ShowMessage -> onMessage(peopleEffect.message)
         is PeopleEffect.ShowError -> onError(peopleEffect.message)
         // The controller queues the action Snackbar; its action sends ConfirmRemove back.
         is PeopleEffect.ConfirmRemove -> onConfirmRemove(
            peopleEffect.message,
            peopleEffect.actionLabel,
            peopleEffect.personId,
         )
         is PeopleEffect.NavigateTo -> onNavigateTo(peopleEffect.personId)
      }
   }

   val activity = LocalActivity.current

   Scaffold(
      modifier = modifier.fillMaxSize(),
      containerColor = colorScheme.surface,
      topBar = {
         TopAppBar(
            navigationIcon = {
               IconButton(onClick = {
                  Alog.d(tag, "Exit Application")
                  activity?.finish()
               }) {
                  Icon(imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                     contentDescription = "Exit")
               }
            },
            title = { Text(text = stringResource(R.string.people_list)) }
         )
      },
      snackbarHost = {
         if (isActiveDestination) {
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.testTag("peopleSnackbarHost"))
         }
      },
      floatingActionButton = {
         ExtendedFloatingActionButton(
            modifier = Modifier
               .testTag("peopleCreateFab"),
            containerColor = colorScheme.secondary,
            onClick = { viewModel.onIntent(PeopleIntent.Create) },
            icon = {
               Icon(imageVector = Icons.Default.Add,
                  contentDescription = null)
            },
            text = { Text(text = stringResource(R.string.action_create)) },
         )
      },
   ) { innerPadding ->
      val contentModifier = Modifier.fillMaxSize()
         .padding(innerPadding).consumeWindowInsets(innerPadding)
      if (peopleUiState.isLoading) {
         Box(modifier = contentModifier, contentAlignment = Alignment.TopCenter) {
            CircularProgressIndicator(modifier = Modifier.size(64.dp))
         }
      } else if (loadFailure != null) {
         Column(
            modifier = contentModifier.padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
         ) {
            Text(text = loadFailure)
            Button(onClick = { viewModel.onIntent(PeopleIntent.RetryLoad) }) {
               Text(text = stringResource(R.string.action_retry))
            }
         }
      } else {
         PeopleScreen(
            people = peopleUiState.listItems,
            onDetail = { viewModel.onIntent(PeopleIntent.Detail(it)) },
            onDelete = { viewModel.onIntent(PeopleIntent.RequestRemove(it)) },
            modifier = contentModifier.padding(horizontal = 16.dp),
         )
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation besitzt SnackbarHostState, Controller und dessen CoroutineScope.
 * Der Adapter besitzt das Screen-Scaffold mit TopAppBar und SnackbarHost sowie FAB.
 * Nur der aktive Navigationseintrag komponiert einen Host für den gemeinsamen Zustand.
 * Material 3 koordiniert FAB-Position und Snackbar-Abstand.
 * innerPadding wird einmal angewendet und konsumiert; manuelle Abstandsformeln entfallen.
 * Loading und LoadFailure bleiben dauerhafte UiState-Darstellungen; Retry ist ein Intent.
 * Aktivierung liest einmal; Recomposition und abgebrochenes Predictive Back lesen nicht.
 * Ein erneuter Fehler erhält die letzte Liste im UiState; die bestehende Fehleransicht bleibt.

 * Effects übergeben Meldungen und Navigation an Host-Callbacks. Der Screen rendert
 * Zustand und meldet Aktionen zurück, ohne Snackbar- oder Navigationsverwaltung.
 * Ein Scaffold ist ein Layout-Container und keine Architekturgrenze.
 */
```

## Koin-Konfiguration

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/di/appModules.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/di/appModules.kt)  
Beschreibung/Lernziel: Zustandslose Services und isolierte Editor-Sessions verdrahten.  
Version: AP 6f.2b.1, Arbeitsstand auf Basis 0215d168; SHA-256: `8580b3eef81947cf0c84252a7541a10cbc16f86541c34c5b76e1a30a909fd9b1`. Kein neuer Commit behauptet.

```kotlin
package de.rogallab.mobile.di

import retrofit2.Retrofit
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.data.remote.isRemoteImageUrl
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.data.remote.Seed
import de.rogallab.mobile.data.remote.SeedApi
import de.rogallab.mobile.data.repositories.PersonRepository
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.usecases.PersonUcCreate
import de.rogallab.mobile.domain.usecases.PersonUcDelete
import de.rogallab.mobile.domain.usecases.PersonUcUpdate
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.domain.images.IImageEdit
import de.rogallab.mobile.shared.domain.images.ImageSelectionMode
import de.rogallab.mobile.shared.ui.images.ImageEditDelegate
import de.rogallab.mobile.data.readmodels.PersonReadModel
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.ui.people.create_detail.PersonValidator
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module

// Share stateless REST services and keep each editor's image session isolated.
fun appModule(): Module = module {

   val tag = "<-appModule"

   single { AppTiming() }

   single<IPersonWebservice> {
      get<Retrofit>().create(IPersonWebservice::class.java)
   }

   Alog.i(tag, "single    -> Seed")
   single<Seed> {
      Seed(
         _imageFileStorage = get<IImageFileStorage>(),
      )
   }
   Alog.i(tag, "single    -> SeedApi")
   single<SeedApi> {
      SeedApi(_personWeb = get(), _seed = get())
   }

   single<IPersonRepository> {
      PersonRepository(
         _webservice = get<IPersonWebservice>(),
         _networkExceptionMapper = get<NetworkExceptionMapper>(),
      )
   }

   single<IPersonReadModel> {
      PersonReadModel(
         _webservice = get<IPersonWebservice>(),
         _networkExceptionMapper = get<NetworkExceptionMapper>(),
      )
   }

   Alog.i(tag, "single    -> PersonValidator")
   single<PersonValidator> {
      PersonValidator(
         context = androidContext(),
      )
   }

   // This feature factory overrides the image-session factory registered by Shared.
   // Its storage wrapper ignores remote URLs during replace, commit and discard.
   // Each editor still receives its own session; server deletion stays in the repository.
   factory<IImageEdit> {
      val storage = get<IImageFileStorage>()
      de.rogallab.mobile.shared.ui.images.ImageEdit(
         object : IImageFileStorage by storage {
            override suspend fun deleteImageFromAppStorage(imagePath: String?): Result<Unit> =
               if (imagePath?.isRemoteImageUrl() == true) Result.success(Unit)
               else storage.deleteImageFromAppStorage(imagePath)
         }
      )
   }

   Alog.i(tag, "factory   -> PersonUcCreate")
   factory<PersonUcCreate> { parameters ->
      PersonUcCreate(
         _repository = get<IPersonRepository>(),
         _imageEdit = parameters.get<IImageEdit>(),
         _imageFileStorage = get<IImageFileStorage>(),
      )
   }

   Alog.i(tag, "factory   -> PersonUcUpdate")
   factory<PersonUcUpdate> { parameters ->
      PersonUcUpdate(
         _repository = get<IPersonRepository>(),
         _imageEdit = parameters.get<IImageEdit>(),
         _imageFileStorage = get<IImageFileStorage>(),
      )
   }

   Alog.i(tag, "viewModel -> PersonViewModel")
   viewModel { parameters ->
      // Both save use cases must share the ViewModel's image edit session.
      val imageEdit = get<IImageEdit>()

      PersonViewModel(
         personId = parameters.getOrNull<String>(),
         _repository = get<IPersonRepository>(),
         _stringProvider = get<IStringProvider>(),
         _validator = get<PersonValidator>(),
         _images = ImageEditDelegate(
            session = imageEdit,
            storage = get<IImageFileStorage>(),
            mode = ImageSelectionMode.REPLACE,
            maxImages = 1,
         ),
         _personUcCreate = get<PersonUcCreate> {
            parametersOf(imageEdit)
         },
         _personUcUpdate = get<PersonUcUpdate> {
            parametersOf(imageEdit)
         },
         _effectDelegate = get<EffectDelegate<PersonEffect>>(personEffectQualifier),
      )
   }

   Alog.i(tag, "factory   -> PersonUcDelete")
   factory<PersonUcDelete> {
      PersonUcDelete(
         _repository = get<IPersonRepository>(),
         _imageFileStorage = get<IImageFileStorage>()
      )
   }

   Alog.i(tag, "viewModel -> PeopleViewModel")
   viewModel {
      PeopleViewModel(
         _readModel = get<IPersonReadModel>(),
         _personUcDelete = get<PersonUcDelete>(),
         _stringProvider = get<IStringProvider>(),
         _effectDelegate = get<EffectDelegate<PeopleEffect>>(peopleEffectQualifier),
      )
   }
}
```

## Save, Closing und Rücknavigation

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt)  
Beschreibung/Lernziel: Erst nach erfolgreichem Save und Session-Verarbeitung navigieren; Fachliche Detailverarbeitung erhalten; REST-Wartezeiten und Timing-Abhängigkeit entfernt.  
Version: AP 6f.2b.1, Arbeitsstand auf Basis 0215d168; SHA-256: `7cb5328a2f6435d61e3c62e44038b17e54e0dbf6e1bae1548e7498707f4ac2a2`. Kein neuer Commit behauptet.

```kotlin
package de.rogallab.mobile.ui.people.create_detail

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.usecases.PersonUcCreate
import de.rogallab.mobile.domain.usecases.PersonUcUpdate
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.ui.network.userMessageOr
import de.rogallab.mobile.shared.domain.images.IImageEditDelegate
import de.rogallab.mobile.shared.domain.images.ImageChange
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import de.rogallab.mobile.shared.R as SharedR

/**
 * Owns raw form input, persistent load outcomes and coordinated Save/Cancel actions.
 * Save normalizes and validates one snapshot before invoking a use case.
 * Busy and closing guards serialize editor actions; late camera files are rejected.
 * Network errors are localized with userMessageOr; cancellation propagates.
 */
class PersonViewModel(
   val personId: String?,
   private val _repository: IPersonRepository,
   private val _stringProvider: IStringProvider,
   private val _validator: PersonValidator,
   private val _images: IImageEditDelegate,
   private val _personUcCreate: PersonUcCreate,
   private val _personUcUpdate: PersonUcUpdate,
   private val _effectDelegate: EffectDelegate<PersonEffect>,
) : ViewModel(), IEffectSource<PersonEffect> by _effectDelegate {

   // Prepare messages without changing the operation's coroutine or effect transport.
   private val _effects = EffectDispatcher<PersonEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { PersonEffect.ShowError(it) },
      _messageEffect = { PersonEffect.ShowMessage(it) },
      _tag = TAG,
   )

   private val _personId = personId?.toNullableInput()
   private val _isNew = _personId == null
   // Block further actions until navigation handles the closing effect.
   private var _isClosing = false

   // A new person starts with an empty form; an existing person is loaded first.
   private val _initialState =
      if (_isNew) PersonUiState(form = PersonForm(), isNew = true)
      else PersonUiState(isNew = false, isLoading = true)

   private val _stateFlow = MutableStateFlow(_initialState)
   val stateFlow: StateFlow<PersonUiState> = _stateFlow.asStateFlow()

   init {
      if (_isNew) _images.start(emptyList())
      else loadPerson(_personId!!)
   }

   fun onIntent(intent: PersonIntent) {
      // Text and selection edits stay available while images are processed.
      if (  (_stateFlow.value.isSaving || _isClosing) &&
            (  intent is PersonIntent.FirstNameChange ||
               intent is PersonIntent.LastNameChange ||
               intent is PersonIntent.EmailChange ||
               intent is PersonIntent.PhoneChange)
         ) return

      when (intent) {
         is PersonIntent.FirstNameChange -> changeFirstName(intent.firstName)
         is PersonIntent.LastNameChange -> changeLastName(intent.lastName)
         is PersonIntent.EmailChange -> changeEmail(intent.email)
         is PersonIntent.PhoneChange -> changePhone(intent.phone)
         is PersonIntent.GalleryImageSelected -> storeGalleryImage(intent.sourceUri)
         is PersonIntent.CameraImageTaken -> storeCameraImage(intent.imagePath)
         is PersonIntent.RemoveImage -> removeImage(intent.imagePath)
         is PersonIntent.ImageFailed -> _effects.launchShowError(intent.message)
         PersonIntent.RetryLoad ->
            if (!_isClosing && !_isNew && !_stateFlow.value.isLoading &&
               _stateFlow.value.loadFailure is PersonLoadFailure.Failed) {
               loadPerson(_personId!!)
            }
         PersonIntent.Save -> save()
         PersonIntent.Cancel -> cancel()
      }
   }

   // Retry is gated by isLoading; the ViewModel always edits the original id.
   private fun loadPerson(id: String) {
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }

      viewModelScope.launch {
         try {


            val person = _repository.findById(id).getOrThrow()
            currentCoroutineContext().ensureActive()
            if (_isClosing) return@launch
            if (person == null) {
               _stateFlow.update {
                  it.copy(isLoading = false, loadFailure = PersonLoadFailure.NotFound(
                     _stringProvider.getString(R.string.error_person_not_found)))
               }
            } else {
               _images.start(listOfNotNull(person.imagePath))
               _stateFlow.update {
                  it.copy(form = person.toPersonForm(), isLoading = false, loadFailure = null)
               }
            }
         }
         catch (e: CancellationException) { throw e }
         catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            if (_isClosing) return@launch
            val fallback = _stringProvider.getString(R.string.error_person_load)
            val error = e.userMessageOr(fallback, _stringProvider)
            // Persistent failures are logged once and do not emit an error effect.
            Alog.e(TAG, error, e)
            _stateFlow.update {
               it.copy(isLoading = false, loadFailure = PersonLoadFailure.Failed(error))
            }
         }
      }
   }

   // Raw input is stored unchanged; normalization happens on Save.
   private fun changeFirstName(firstName: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(firstName = firstName))
      }

   private fun changeLastName(lastName: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(lastName = lastName))
      }

   private fun changeEmail(email: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(email = email))
      }

   private fun changePhone(phone: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(phone = phone))
      }

   private fun changeImagePath(imagePath: String?) {
      if (_stateFlow.value.isSaving || _isClosing) return
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(imagePath = imagePath))
      }
   }

   // All image entry points run on Main, like the other UI intents.
   private fun beginImageChange(): Boolean {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) return false
      _stateFlow.update { it.copy(isEditingImages = true) }
      return true
   }

   private fun changeImages(
      operation: suspend () -> Result<ImageChange>
   ) {
      if (!beginImageChange()) return
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
            currentCoroutineContext().ensureActive()
            operation()
               .onSuccess { change ->
                  currentCoroutineContext().ensureActive()
                  change.paths?.let { paths -> changeImagePath(paths.firstOrNull()) }
                  if (change.failedImports > 0) {
                     _effects.showError(SharedR.string.error_image_save)
                  }
               }
               .onFailure { error ->
                  currentCoroutineContext().ensureActive()
                  if (error is CancellationException) throw error
                  _effects.showError(SharedR.string.error_image_save, error)
               }
         }
         finally {
            _stateFlow.update { it.copy(isEditingImages = false) }
         }
      }
   }

   private fun storeGalleryImage(uri: Uri) =
      changeImages { _images.importGallery(listOf(uri)) }

   private fun storeCameraImage(path: String) {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) {
         viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            _images.rejectCamera(path).onFailure { error ->
               if (error is CancellationException) throw error
               currentCoroutineContext().ensureActive()
               // Shared already logs rejected-camera cleanup failures.
               if (!_isClosing) _effects.showError(SharedR.string.error_image_save)
            }
         }
      } else changeImages { _images.acceptCamera(path) }
   }

   private fun removeImage(path: String?) {
      val imagePath = path ?: _stateFlow.value.form.imagePath ?: return
      changeImages { _images.remove(imagePath) }
   }

   private fun save() {
      val state = _stateFlow.value
      if (state.isSaving || state.isEditingImages || _isClosing || state.isLoading || state.loadFailure != null) return

      // This immutable snapshot is the only input to the write operation.
      val form = state.form.normalized()
      _stateFlow.update { it.copy(form = form) }
      val error = _validator.validatePerson(form)
      if (error != null) {
         _effects.launchShowError(error)
         return
      }
      val person: Person = form.toPerson()

      // Mark the attempt synchronously, before the coroutine can be scheduled.
      _stateFlow.update { it.copy(isSaving = true) }
      // Enter try/finally immediately, even if the scope is cancelled before dispatch.
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
            currentCoroutineContext().ensureActive()

            val result =
               if (_isNew) _personUcCreate(person)
               else _personUcUpdate(person)

            result.getOrThrow()
            currentCoroutineContext().ensureActive()
            _isClosing = true
            // Send both effects sequentially in the save coroutine.
            _effects.showMessage(R.string.message_person_saved, person.fullName)
            _effects.emit(PersonEffect.NavigateBack(BackReason.Save))
         } catch (e: CancellationException) {
            throw e
         } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            val fallback = _stringProvider.getString(R.string.error_person_save)
            val error = e.userMessageOr(fallback, _stringProvider)
            _effects.showError(error, e)
         } finally {
            _stateFlow.update { it.copy(isSaving = false) }
         }
      }
   }

   private fun cancel() {
      if (_stateFlow.value.isSaving || _stateFlow.value.isEditingImages || _isClosing) return
      // Once Cancel is accepted, Save must not race the pending navigation.
      _isClosing = true
      viewModelScope.launch {
         try {
            _images.discard().getOrThrow()
            currentCoroutineContext().ensureActive()
            _effects.emit(PersonEffect.NavigateBack(BackReason.Cancel))
         } catch (e: CancellationException) {
            throw e
         } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            _isClosing = false
            _effects.showError(SharedR.string.error_image_save, e)
         }
      }
   }

   companion object { private const val TAG = "<-PersonViewModel" }
}

/*
 * Didaktik und Lernziele
 *
 * - userMessageOr(...) aus Shared/UI löst klassifizierte Netzwerkfehler über
 *   IStringProvider auf; andere Fehler behalten den fachlichen Fallback.
 * - Persistente Ladefehler bleiben ausschließlich im UiState und werden dort
 *   einmal mit der ursprünglichen Ursache protokolliert, ohne zusätzlichen Effect.
 * - Einmalige Fehler laufen mit lokalisiertem Text und ursprünglichem Throwable
 *   über EffectDispatcher; am Aufrufer werden sie nicht zusätzlich protokolliert.
 *
 * - EffectDispatcher bereitet Meldungen auf; EffectDelegate transportiert die
 *   unveränderten Feature-Effects. Persistente Ladefehler bleiben im UiState.
 * - launch-Aufrufe starten Versand aus Intents. showError, showMessage und emit
 *   bleiben innerhalb laufender Operationen in deren Coroutine und Reihenfolge.
 * - Fachliche Guards, Bild-Session und Persistenz bleiben im ViewModel bzw.
 *   Use Case. try/catch/finally, getOrThrow und Result-Callbacks bleiben erhalten.
 * - Fehler mit Ursache werden im Dispatcher einmal protokolliert; bereits
 *   protokolliertes technisches Cleanup wird ohne Throwable weitergereicht.
 *
 * Lernziele:
 * - Meldungsaufbereitung von fachlicher Fehlerbehandlung unterscheiden.
 * - Coroutine-Lebensdauer und sequenziellen Effect-Versand erhalten.
 */
```

## Detail-Effects und System Back

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt)  
Beschreibung/Lernziel: Fachliches Cancel und Host-Callbacks erhalten.  
Version: AP 6f.2b.1, Arbeitsstand auf Basis 0215d168; SHA-256: `42dd7ae4e176598f97a6e310e789e694dfd93fc965995bec8b1e4184af7bd89d`. Kein neuer Commit behauptet.

```kotlin
package de.rogallab.mobile.ui.people.create_detail.comp

import androidx.compose.runtime.collectAsState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.shared.ui.images.CameraPickerHandler
import de.rogallab.mobile.shared.ui.images.GalleryPickerHandlerSingle
import de.rogallab.mobile.ui.people.create_detail.BackReason
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.create_detail.PersonIntent
import de.rogallab.mobile.ui.people.create_detail.PersonLoadFailure
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import org.koin.compose.koinInject
import de.rogallab.mobile.shared.R as SharedR

/**
 * Connects editor state, feature effects and Activity Result pickers to PersonViewModel.
 * Host callbacks enqueue messages or navigate; this Scaffold owns system insets and IME layout.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonAdapter(
   viewModel: PersonViewModel,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onNavigateBack: (BackReason) -> Unit,
   imageFileStorage: IImageFileStorage = koinInject(),
   modifier: Modifier = Modifier,
) {
   val tag = "<-PersonAdapter"
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Collect rendering state while the lifecycle is active. This collection does not
   // control every coroutine or operation owned by the ViewModel.
   val personUiState by viewModel.stateFlow.collectAsStateWithLifecycle()

   // The editable form contains raw input, independently of the persisted Person.
   val person = personUiState.form
   val loadFailure = personUiState.loadFailure

   // EffectHandler collects through LaunchedEffect while composed, separately from
   // lifecycle-aware state collection. Host callbacks navigate or enqueue messages;
   // this adapter's Scaffold renders the shared Snackbar state.
   EffectHandler(viewModel.effects) { personEffect ->
      when (personEffect) {
         is PersonEffect.ShowMessage -> onMessage(personEffect.message)
         is PersonEffect.ShowError -> onError(personEffect.message)
         is PersonEffect.NavigateBack -> onNavigateBack(personEffect.reason)
      }
   }

   // Resolve the image error text in the UI layer for errors that originate
   // directly from the Android camera interaction.
   val imageSaveError =
      stringResource(SharedR.string.error_image_save)

   val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()

   // Keep Activity Result handlers composed even when loading, failure or saving
   // changes the visible content. Pending picker results still reach the ViewModel.
   GalleryPickerHandlerSingle(
      onImageSelected = { viewModel.onIntent(PersonIntent.GalleryImageSelected(it)) },
   ) { galleryActions ->
      CameraPickerHandler(
         imageFileStorage = imageFileStorage,
         onPhotoStored = { viewModel.onIntent(PersonIntent.CameraImageTaken(it)) },
         onError = { viewModel.onIntent(PersonIntent.ImageFailed(imageSaveError)) },
      ) { cameraActions ->
         // Include camera-file preparation as well as delegate work in UI guards.
         val imageBusy = personUiState.isEditingImages || cameraActions.isBusy
         // System Back requests Cancel, unlike the toolbar arrow's Save action.
         // Consume image-busy Back locally; the ViewModel enforces its other closing guards.
         NavigationBackHandler(
            state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
            isBackEnabled = lifecycleState.isAtLeast(Lifecycle.State.RESUMED),
            onBackCompleted = {
               if (!imageBusy) viewModel.onIntent(PersonIntent.Cancel)
            },
         )

         Scaffold(
            modifier = modifier.fillMaxSize().imePadding(),
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
               TopAppBar(
                  navigationIcon = {
                     IconButton(
                        enabled = !personUiState.isSaving && !personUiState.isLoading && !imageBusy,
                        // With a usable form the toolbar arrow requests Save; a load
                        // failure offers Cancel instead. Neither action pops the stack here.
                        onClick = {
                           viewModel.onIntent(if (loadFailure == null) PersonIntent.Save else PersonIntent.Cancel)
                        }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                           contentDescription = stringResource(if (loadFailure == null) R.string.action_save else R.string.action_back))
                     }
                  },
                  title = {
                     Text(text = stringResource(if (personUiState.isNew) R.string.person_create
                     else R.string.person_detail))
                  },
               )
            },
            snackbarHost = {
               if (isActiveDestination) {
                  SnackbarHost(hostState = snackbarHostState, modifier = Modifier.testTag("personSnackbarHost:${viewModel.personId}"))
               }
            },
         ) { innerPadding ->
            Box(
               modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding),
            ) {
               // Show initial loading before the form is available.
               if (personUiState.isLoading) {
                  CircularProgressIndicator(
                     modifier = Modifier.align(Alignment.TopCenter).size(64.dp),
                  )
               }
               // Persistent load failures replace the form: NotFound offers leaving,
               // while Failed offers Retry for the same id, without another error Snackbar.
               else if (loadFailure != null) {
                  Column(
                     modifier = Modifier.fillMaxSize().padding(24.dp),
                     verticalArrangement = Arrangement.Center,
                     horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                     Text(
                        text = loadFailure.message,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 16.dp),
                     )
                     Button(enabled = !imageBusy, onClick = {
                        viewModel.onIntent(
                           if (loadFailure is PersonLoadFailure.NotFound) PersonIntent.Cancel
                           else PersonIntent.RetryLoad
                        )
                     }) {
                        Text(text = stringResource(
                           if (loadFailure is PersonLoadFailure.NotFound) R.string.action_back
                           else R.string.action_retry
                        ))
                     }
                  }
               }
               // Forward current values and translate callbacks into typed intents.
               else {
                  // Connect the current UI state and all user actions to PersonScreen.
                  PersonScreen(
                     isNew = personUiState.isNew,
                     isLoading = personUiState.isLoading,
                     isSaving = personUiState.isSaving,
                     isEditingImages = imageBusy,
                     firstName = person.firstName,
                     onFirstNameChange = { viewModel.onIntent(PersonIntent.FirstNameChange(it)) },
                     lastName = person.lastName,
                     onLastNameChange = { viewModel.onIntent(PersonIntent.LastNameChange(it)) },
                     email = person.email,
                     onEmailChange = { viewModel.onIntent(PersonIntent.EmailChange(it)) },
                     phone = person.phone,
                     onPhoneChange = { viewModel.onIntent(PersonIntent.PhoneChange(it)) },
                     // Display only the current selection; the session owns its file lifetime.
                     imagePath = person.imagePath,
                     // UI restrictions complement ViewModel guards rather than replacing them.
                     imageActionsEnabled = !personUiState.isSaving && !imageBusy,
                     // Gallery is delegated to its Activity Result handler.
                     onSelectPhoto = galleryActions.selectFromGallery,
                     // Camera is delegated to its Activity Result handler.
                     onTakePhoto = cameraActions.takePhoto,
                     // Request removal through ViewModel and delegate. The session may delete
                     // unused local files now; A5_10's session excludes server URLs from local deletion.
                     onRemovePhoto = { viewModel.onIntent(PersonIntent.RemoveImage(null)) },
                     // Save/Cancel actions remain ViewModel intents.
                     onSave = { viewModel.onIntent(PersonIntent.Save) },
                     onCancel = { viewModel.onIntent(PersonIntent.Cancel) },
                     modifier = Modifier
                        .fillMaxSize().padding(horizontal = 16.dp)
                        .verticalScroll(rememberScrollState())
                  )
                  // Consume form interaction while showing progress; picker handlers
                  // outside this content branch remain composed.
                  if (personUiState.isSaving) {
                     Box(
                        modifier = Modifier
                           .matchParentSize()
                           .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                           .clickable(
                              interactionSource = remember { MutableInteractionSource() },
                              indication = null,
                              onClick = {},
                           ),
                        contentAlignment = Alignment.TopCenter,
                     ) {
                        CircularProgressIndicator(
                           modifier = Modifier.padding(top = 24.dp).size(64.dp),
                        )
                     }
                  }
               }
            }
         }
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation besitzt SnackbarHostState, Controller und dessen CoroutineScope.
 * Der Adapter besitzt das Screen-Scaffold mit TopAppBar und SnackbarHost.
 * Nur der aktive Navigationseintrag komponiert einen Host für den gemeinsamen Zustand.
 * Material 3 koordiniert Systemleisten und den an die Tastatur angepassten Scaffold-Bereich.
 * innerPadding wird einmal angewendet und konsumiert; manuelle Abstandsformeln entfallen.
 * imePadding liegt am Scaffold. Das Formular scrollt innerhalb seines Content-Bereichs.
 * SavingOverlay und Interaktionssperre bleiben erhalten. Gallery- und Camera-Handler
 * bleiben auch bei Loading, LoadFailure und Saving außerhalb der Content-Zweige komponiert.

 * Effects übergeben Meldungen und Navigation an Host-Callbacks. Der Screen rendert
 * Zustand und meldet Aktionen zurück, ohne Snackbar- oder Navigationsverwaltung.
 * Ein Scaffold ist ein Layout-Container und keine Architekturgrenze.
 */
```

## Anwendungsspezifische Verdrahtung

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt)  
Beschreibung/Lernziel: Navigation und Snackbar über Entries hinweg verbinden, keine REST-Aufgaben im Navigator.  
Version: AP 7b.4, aktueller Navigationsstand auf Basis 61f1feb3; SHA-256: `074b933a55fc5b54ea411fcb3d6da59a92aecf55db70c2eabce9e610b92e1ad6`. Kein neuer Commit behauptet.

```kotlin
package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavDisplay
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavigator
import de.rogallab.mobile.shared.ui.navigation.single.rememberSingleNavigationState
import de.rogallab.mobile.ui.navigation.PeopleKey
import de.rogallab.mobile.ui.navigation.PersonKey
import de.rogallab.mobile.ui.people.create_detail.BackReason
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.create_detail.comp.PersonAdapter
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import de.rogallab.mobile.ui.people.list.comp.PeopleAdapter
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation() {
   val timing = koinInject<AppTiming>()
   val navigationState = rememberSingleNavigationState(startKey = PeopleKey)
   val navigator = remember(navigationState) {
      SingleNavigator(navigationState)
   }

   // Retain the list UI state across editor visits; activation starts a new read.
   val peopleViewModel = koinViewModel<PeopleViewModel>()

   // Keep messages, queued requests and action callbacks above destinations.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(
      snackbarHostState = snackbarHostState,
   )

   LaunchedEffect(navigator) {
      navigator.logStack("initial")
   }

   val provider = entryProvider<NavKey> {
      entry<PeopleKey> { key ->
         PeopleAdapter(
            viewModel = peopleViewModel,
            snackbarHostState = snackbarHostState,
            isActiveDestination = navigationState.isActive(key),
            onMessage = snackbarController::showMessage,
            onError = snackbarController::showError,
            onConfirmRemove = { message, actionLabel, personId ->
               snackbarController.showAction(
                  message = message,
                  actionLabel = actionLabel,
                  onAction = {
                     peopleViewModel.onIntent(
                        PeopleIntent.ConfirmRemove(personId),
                     )
                  },
               )
            },
            onNavigateTo = { personId ->
               navigator.navigateTo(
                  from = key,
                  destination = PersonKey(personId = personId),
               )
            },
         )
      }

      entry<PersonKey> { key ->
         // Resolve the editor inside its entry-specific ViewModelStore.
         val personViewModel = koinViewModel<PersonViewModel> {
            parametersOf(key.personId)
         }

         PersonAdapter(
            viewModel = personViewModel,
            snackbarHostState = snackbarHostState,
            isActiveDestination = navigationState.isActive(key),
            onMessage = snackbarController::showMessage,
            onError = snackbarController::showError,
            onNavigateBack = { reason ->
               // Validation, persistence and session closing happened in the feature.
               navigator.navigateBack(
                  from = key,
                  reason = reason.toPopReason(),
               )
            },
         )
      }
   }

   SingleNavDisplay(
      navState = navigationState,
      onSystemBack = navigator::onSystemBack,
      animationDuration = timing.animationDuration,
      entryProvider = provider,
   )
}

private fun BackReason.toPopReason(): PopReason = when (this) {
   BackReason.Save -> PopReason.SAVE
   BackReason.Cancel -> PopReason.CANCEL
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation verbindet Keys, ViewModels, Adapter und Host-Callbacks.
 * SingleNavigationState besitzt Zustand, SingleNavigator Operationen und Guards.
 * Das Listen-ViewModel lebt oberhalb der Ziele; der Editor gehört seinem Entry.
 * Snackbar-State und Controller-Scope überleben Zielwechsel. Nur der aktive
 * Besuch komponiert einen Host; dessen Timeout startet beim Hostwechsel neu.
 * Eine Löschbestätigung behält Listen-ViewModel und Person-ID. Erst ihre Action
 * sendet ConfirmRemove; Ablauf und Dismiss verändern keine Daten.
 * REST, One-Shot Reads und Serverbilder bleiben in ihren bestehenden Datenports
 * und Use Cases. Der Navigator kennt weder Netzwerk noch Bildsession-Regeln.
 * Toolbar-Save, System-Back-Cancel und Closing-Guards bleiben beim Feature.
 */
```

## Result und Cancellation

Projekt: Shared  
Pfad: [src/main/java/de/rogallab/mobile/shared/domain/utilities/resultOf.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/resultOf.kt)  
Beschreibung/Lernziel: Cancellation weiterreichen, andere Fehler in Result klassifizieren.  
Version: AP 8b.2, KDoc- und Kommentarstand auf Basis `31869ef3`; SHA-256: `72b99b02deb850be4e3c7704b297c37af18a1ccb8ad824389920d9b0fe81f44d`.

```kotlin
package de.rogallab.mobile.shared.domain.utilities

import kotlin.coroutines.cancellation.CancellationException

/**
 * Führt [block] suspendierend aus und verpackt den Rückgabewert in Result.success.
 * @param mapException Ordnet Fehler aus [block] vor Result.failure zu. Wirft der Mapper selbst, wird diese Exception weitergegeben.
 * @param onFinally Läuft beim Verlassen des Aufrufs auch bei Fehler oder Abbruch. Eine hier geworfene Exception kann das ursprüngliche Ergebnis ersetzen.
 * @throws CancellationException Wenn [block] einen Coroutine-Abbruch meldet.
 */
suspend inline fun <T> resultOf(
   crossinline block: suspend () -> T,       // try { block }
   crossinline onFinally: () -> Unit = {},   // finally { onFinally }
   crossinline mapException: (Throwable) -> Throwable = { it },
): Result<T> =

   try {
      Result.success(block())
   }

   // Eine CancellationException wird als Abbruch weitergegeben.
   catch (e: CancellationException) {
      throw e
   }

   // Nur Exceptions aus block gelangen in diesen catch-Zweig. Der Mapper läuft außerhalb des try-Blocks.
   catch (throwable: Throwable) {
      Result.failure(mapException(throwable))
   }

   // onFinally läuft sowohl bei Erfolg als auch bei einer Exception.
   finally {
      onFinally()
   }
```

## Netzwerkfehlerklassifikation

Projekt: Shared
Pfad: [src/main/java/de/rogallab/mobile/shared/data/network/NetworkExceptionMapper.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/NetworkExceptionMapper.kt)
Beschreibung/Lernziel: HTTP-Status und technische Ursache erhalten.
Version: AP 8b.2, KDoc- und Kommentarstand auf Basis `31869ef3`; SHA-256: `a85c48e10444517b279a29465a5b437919e1cf9b8288923bde4343351fbe4347`.

```kotlin
package de.rogallab.mobile.shared.data.network

import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException
import retrofit2.HttpException

/**
 * Ordnet Transport- und HTTP-Fehler der NetworkException-Hierarchie zu.
 * Die technische Ursache bleibt bei neu klassifizierten Fehlern erhalten.
 */
class NetworkExceptionMapper {

   /**
    * Klassifiziert [throwable]. Gibt bereits klassifizierte und unbekannte Fehler unverändert zurück.
    * @throws CancellationException Wenn die übergebene Exception einen Coroutine-Abbruch meldet.
    */
   fun map(throwable: Throwable): Throwable =
      when {
         throwable is CancellationException -> throw throwable

         throwable is NetworkException -> throwable

         throwable is SocketTimeoutException || throwable.isOkHttpCallTimeout() ->
            NetworkTimeoutException(
               message = "Network timeout",
               cause = throwable,
            )

         throwable is ConnectException || throwable is UnknownHostException ->
            ServerUnreachableException(
               message = "Server unreachable",
               cause = throwable,
            )

         throwable is HttpException ->
            HttpRequestException(
               code = throwable.code(),
               message = "HTTP ${throwable.code()}",
               cause = throwable,
            )

         throwable is IOException ->
            NetworkRequestException(
               message = "Network request failed",
               cause = throwable,
            )

         else -> throwable
      }

   // In OkHttp 5.5.1 erzeugt RealCall.timeoutExit die Exception InterruptedIOException("timeout").
   // OkHttp stellt dafür keinen eigenen öffentlichen Exception-Typ bereit.
   // Darum prüft der Mapper für diese Version die exakte Klasse und Meldung.
   // Bei einem OkHttp-Update den Erzeugungspfad und den zugehörigen Test erneut prüfen.
   // https://github.com/square/okhttp/blob/parent-5.5.1/okhttp/src/commonJvmAndroid/kotlin/okhttp3/internal/connection/RealCall.kt
   private fun Throwable.isOkHttpCallTimeout(): Boolean =
      javaClass == InterruptedIOException::class.java && message == "timeout"
}

/*
 * Didaktik und Lernziele
 *
 * - Der Mapper klassifiziert technische Fehler ohne Android-Context und
 *   ohne String-Ressourcen. Benutzermeldungen werden erst in Shared/UI aufgelöst.
 * - Cancellation ist Kontrollfluss und wird unverändert weitergeworfen.
 * - Bereits klassifizierte NetworkExceptions bleiben dieselben Instanzen;
 *   dieser Zweig steht insbesondere vor der allgemeinen IOException-Behandlung.
 * - cause bewahrt die ursprüngliche technische Exception einschließlich ihrer
 *   Meldung. Der HTTP-Status wird zusätzlich als unabhängiger Wert übernommen.
 * - Socket-Timeout und der versionsabhängige OkHttp-Call-Timeout werden erkannt.
 *   Eine beliebige InterruptedIOException bedeutet dagegen nicht automatisch Timeout.
 * - Unbekannte Fehler, insbesondere Serialisierungsfehler, bleiben unverändert.
 */
```

## Suspendierende Effects

Projekt: Shared
Pfad: [src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcher.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcher.kt)
Beschreibung/Lernziel: Operation und anschließende Meldung in nachvollziehbarer Reihenfolge ausführen.
Version: AP 8b.2, KDoc- und Kommentarstand auf Basis `31869ef3`; SHA-256: `7aad65b94644bc3744d9b259943bc1e87aa0ad254caa06e12167321bcf6da6aa`.

```kotlin
package de.rogallab.mobile.shared.ui.effects

import androidx.annotation.StringRes
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/**
 * Erzeugt typisierte Effects aus Meldungstexten und übergibt sie an den EffectDelegate.
 * Suspendierende Methoden verwenden die aufrufende Coroutine. Die Methoden mit dem
 * Präfix launch starten im übergebenen Scope und liefern den Job.
 */
class EffectDispatcher<E>(
   private val _scope: CoroutineScope,
   private val _effectDelegate: EffectDelegate<E>,
   private val _stringProvider: IStringProvider,
   private val _errorEffect: (String) -> E,
   private val _tag: String,
   private val _messageEffect: ((String) -> E)? = null,
) {
   /**
    * Prüft, ob die aktuelle Coroutine aktiv ist, und sendet den Effect an den Delegate.
    * Der Aufruf kann bis zur Übergabe an den Channel suspendieren.
    */
   suspend fun emit(effect: E) {
      // Der Versand folgt der Lebensdauer der aufrufenden Coroutine.
      currentCoroutineContext().ensureActive()
      _effectDelegate.emit(effect)
   }

   fun launchEmit(effect: E): Job =
      _scope.launch { emit(effect) }

   /**
    * Sendet einen Fehler-Effect für den bereits aufgelösten Text. Einen übergebenen
    * Throwable protokolliert der Dispatcher, sofern kein Abbruch vorliegt.
    * @throws CancellationException Bei Abbruch der Coroutine oder entsprechender Exception als Argument.
    */
   suspend fun showError(
      message: String,
      throwable: Throwable? = null,
   ) {
      // Eine übergebene CancellationException gehört zum Abbruchpfad.
      if (throwable is CancellationException) throw throwable
      currentCoroutineContext().ensureActive()

      // Meldungen ohne zugehörigen Throwable werden ohne Exception-Log versendet.
      if (throwable != null) Alog.e(_tag, message, throwable)
      emit(_errorEffect(message))
   }

   suspend fun showError(
      @StringRes resId: Int,
      throwable: Throwable? = null,
      vararg args: Any,
   ) {
      // Bei einem Abbruch entfällt bereits das Auflösen der String-Ressource.
      if (throwable is CancellationException) throw throwable
      currentCoroutineContext().ensureActive()
      showError(_stringProvider.getString(resId, *args), throwable)
   }

   fun launchShowError(
      @StringRes resId: Int,
      throwable: Throwable? = null,
      vararg args: Any,
   ): Job = _scope.launch { showError(resId, throwable, *args) }

   fun launchShowError(
      message: String,
      throwable: Throwable? = null,
   ): Job = _scope.launch { showError(message, throwable) }

   /**
    * Erzeugt einen Meldungs-Effect mit der konfigurierten Factory.
    * @throws IllegalStateException Wenn keine Factory für Meldungs-Effects eingerichtet ist.
    */
   suspend fun showMessage(message: String) {
      currentCoroutineContext().ensureActive()
      // Wer nur Fehlermeldungen ausgibt, muss keine Factory für Meldungs-Effects übergeben.
      val create = checkNotNull(_messageEffect) {
         "No message effect factory configured"
      }
      emit(create(message))
   }

   suspend fun showMessage(
      @StringRes resId: Int,
      vararg args: Any,
   ) {
      currentCoroutineContext().ensureActive()
      showMessage(_stringProvider.getString(resId, *args))
   }

   fun launchShowMessage(
      @StringRes resId: Int,
      vararg args: Any,
   ): Job = _scope.launch { showMessage(resId, *args) }

   fun launchShowMessage(message: String): Job =
      _scope.launch { showMessage(message) }
}

/*
 * Didaktik und Lernziele
 *
 * - EffectDispatcher bereitet Meldungen auf; EffectDelegate transportiert sie.
 *   Er verwendet denselben Delegate wie IEffectSource im ViewModel und arbeitet
 *   mit dem CoroutineScope des Aufrufers.
 *
 * - Factory-Funktionen erzeugen die typisierten Effects des jeweiligen Features.
 *   Eine optionale Message-Factory unterstützt Features mit reinen Fehlermeldungen.
 *
 * - showError, showMessage und emit sind suspendierend und bleiben im Kontext
 *   des Aufrufers. Nur launchShowError, launchShowMessage und launchEmit starten
 *   eine neue Coroutine im übergebenen Scope und liefern deren Job zurück.
 *
 * - Zusammengehörige Effects werden innerhalb derselben Coroutine nacheinander
 *   gesendet. Ein abgeschlossener Versand bestätigt noch keine UI-Verarbeitung.
 *
 * - Ressourcen und Formatargumente werden über IStringProvider aufgelöst.
 *   Bereits aufgelöste Texte bleiben unverändert. Nur Fehler mit Throwable
 *   protokolliert der Dispatcher. So kann der Aufrufer auf einen zweiten
 *   Logeintrag verzichten. Cancellation wird vor dem Auflösen des Textes weitergegeben.
 *
 * - Persistente Ladefehler, Validierungsentscheidungen und fachliche Abläufe
 *   bleiben im ViewModel. Der Dispatcher übernimmt keine Zustandsverwaltung.
 *
 * Lernziele:
 *
 * - Aufbereitung, Transport und UI-Verarbeitung von Effects unterscheiden.
 * - Generische Infrastruktur mit typisierten Factory-Funktionen konfigurieren.
 * - Suspendierende Aufrufe von neu gestarteten Coroutines unterscheiden.
 * - Cancellation, Effect-Reihenfolge und Scope-Lebensdauer berücksichtigen.
 */
```

## Animationsdauer ohne REST-Verzögerungen

Projekt: A5_10_PeopleRetrofit

Pfad: [src/main/java/de/rogallab/mobile/AppTiming.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/AppTiming.kt)

Beschreibung/Lernziel: AppTiming bleibt ausschließlich für Navigationstransitionen; ViewModels benötigen keine Timing-Abhängigkeit.

Version: AP 6f.2b.1, abschließende Ergänzung; Basis 0215d168, noch nicht committed. SHA-256: `4abc7838d85a3ae2bbf8437887f1347662ba77f9d687978ca62ee238263a1e41`.

```kotlin
package de.rogallab.mobile

// Configure navigation transitions independently of REST operations.
data class AppTiming(
   val animationDuration: Int = Globals.animationDuration,
)

/*
 * Didaktik und Lernziele
 *
 * AppTiming steuert ausschließlich die Dauer der Navigationstransitionen.
 * REST-Lese- und Schreiboperationen enthalten keine künstlichen Wartezeiten.
 * Tests koordinieren laufende Requests durch kontrollierte Gates.
 */
```

AP 7b.1: Quellkopien und SHA-256 auf die gemeinsamen Shared-Navigationstypen aktualisiert. Die REST-/Room-Verarbeitung bleibt unverändert. Gemeinsame Navigationsquellen und aktueller Prüfstand: [Shared-Navigation](../03_Navigation3/SharedNavigationValidation7b1.md).

AP 7b.2: AppNavigation verwendet SingleNavigationState, SingleNavigator und SingleNavDisplay aus Shared. Die Persistenz- und One-Shot-Read-Abläufe bleiben unverändert. [Aktuelle Prüfungen](../03_Navigation3/SharedNavigationValidation7b2.md).
