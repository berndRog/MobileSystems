# Vollständige Codebeispiele

REST-Referenz aus AP 6f.2b.1; die Navigation ist auf den aktuellen Shared-Stand AP 7b.4 nachgeführt. Diese Kopien sind lesbare Lehrbeispiele; produktiv bleiben die verlinkten Kotlin-Dateien maßgeblich. Jeder Auszug ist eine vollständige Datei einschließlich Imports und Didaktikblock. Laufnachweise: [Validation](Validation.md).

## HTTP-Vertrag

Projekt: A5_10_PeopleRetrofit
Pfad: [src/main/java/de/rogallab/mobile/data/remote/IPersonWebservice.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/remote/IPersonWebservice.kt)
Beschreibung/Lernziel: JSON, Multipart und Response-Verträge unterscheiden.
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `3697cece9de42bc8398bf2b904116057c2f97595a3f1a300d93d25107c760b44`.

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

   // Ruft alle Personen ab.
   @GET("peopleapi/v1/people")
   suspend fun getAll(): List<PersonDto>

   // Fragt nur die Anzahl der gespeicherten Personen ab.
   @GET("peopleapi/v1/people/count")
   suspend fun countAll(): Int

   // @Path setzt die ID in den Platzhalter {id} des Request-Pfads ein.
   // Der erfolgreiche Response-Body wird als PersonDto deserialisiert.
   @GET("peopleapi/v1/people/{id}")
   suspend fun getById(
      @Path("id") id: String,
   ): PersonDto

   // @Body überträgt das DTO als JSON.
   @POST("peopleapi/v1/people")
   suspend fun create(
      @Body person: PersonDto,
   ): PersonDto

   // PUT adressiert eine Person über ihre ID und überträgt das DTO als JSON.
   @PUT("peopleapi/v1/people/{id}")
   suspend fun update(
      @Path("id") id: String,
      @Body person: PersonDto,
   ): PersonDto

   // Der Multipart-Request überträgt die Bilddatei.
   // Die Response enthält die aktualisierte Person mit der
   // Server-URL in imageUrl.
   @Multipart
   @POST("peopleapi/v1/people/{id}/image")
   suspend fun uploadImage(
      @Path("id") id: String,
      @Part file: MultipartBody.Part,
   ): PersonDto

   // Die Bildressource lässt sich separat von der Person löschen.
   @DELETE("peopleapi/v1/people/{id}/image")
   suspend fun deleteImage(
      @Path("id") id: String,
   ): PersonDto

   // DELETE liefert keine Person im Response-Body.
   // Mit Response<Unit> kann das Repository den HTTP-Status prüfen.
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
 * - @GET, @POST, @PUT und @DELETE entsprechen
 *   unmittelbar den HTTP-Methoden der REST-API.
 *   @Path ersetzt einen Platzhalter wie {id} durch den übergebenen Wert.
 *   Die suspend-Funktionen können dadurch aus Coroutines aufgerufen werden,
 *   ohne den aufrufenden Thread während der Netzwerkoperation zu blockieren.
 *
 * - GET liefert JSON. Der kotlinx.serialization-Converter übersetzt
 *   die Antwort automatisch in List<PersonDto>, PersonDto bzw. Int.
 *   Die Retrofit-Schnittstelle arbeitet damit mit Transportobjekten
 *   und nicht mit der Domain-Entität Person.
 *
 * - countAll() ist eine gezielte Abfrage für das Client-Seeding.
 *   Statt zuerst alle Personen zu übertragen und anschließend list.size
 *   auszuwerten, liefert die WebAPI nur die Anzahl der Datensätze.
 *
 * - Create und Update verwenden weiterhin @Body. kotlinx.serialization
 *   serialisiert PersonDto als JSON. PeopleImagesApi ignoriert imageUrl beim
 *   Erzeugen und bewahrt beim Aktualisieren die vorhandene Server-URL.
 *
 * - uploadImage() bildet den einzigen Multipart-Request dieser Schnittstelle.
 *   Das Part-Feld heißt entsprechend dem Serververtrag "file" und enthält nur
 *   Dateiname, Medientyp und Binärdaten des Bildes.
 *
 * - deleteImage() entfernt die Bildressource getrennt von den Personendaten.
 *   Beide Bildoperationen liefern die aktualisierte PersonDto zurück.
 *
 * - DELETE liefert keinen PersonDto zurück. Response<Unit> wird verwendet,
 *   damit das Repository trotzdem den HTTP-Status auswerten
 *   und Fehler erkennen kann.
 *
 * - Die Rolle ähnelt IPersonDao aus A5_01: Beide Schnittstellen kapseln
 *   den Zugang zur Datenquelle. Das DAO beschreibt jedoch lokale
 *   Room-Operationen, während IPersonWebservice den entfernten HTTP-Vertrag
 *   der PeopleImagesApi beschreibt.
 */
```

## Remote-DTO

Projekt: A5_10_PeopleRetrofit
Pfad: [src/main/java/de/rogallab/mobile/data/remote/dtos/PersonDto.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/remote/dtos/PersonDto.kt)
Beschreibung/Lernziel: Serverfelder einschließlich imageUrl erkennen.
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `2687e99f95dbdf35d0f11ec47aa2a3c059c44c99e5a67721dbcf27b1f7e5cd33`.

```kotlin
package de.rogallab.mobile.data.remote.dtos

import kotlinx.serialization.Serializable

// Bildet den JSON-Vertrag der PeopleImagesApi ab.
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
 * - PersonDto bildet den JSON-Vertrag der WebAPI ab und bleibt
 *    in der Data-Schicht.
 * - @Serializable erzeugt die für kotlinx.serialization
 *    benötigte Serialisierung.
 * - Die Domain verwendet weiterhin Person und kennt weder Retrofit noch JSON.
 * - imageUrl ist ein optionaler String in der Antwort. PeopleImagesApi
 *   verwaltet diesen Wert; Create und Update ändern ihn nicht direkt.
 */
```

## Repository-Port

Projekt: A5_10_PeopleRetrofit
Pfad: [src/main/java/de/rogallab/mobile/domain/repositories/IPersonRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/repositories/IPersonRepository.kt)
Beschreibung/Lernziel: Einzelabruf und Schreiben von Listen-Reads trennen.
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `cd9886579c2a9e0b070d365e2c0a727734b645ec83598dcdfb40675bd4da461a`.

```kotlin
package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.Person

/**
 * Definiert das Laden einer Person und fachliche Schreiboperationen.
 * Result.success(null) aus findById bedeutet, dass es zur ID keinen Datensatz
 * gibt. Fehler werden als Result gemeldet. Cancellation wird weitergegeben.
 * IPersonReadModel führt Listenabrufe aus. remove löscht die Person auf dem
 * Server. Der Use Case koordiniert eine mögliche lokale Bildbereinigung.
 */
interface IPersonRepository {
   suspend fun findById(id: String): Result<Person?>

   suspend fun create(person: Person): Result<Unit>
   suspend fun update(person: Person): Result<Unit>
   suspend fun remove(person: Person): Result<Unit>
}
```

## Repository

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt)  
Beschreibung/Lernziel: JSON, Bildabläufe, HTTP 404 und NonCancellable-Kompensation erhalten.  
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `4912e7b2d02098c610493a51309c988d81f97d520b3e49f9aaaea2a078f9d163`.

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

// Koordiniert JSON- und Bild-Requests für einzelne Personen.
class PersonRepository(
   private val _webservice: IPersonWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : IPersonRepository {

   override suspend fun findById(id: String): Result<Person?> =
      resultOf(
         block = {
            try {
               // Ruft die Person über ihre ID ab.
               val person = _webservice.getById(id).toPerson()

               Alog.d(TAG, "findById: $person")
               person
            }
            catch (exception: HttpException) {
               // HTTP 404 bedeutet, dass es zur ID keinen Datensatz gibt.
               // Das Repository meldet in diesem Fall Result.success(null).
               if (exception.code() == 404) null
               else throw exception
            }
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun create(person: Person): Result<Unit> =
      resultOf(
         block = {
            // 1. Eine lokale Datei vorab prüfen.
            //    So scheitert ein ungültiger Pfad vor dem POST.
            val imagePart = person.imagePath
               ?.takeUnless(String::isBlank)
               ?.takeUnless(String::isRemoteImageUrl)
               ?.toImageRequestPart()

            // 2. Die Person über JSON anlegen. Der Server verwaltet imageUrl.
            val created = _webservice
               .create(person.copy(imagePath = null).toPersonDto())
               .toPerson()

            // 3. Der Upload verwendet die ID aus der Antwort
            //    auf den Create-Request.
            val persisted =
               try {
                  if (imagePart == null) created
                  else _webservice
                     .uploadImage(created.id, imagePart)
                     .toPerson()
               }
               catch (throwable: Throwable) {
                  // Scheitert der Upload oder wird er abgebrochen, versucht
                  // das Repository, die zuvor angelegte Person wieder zu löschen.
                  withContext(NonCancellable) { rollbackCreate(created.id) }
                  throw throwable
               }

            Alog.d(TAG, "create: $persisted")
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(
         block = {
            // 1. Die Personendaten über JSON aktualisieren.
            // Der Server behält beim JSON-Update die vorhandene imageUrl.
            val jsonUpdated = _webservice.update(
               id = person.id,
               person = person.copy(imagePath = null).toPersonDto(),
            ).toPerson()

            // 2. Der Bildpfad entscheidet, ob die Bildressource gelöscht,
            // beibehalten oder durch einen Upload ersetzt wird.
            val imagePath = person.imagePath
               ?.takeUnless(String::isBlank)

            val updated = when {

               // Ein fehlender Pfad fordert die Löschung des Serverbilds an.
               imagePath == null ->
                  _webservice.deleteImage(person.id)
                     .toPerson()

               // Bei einer HTTP(S)-URL bleibt das Serverbild unverändert.
               imagePath.isRemoteImageUrl() ->
                  jsonUpdated

               // Eine lokale Datei wird als Ersatzbild hochgeladen.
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

            // Bei Response<Unit> wertet das Repository
            // den HTTP-Status selbst aus.
            val response = _webservice.delete(person.id)

            if (!response.isSuccessful)
               throw HttpException(response)

            Alog.d(TAG, "remove: $person")
         },
         mapException = _networkExceptionMapper::map,
      )

   // POST für die Person und POST für das Bild sind getrennte HTTP-Operationen.
   // Bei einem fehlgeschlagenen Bild-Request versucht das Repository,
   // die neu angelegte Person zu löschen.
   //
   // NonCancellable ermöglicht den Löschversuch
   // auch nach einem Coroutine-Abbruch.
   // Scheitert DELETE, kann der Datensatz auf dem Server verbleiben.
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
 * Die Personenliste wird nach einem expliziten Listen-Read im ViewModel
 * aktualisiert. JSON und Bildübertragung bleiben getrennte HTTP-Operationen.
 * Bei Create läuft der Löschversuch in NonCancellable. Bei Update kann
 * das JSON-Update trotz nachfolgendem Bildfehler bestehen bleiben.
 * HTTP 404 ergibt beim Einzelabruf null. resultOf reicht Cancellation weiter.
 */
```

## ReadModel-Port

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/domain/readmodels/IPersonReadModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/readmodels/IPersonReadModel.kt)  
Beschreibung/Lernziel: Suspendierender One-Shot-Vertrag.  
Version: AP 8b.4b, Kommentarstand auf Basis af234d53. SHA-256: `6cfa95659c3cbae0471139cb55e314ab5a82ecdcf55101107c7b15427996e618`.

```kotlin
package de.rogallab.mobile.domain.readmodels

/**
 * Liefert für jeden Aufruf die Listenprojektion eines neuen REST-Abrufs.
 * Eine leere Liste ist ein gültiger Erfolg. Cancellation wird weitergegeben.
 */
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
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `7275690254208499232040c3f0756027a66f8fb9ef51e0efa5ea1edfbe93654c`.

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
            // Die Liste ist nach Nachname und Vorname sortiert.
            // Groß- und Kleinschreibung bleiben unberücksichtigt.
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
 * Ein Aufruf lädt die Personenliste per GET und liefert ein Result.
 * Remote-DTOs werden direkt auf ListItems projiziert. Das ViewModel hält
 * die geladenen ListItems und entscheidet über einen erneuten Abruf.
 * resultOf reicht Cancellation weiter. Der Mapper klassifiziert Netzwerkfehler.
 */
```

## Mapping-Wege

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/data/mapping/mappings.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/mapping/mappings.kt)  
Beschreibung/Lernziel: DTO direkt auf ListItem, Details über Person abbilden.  
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `a38d47d12933bd2df80135e6a32a7292ec903dd48773be3bf46e70277f6e54a2`.

```kotlin
package de.rogallab.mobile.data.mapping

import de.rogallab.mobile.data.remote.dtos.PersonDto
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.readmodels.PersonListItem

// Überträgt Werte aus der HTTP-Response in die Domain-Entität.
fun PersonDto.toPerson(): Person =
   Person(
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imagePath = imageUrl,
      id = id,
   )

// Vorlage für JSON-Requests. Bilddateien werden über separate
// Endpoints übertragen.
fun Person.toPersonDto(): PersonDto =
   PersonDto(
      id = id,
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imageUrl = imagePath,
   )

// Erzeugt die Listenprojektion direkt aus dem Remote-DTO.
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
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `4d5d4a6efaa3daa8a15ec0924686f9c0765ce84548b90027dd7651942536f988`.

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
 * Read und RetryLoad verwenden dieselbe Leseoperation. CancelRead beendet sie,
 * wenn der Adapter seine aktive Destination verlässt. RequestRemove fordert
 * eine Bestätigung an. Erst ConfirmRemove stößt die Löschung an.
 */
```

## UiState

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/ui/people/list/PeopleUiState.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleUiState.kt)  
Beschreibung/Lernziel: Anzeigezustand hinter einer StateFlow-Ansicht halten.  
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `cdc38a0e7dc1b6a1a5fe7648ad38d4a59df4364e02e44c0ed064461441198565`.

```kotlin
package de.rogallab.mobile.ui.people.list

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.readmodels.PersonListItem

/**
 * Hält Anzeigeprojektionen und Ladestatus für die Liste.
 * Bei einem Ladefehler bleiben die letzten Projektionen erhalten.
 * Der Adapter entscheidet über die Darstellung.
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
 * - Die Liste beobachtet Anzeigeprojektionen statt editierbarer
 *    Domain-Entitäten.
 * - isLoading und loadFailure bestimmen die Darstellung und das Retry-Angebot.
 * - Eine Löschbestätigung ist ein Effect und verändert diesen
 *    State nicht vorzeitig.
 */
```

## Listen-ViewModel und Delete mit anschließendem Read

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt)  
Beschreibung/Lernziel: Jobs, Cancellation, persistente Fehler und Delete-Erfolg getrennt behandeln.  
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `75b66db7b80f9287c86fd585fe9e2e42e70c59633e9cc4401bbcfb08afd267f3`.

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

// Hält die Listenprojektionen im StateFlow und lädt sie
// über einzelne REST-Requests.
class PeopleViewModel(
   private val _readModel: IPersonReadModel,
   private val _personUcDelete: PersonUcDelete,
   private val _stringProvider: IStringProvider,
   private val _effectDelegate: EffectDelegate<PeopleEffect>,
) : ViewModel(), IEffectSource<PeopleEffect> by _effectDelegate {

   // Der Dispatcher erzeugt Meldungs-Effects im Scope des ViewModels.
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
      // Ein neuer Read-Intent auf dem Main Thread bricht
      // den bisherigen Abruf ab.
      _readJob?.cancel()
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }

      // Der Job wird vor dem Start hinterlegt,
      // auch wenn der Abruf sofort endet.
      val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
         try {
            currentCoroutineContext().ensureActive()

            val result = _readModel.selectListItems()
            currentCoroutineContext().ensureActive()
            // getOrThrow leitet auch eine in Result enthaltene
            // CancellationException weiter.
            val items = result.getOrThrow()
            _stateFlow.update { it.copy(listItems = items, loadFailure = null) }
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            val fallback = _stringProvider.getString(R.string.error_people_observe)
            val message = exception.userMessageOr(fallback, _stringProvider)
            Alog.e(TAG, message, exception)
            // Die letzte erfolgreiche Liste bleibt erhalten.
            // Der Ladefehler steht im UiState.
            _stateFlow.update { it.copy(loadFailure = message) }
         }
      }
      _readJob = job
      job.invokeOnCompletion {
         // Der Callback läuft auch bei Abbruch vor dem Start.
         // Die Identität verhindert, dass ein alter Job die Ladeanzeige
         // eines neueren Abrufs beendet.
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

   // Eine Wischgeste fordert zunächst die Löschbestätigung an.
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

   // Die bestätigte Aktion übergibt die ID. Der Use Case lädt
   // die aktuelle Domain-Entität.
   private fun confirmRemove(personId: String) {
      val item = findPerson(personId) ?: return
      viewModelScope.launch {

         try {


            _personUcDelete(item.id).getOrThrow()

            // Die Erfolgsrückmeldung setzt einen weiterhin aktiven
            // Löschvorgang voraus.
            currentCoroutineContext().ensureActive()

            // Nach erfolgreichem DELETE startet ein eigener GET. Ein Fehler
            // dabei ist ein Ladefehler.
            readPeople()

            // Der Effect bestätigt die erfolgreiche Löschung.
            _effects.showMessage(R.string.message_person_removed, item.fullName)
         }

         // Coroutine-Abbrüche werden weitergegeben.
         catch(cancelled: CancellationException) { throw cancelled }

         // Der Fehlerpfad behandelt geworfene Exceptions
         // und fehlgeschlagene Results.
         catch(exception: Exception) {
            if (exception is CancellationException) throw exception
            currentCoroutineContext().ensureActive()

            val fallback = _stringProvider.getString(R.string.error_person_remove)
            val error = exception.userMessageOr(fallback, _stringProvider)
            _effects.showError(error, exception)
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
 * Das ReadModel liefert pro HTTP-Abruf ein Ergebnis.
 * Das ViewModel veröffentlicht daraus einen neuen UiState.
 * Die UI beobachtet den StateFlow und kann den zuletzt geladenen Snapshot auch
 * beim Ersetzen oder Abbrechen eines Requests behalten.
 *
 * Lernziele
 * - Einen One-Shot Read durch einen Intent auslösen und sein Result
 *    in UiState übersetzen.
 * - Abbruch und Job-Identität für überlappende Leseanforderungen kombinieren.
 * - Eine bestätigte Löschung, den folgenden Listenabruf und eine einmalige
 *    Meldung unterscheiden.
 */
```

## Aktivierung und Darstellung

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt)  
Beschreibung/Lernziel: DisposableEffect von gewöhnlicher Recomposition unterscheiden; lokales Scaffold erhalten.  
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `12b33ad4b5c356f9e04c9568a91a620db3481e5d29491238cfb02f18245de913`.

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

// Verbindet den Listen-UiState und die typisierten Effects mit Screen
// und Host-Callbacks.
// AppNavigation hält den gemeinsamen Snackbar-Zustand.
// Der Adapter stellt das Scaffold bereit.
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

   // Der Lifecycle steuert die Collection des UiState.
   // Der Request gehört zum ViewModel.
   val peopleUiState: PeopleUiState
      by viewModel.stateFlow.collectAsStateWithLifecycle()
   val loadFailure = peopleUiState.loadFailure

   // Die aktive Liste sendet Read. Beim Verlassen oder Entfernen aus der
   // Composition sendet sie CancelRead.
   DisposableEffect(viewModel, isActiveDestination) {
      if (isActiveDestination) viewModel.onIntent(PeopleIntent.Read)
      onDispose {
         if (isActiveDestination) viewModel.onIntent(PeopleIntent.CancelRead)
      }
   }

   // EffectHandler sammelt Effects während der Composition.
   // Der Adapter gibt Meldungs- und Navigationsanforderungen
   // an den Host weiter.
   EffectHandler(viewModel.effects) { peopleEffect ->
      when (peopleEffect) {
         is PeopleEffect.ShowMessage -> onMessage(peopleEffect.message)
         is PeopleEffect.ShowError -> onError(peopleEffect.message)
         // Der Host zeigt die Bestätigung an. Nur die Snackbar-Aktion
         // sendet ConfirmRemove zurück.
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
 * Der Adapter sammelt Zustand passend zum Lifecycle und bindet
 * ihn an das Layout. Er übergibt dem Screen Werte und Callbacks.
 * So kann der Screen ohne ViewModel dargestellt werden.
 * AppNavigation koordiniert Snackbar und Navigation über Zielwechsel.
 *
 * Lernziele
 * - State Hoisting an der Schnittstelle zwischen ViewModel,
 *    Adapter und Screen erklären.
 * - Listenaktivierung von Recomposition und abgebrochenem
 *    Predictive Back unterscheiden.
 * - Snackbar-Anforderung und bestätigten Lösch-Intent als getrennte
 *    Ereignisse verfolgen.
 */
```

## Koin-Konfiguration

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/di/appModules.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/di/appModules.kt)  
Beschreibung/Lernziel: Zustandslose Services und isolierte Editor-Sessions verdrahten.  
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `720c5413f9dc917c3d895a99a57ffce4df75c1a7f6f885cfcc5f0fb55344dd5e`.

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

// Teilt zustandslose REST-Dienste und erzeugt eine eigene
// Editor-Session pro ViewModel.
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

   // Diese Factory ersetzt das IImageEdit-Binding aus Shared.
   // Der umschließende Dateispeicher überspringt lokale
   // Löschversuche für HTTP(S)-URLs.
   // Für das Löschen von Serverbildern ist das Repository zuständig.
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
      // Pro Editor genau eine Session auflösen. Das Delegate bearbeitet ihren
      // Entwurf, und beide Use Cases erhalten dieselbe Session für den Commit.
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
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `6112afe963c31c6c85cb22ea6a61b9728ab1a147fd68fcb7a2ab4f9c383c9551`.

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
 * Verwaltet das Formular einer Person sowie Laden, Speichern und Abbrechen.
 * Nimmt Eingaben als PersonIntent entgegen. stateFlow liefert den aktuellen
 * Editorzustand, PersonEffect transportiert einmalige Meldungen
 * und Navigationsanforderungen.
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

   // Der Dispatcher erzeugt Meldungs-Effects im Scope des ViewModels.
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
   // Der Closing-Guard sperrt weitere Aktionen nach einem
   // akzeptierten Abschluss.
   private var _isClosing = false

   // Ein neuer Editor beginnt mit einem leeren Formular.
   // Beim Bearbeiten wird die Person zuerst geladen.
   private val _initialState =
      if (_isNew) PersonUiState(form = PersonForm(), isNew = true)
      else PersonUiState(isNew = false, isLoading = true)

   // Nur das ViewModel schreibt den Zustand. Der Adapter erhält
   // den lesbaren StateFlow.
   private val _stateFlow = MutableStateFlow(_initialState)
   val stateFlow: StateFlow<PersonUiState> = _stateFlow.asStateFlow()

   init {
      if (_isNew) _images.start(emptyList())
      else loadPerson(_personId!!)
   }

   fun onIntent(intent: PersonIntent) {
      // Die Bildbearbeitung allein sperrt Textänderungen nicht.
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

   // isLoading sperrt überlappende Abrufe. Retry verwendet
   // dieselbe Personen-ID.
   private fun loadPerson(id: String) {
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }

      viewModelScope.launch {
         try {


            val person = _repository.findById(id).getOrThrow()
            // Auch nach einer erfolgreichen Antwort kann der Editor
            // inzwischen geschlossen sein.
            currentCoroutineContext().ensureActive()
            if (_isClosing) return@launch
            if (person == null) {
               _stateFlow.update {
                  it.copy(isLoading = false, loadFailure = PersonLoadFailure.NotFound(
                     _stringProvider.getString(R.string.error_person_not_found)))
               }
            } else {
               // Erst der geladene Bildpfad liefert den Ausgangspunkt
               // für Commit und Discard.
               _images.start(listOfNotNull(person.imagePath))
               _stateFlow.update {
                  it.copy(form = person.toPersonForm(), isLoading = false, loadFailure = null)
               }
            }
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            if (_isClosing) return@launch
            val fallback = _stringProvider.getString(R.string.error_person_load)
            val error = exception.userMessageOr(fallback, _stringProvider)
            // Der Ladefehler steht im UiState und wird mit seiner
            // Ursache protokolliert.
            Alog.e(TAG, error, exception)
            _stateFlow.update {
               it.copy(isLoading = false, loadFailure = PersonLoadFailure.Failed(error))
            }
         }
      }
   }

   // Das Formular hält bis zu Save die Rohwerte.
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

   // Die Bildaktionen und ihre Guards laufen wie die übrigen
   // Intents auf dem Main Thread.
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
                  // null lässt den Pfad unverändert. Eine leere Auswahl
                  // entfernt ihn aus dem Formular.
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
         // Ein Kamera-Callback kann nach einer anderen Editoraktion eintreffen.
         // Das Delegate versucht dann, die abgewiesene Datei zu bereinigen.
         viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            _images.rejectCamera(path).onFailure { error ->
               if (error is CancellationException) throw error
               currentCoroutineContext().ensureActive()
               // Shared protokolliert den Fehler des Löschversuchs bereits.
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

      // 1. Einen normalisierten Snapshot anzeigen und vor jedem
      //    Schreibzugriff validieren.
      val form = state.form.normalized()
      _stateFlow.update { it.copy(form = form) }
      val error = _validator.validatePerson(form)
      if (error != null) {
         _effects.launchShowError(error)
         return
      }
      val person: Person = form.toPerson()

      // 2. Den Schreibvorgang reservieren, bevor ein weiterer
      //    Intent ihn starten kann.
      _stateFlow.update { it.copy(isSaving = true) }
      // UNDISPATCHED betritt den try-Block sofort, damit finally das Busy-Flag
      // auch bei Abbruch zurücksetzt.
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
            currentCoroutineContext().ensureActive()

            val result =
               if (_isNew) _personUcCreate(person)
               else _personUcUpdate(person)

            result.getOrThrow()
            currentCoroutineContext().ensureActive()
            _isClosing = true
            // 3. Erst nach erfolgreichem Use Case den Abschluss melden
            //    und den Pop anfordern.
            _effects.showMessage(R.string.message_person_saved, person.fullName)
            _effects.emit(PersonEffect.NavigateBack(BackReason.Save))
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            val fallback = _stringProvider.getString(R.string.error_person_save)
            val error = exception.userMessageOr(fallback, _stringProvider)
            _effects.showError(error, exception)
         }
         finally {
            _stateFlow.update { it.copy(isSaving = false) }
         }
      }
   }

   private fun cancel() {
      if (_stateFlow.value.isSaving || _stateFlow.value.isEditingImages || _isClosing) return
      // Der Closing-Guard sperrt Save sofort, sobald Cancel angenommen wurde.
      _isClosing = true
      viewModelScope.launch {
         try {
            // Die Session verwirft den Bildentwurf,
            // bevor der Editor den Pop anfordert.
            _images.discard().getOrThrow()
            currentCoroutineContext().ensureActive()
            _effects.emit(PersonEffect.NavigateBack(BackReason.Cancel))
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            _isClosing = false
            _effects.showError(SharedR.string.error_image_save, exception)
         }
      }
   }

   companion object { private const val TAG = "<-PersonViewModel" }
}

/*
 * Didaktik und Lernziele
 *
 * Eingaben laufen vom Screen über den Adapter als Intents
 * zum ViewModel. Ein copy bildet den nächsten Formularwert.
 * Der Adapter liest diesen Wert im StateFlow und gibt ihn wieder an den Screen.
 * Das ist der unidirektionale Datenfluss des Editors.
 *
 * Lernziele
 * - Formularwerte, dauerhafte Ladefehler und einmalige Effects unterscheiden.
 * - Einen Einzelabruf im viewModelScope ausführen und Cancellation weitergeben.
 * - Busy-Guards während der Arbeit und den Closing-Guard vor der
 *    Rücknavigation begründen.
 * - Einen validierten Snapshot über einen Use Case speichern
 *    und die Bildsession abschließen.
 */
```

## Detail-Effects und System Back

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt)  
Beschreibung/Lernziel: Fachliches Cancel und Host-Callbacks erhalten.  
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `f758dfdf83610cf98bd3ad5d864532c45cdedf178520cf290a0b75f82dc29f50`.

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
 * Verbindet Editorzustand, Effects und Activity Result Picker mit dem
 * PersonViewModel. Host-Callbacks melden Navigation und Snackbar-Anforderungen.
 * Das Scaffold berücksichtigt Systemleisten und IME.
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

   // Der Adapter sammelt den UiState entsprechend seinem Lifecycle.
   // Die Operationen des ViewModels haben ihre eigene Lebensdauer.
   val personUiState by viewModel.stateFlow.collectAsStateWithLifecycle()

   // Das Formular zeigt die Rohwerte des Editors.
   val person = personUiState.form
   val loadFailure = personUiState.loadFailure

   // EffectHandler sammelt Effects während der Composition.
   // Die Host-Callbacks melden Navigation oder fordern eine Snackbar an.
   // Der lokale SnackbarHost zeigt den gemeinsamen Zustand an.
   EffectHandler(viewModel.effects) { personEffect ->
      when (personEffect) {
         is PersonEffect.ShowMessage -> onMessage(personEffect.message)
         is PersonEffect.ShowError -> onError(personEffect.message)
         is PersonEffect.NavigateBack -> onNavigateBack(personEffect.reason)
      }
   }

   // Der Adapter löst Fehlertexte für diejenigen Kameraoperationen auf,
   // die direkt in der Android-Kamerainteraktion fehlschlagen.
   val imageSaveError =
      stringResource(SharedR.string.error_image_save)

   val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()

   // Die Activity Result Handler bleiben auch während Laden,
   // Fehleranzeige und Speichern Teil der Composition, damit ausstehende
   // Ergebnisse ankommen können.
   GalleryPickerHandlerSingle(
      onImageSelected = { viewModel.onIntent(PersonIntent.GalleryImageSelected(it)) },
   ) { galleryActions ->
      CameraPickerHandler(
         imageFileStorage = imageFileStorage,
         onPhotoStored = { viewModel.onIntent(PersonIntent.CameraImageTaken(it)) },
         onError = { viewModel.onIntent(PersonIntent.ImageFailed(imageSaveError)) },
      ) { cameraActions ->
         // Der Busy-Zustand umfasst Dateivorbereitung und Bildbearbeitung.
         val imageBusy = personUiState.isEditingImages || cameraActions.isBusy
         // System Back sendet Cancel. Der Toolbar-Pfeil sendet
         // bei nutzbarem Formular Save.
         // Während der Bildbearbeitung fängt der Adapter System Back ab.
         // Weitere Guards prüft das ViewModel.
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
                        // Bei nutzbarem Formular fordert
                        // der Toolbar-Pfeil Save an.
                        // Bei Ladefehler kann der Editor stattdessen
                        // über Cancel verlassen werden.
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
               // Während des initialen Ladens erscheint
               // die Fortschrittsanzeige.
               if (personUiState.isLoading) {
                  CircularProgressIndicator(
                     modifier = Modifier.align(Alignment.TopCenter).size(64.dp),
                  )
               }
               // Ein Ladefehler ersetzt das Formular.
               // NotFound bietet das Verlassen an.
               // Failed ermöglicht Retry mit derselben ID und zeigt den Fehler
               // dauerhaft im UiState.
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
               // Der Adapter übergibt die Werte und übersetzt
               // Formulareingaben in Intents.
               else {
                  // PersonScreen erhält die Werte und Callbacks
                  // für die Formularaktionen.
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
                     // Die UI zeigt die aktuelle Bildauswahl.
                     // Die Editor-Session verwaltet die Dateien.
                     imagePath = person.imagePath,
                     // Die deaktivierten Buttons ergänzen
                     // die Guards des ViewModels.
                     imageActionsEnabled = !personUiState.isSaving && !imageBusy,
                     // Der Activity Result Handler öffnet den Galerie-Picker.
                     onSelectPhoto = galleryActions.selectFromGallery,
                     // Der Activity Result Handler startet die Kameraaufnahme.
                     onTakePhoto = cameraActions.takePhoto,
                     // Das Delegate verarbeitet die Abwahl eines Bildes
                     // über das ViewModel.
                     // Es kann temporäre Dateien bereinigen.
                     // Der lokale Speicher überspringt Server-URLs.
                     onRemovePhoto = { viewModel.onIntent(PersonIntent.RemoveImage(null)) },
                     // Save und Cancel werden als Intents an
                     // das ViewModel gemeldet.
                     onSave = { viewModel.onIntent(PersonIntent.Save) },
                     onCancel = { viewModel.onIntent(PersonIntent.Cancel) },
                     modifier = Modifier
                        .fillMaxSize().padding(horizontal = 16.dp)
                        .verticalScroll(rememberScrollState())
                  )
                  // Die Fortschrittsanzeige blockiert Eingaben in das Formular.
                  // Die Picker-Handler außerhalb dieses Inhalts
                  // bleiben komponiert.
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
 * AppNavigation besitzt SnackbarHostState, Controller und dessen
 * CoroutineScope. Der Adapter besitzt das Screen-Scaffold mit TopAppBar
 * und SnackbarHost. Nur der aktive Navigationseintrag komponiert einen Host
 * für den gemeinsamen Zustand. Material 3 koordiniert Systemleisten
 * und den an die Tastatur angepassten Scaffold-Bereich. innerPadding wird
 * einmal angewendet und konsumiert; manuelle Abstandsformeln entfallen.
 * imePadding liegt am Scaffold. Das Formular scrollt innerhalb seines
 * Content-Bereichs. SavingOverlay und Interaktionssperre bleiben erhalten.
 * Gallery- und Camera-Handler bleiben auch bei Loading, LoadFailure und Saving
 * außerhalb der Content-Zweige komponiert.

 * Effects übergeben Meldungen und Navigation an Host-Callbacks.
 * Der Screen rendert Zustand und meldet Aktionen zurück,
 * ohne Snackbar- oder Navigationsverwaltung. Ein Scaffold
 * ist ein Layout-Container und keine Architekturgrenze.
 */
```

## Anwendungsspezifische Verdrahtung

Projekt: A5_10_PeopleRetrofit  
Pfad: [src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt)  
Beschreibung/Lernziel: Navigation und Snackbar über Entries hinweg verbinden, keine REST-Aufgaben im Navigator.  
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `b9b5818d83a9cc53aef7d00272f34886f9e3785900adf52386ca3ef6ca4553b3`.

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

   // Das Listen-ViewModel liegt oberhalb der Entries. Beim Aktivieren der Liste
   // startet der Adapter einen neuen Read.
   val peopleViewModel = koinViewModel<PeopleViewModel>()

   // Der gemeinsame Snackbar-Zustand bleibt beim Wechsel zwischen Liste
   // und Editor erhalten.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(
      snackbarHostState = snackbarHostState,
   )

   LaunchedEffect(navigator) {
      navigator.logStack("initial")
   }

   // Der Provider übersetzt fachliche Keys in UI.
   // Shared verwaltet den Backstack.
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
                     // Die Aktion verwendet die bestätigte ID
                     // auch nach einem Zielwechsel.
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
         // Jeder Editor-Visit erhält sein ViewModel aus dem
         // ViewModelStore seines Entry.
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
               // Der Effect meldet abgeschlossenes Speichern
               // oder akzeptiertes Abbrechen.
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
 * SingleNavigationState besitzt Zustand, SingleNavigator Operationen
 * und Guards. Das Listen-ViewModel lebt oberhalb der Ziele;
 * der Editor gehört seinem Entry. Snackbar-State und Controller-Scope
 * überleben Zielwechsel. Nur der aktive Besuch komponiert einen Host;
 * dessen Timeout startet beim Hostwechsel neu. Eine Löschbestätigung behält
 * Listen-ViewModel und Person-ID. Erst ihre Action sendet ConfirmRemove;
 * Ablauf und Dismiss verändern keine Daten. REST, One-Shot Reads
 * und Serverbilder bleiben in ihren bestehenden Datenports und Use Cases.
 * Der Navigator kennt weder Netzwerk noch Bildsession-Regeln. Toolbar-Save,
 * System-Back-Cancel und Closing-Guards bleiben beim Feature.
 */
```

## Result und Cancellation

Projekt: Shared  
Pfad: [src/main/java/de/rogallab/mobile/shared/domain/utilities/resultOf.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/resultOf.kt)  
Beschreibung/Lernziel: Cancellation weiterreichen, andere Fehler in Result klassifizieren.  
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `f3d7ce78343c980b7399e26fe4c72789cca63eb2011075fd3cb0e0805bac6fd8`.

```kotlin
package de.rogallab.mobile.shared.domain.utilities

import kotlin.coroutines.cancellation.CancellationException

/**
 * Führt [block] suspendierend aus und verpackt den Rückgabewert
 * in Result.success.
 * @param mapException Ordnet Fehler aus [block] vor Result.failure zu.
 *    Wirft der Mapper selbst, wird diese Exception weitergegeben.
 * @param onFinally Läuft beim Verlassen des Aufrufs auch bei Fehler
 *    oder Abbruch. Eine hier geworfene Exception kann das ursprüngliche
 *    Ergebnis ersetzen.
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
   catch (cancelled: CancellationException) { throw cancelled }

   // Nur Exceptions aus block gelangen in diesen catch-Zweig.
   // Der Mapper läuft außerhalb des try-Blocks.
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
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `36b15f032e9f50cf8f650b4740824f4ff4766398c75c11ee80263b6829467907`.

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
    * Klassifiziert [throwable]. Gibt bereits klassifizierte und unbekannte
    * Fehler unverändert zurück.
    * @throws CancellationException Wenn die übergebene Exception
    *    einen Coroutine-Abbruch meldet.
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

   // In OkHttp 5.5.1 erzeugt RealCall.timeoutExit die Exception
   // InterruptedIOException("timeout").
   // OkHttp stellt dafür keinen eigenen öffentlichen Exception-Typ bereit.
   // Darum prüft der Mapper für diese Version die exakte Klasse und Meldung.
   // Bei einem OkHttp-Update den Erzeugungspfad und den zugehörigen
   // Test erneut prüfen.
   // https://github.com/square/okhttp/blob/parent-5.5.1/okhttp/src/commonJvmAndroid/kotlin/okhttp3/internal/connection/RealCall.kt
   private fun Throwable.isOkHttpCallTimeout(): Boolean =
      javaClass == InterruptedIOException::class.java && message == "timeout"
}

/*
 * Didaktik und Lernziele
 *
 * - Der Mapper klassifiziert technische Fehler ohne Android-Context und ohne
 *   String-Ressourcen. Benutzermeldungen werden erst in Shared/UI aufgelöst.
 * - Cancellation ist Kontrollfluss und wird unverändert weitergeworfen.
 * - Bereits klassifizierte NetworkExceptions bleiben dieselben Instanzen;
 *   dieser Zweig steht insbesondere vor der allgemeinen IOException-Behandlung.
 * - cause bewahrt die ursprüngliche technische Exception einschließlich ihrer
 *   Meldung. Der HTTP-Status wird zusätzlich als unabhängiger Wert übernommen.
 * - Socket-Timeout und der versionsabhängige OkHttp-Call-Timeout werden
 *   erkannt. Eine beliebige InterruptedIOException bedeutet dagegen
 *   nicht automatisch Timeout.
 * - Unbekannte Fehler, insbesondere Serialisierungsfehler, bleiben unverändert.
 */
```

## Suspendierende Effects

Projekt: Shared
Pfad: [src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcher.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcher.kt)
Beschreibung/Lernziel: Operation und anschließende Meldung in nachvollziehbarer Reihenfolge ausführen.
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `b9da5a5e76a9fb7ec17aa49d1888e8911e6c592582736eeea9ef624c6f7de8c5`.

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
 * Erzeugt typisierte Effects aus Meldungstexten und übergibt sie an den
 * EffectDelegate. Suspendierende Methoden verwenden die aufrufende Coroutine.
 * Die Methoden mit dem Präfix launch starten im übergebenen
 * Scope und liefern den Job.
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
    * Prüft, ob die aktuelle Coroutine aktiv ist, und sendet den Effect an den
    * Delegate. Der Aufruf kann bis zur Übergabe an den Channel suspendieren.
    */
   suspend fun emit(effect: E) {
      // Der Versand folgt der Lebensdauer der aufrufenden Coroutine.
      currentCoroutineContext().ensureActive()
      _effectDelegate.emit(effect)
   }

   fun launchEmit(effect: E): Job =
      _scope.launch { emit(effect) }

   /**
    * Sendet einen Fehler-Effect für den bereits aufgelösten Text.
    * Einen übergebenen Throwable protokolliert der Dispatcher,
    * sofern kein Abbruch vorliegt.
    * @throws CancellationException Bei Abbruch der Coroutine
    *    oder entsprechender Exception als Argument.
    */
   suspend fun showError(
      message: String,
      throwable: Throwable? = null,
   ) {
      // Eine übergebene CancellationException gehört zum Abbruchpfad.
      if (throwable is CancellationException) throw throwable
      currentCoroutineContext().ensureActive()

      // Meldungen ohne zugehörigen Throwable werden
      // ohne Exception-Log versendet.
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
    * @throws IllegalStateException Wenn keine Factory für Meldungs-Effects
    *    eingerichtet ist.
    */
   suspend fun showMessage(message: String) {
      currentCoroutineContext().ensureActive()
      // Wer nur Fehlermeldungen ausgibt, muss keine Factory
      // für Meldungs-Effects übergeben.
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
 * - Factory-Funktionen erzeugen die typisierten Effects des jeweiligen
 *   Features. Eine optionale Message-Factory unterstützt
 *   Features mit reinen Fehlermeldungen.
 *
 * - showError, showMessage und emit sind suspendierend und bleiben
 *   im Kontext des Aufrufers. Nur launchShowError, launchShowMessage
 *   und launchEmit starten eine neue Coroutine im übergebenen Scope
 *   und liefern deren Job zurück.
 *
 * - Zusammengehörige Effects werden innerhalb derselben Coroutine nacheinander
 *   gesendet. Ein abgeschlossener Versand bestätigt noch keine UI-Verarbeitung.
 *
 * - Ressourcen und Formatargumente werden über IStringProvider aufgelöst.
 *   Bereits aufgelöste Texte bleiben unverändert.
 *   Nur Fehler mit Throwable protokolliert der Dispatcher.
 *   So kann der Aufrufer auf einen zweiten Logeintrag verzichten.
 *   Cancellation wird vor dem Auflösen des Textes weitergegeben.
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

Version: AP 8b.4, Kommentarstand auf Basis af234d53. SHA-256: `d0deadcb23d7c61dc4bd4928bbe5af435c6afafb1bbe43cd59aedf2b750a8ade`.

```kotlin
package de.rogallab.mobile

// Die Animationsdauer gilt unabhängig von der Laufzeit der REST-Requests.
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
