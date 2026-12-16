# Vollständige Codebeispiele

Stand: AP 11.9k. Jeder Abschnitt enthält eine vollständige Datei mit Imports und Kommentaren. Maßgeblich bleiben die verlinkten Quellen. Testergebnisse stehen in [Validation](Validation.md).

## Vertrag für Personen

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/data/remote/IPersonWebservice.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/remote/IPersonWebservice.kt)
- Lernziel: REST-Endpunkte als suspend-Funktionen beschreiben.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `181db38cd4e106f61205670d3f113155fe0ac73002346052ea7976906c0f9a87`.

```kotlin
package de.rogallab.mobile.data.remote

import de.rogallab.mobile.data.remote.dtos.PersonDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface IPersonWebservice {

   // Der Server liefert die Liste sortiert.
   @GET("peopleapi/v1/people")
   suspend fun getAll(): List<PersonDto>

   // Das Seeding braucht nur die Anzahl und nicht alle Personen.
   @GET("peopleapi/v1/people/count")
   suspend fun countAll(): Int

   // @Path setzt die ID in den Platzhalter {id} ein.
   @GET("peopleapi/v1/people/{id}")
   suspend fun getById(
      @Path("id") id: String,
   ): PersonDto

   // @Body überträgt das DTO als JSON.
   @POST("peopleapi/v1/people")
   suspend fun create(
      @Body person: PersonDto,
   ): PersonDto

   // PUT ersetzt alle Werte der Person.
   @PUT("peopleapi/v1/people/{id}")
   suspend fun update(
      @Path("id") id: String,
      @Body person: PersonDto,
   ): PersonDto

   // DELETE liefert keinen Inhalt. Response<Unit> wirft bei einem
   // HTTP-Fehler keine Exception. Das Repository prüft deshalb den Status.
   @DELETE("peopleapi/v1/people/{id}")
   suspend fun delete(
      @Path("id") id: String,
   ): Response<Unit>
}

/*
 * Didaktik
 * Das Interface beschreibt den Vertrag mit der PeopleApi. Die Annotationen
 * nennen Methode und Pfad. Retrofit erzeugt daraus die Implementierung, so wie
 * Room aus einem DAO.
 *
 * Jeder Aufruf ist eine suspend-Funktion. Die Coroutine wartet auf die Antwort,
 * ohne den Thread zu blockieren. JSON und DTO wandelt der Converter um.
 *
 * PUT ersetzt die ganze Person. Auch ein unverändertes Bild gehört deshalb in
 * den Request. Fehlt imageUrl, hat die Person danach kein Bild mehr.
 *
 * Lernziele
 * - Sie können einen REST-Endpunkt als Funktion mit Retrofit beschreiben.
 * - Sie können Path, Body und Response unterscheiden.
 * - Sie können DAO und Webservice vergleichen.
 */
```

## Vertrag für Bilder

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/data/remote/IImageWebservice.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/remote/IImageWebservice.kt)
- Lernziel: Eine Datei als Multipart hochladen.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `1b8592a34eda1017dfaa7a9315e630a553ff77155f016f2109600380ec677c13`.

```kotlin
package de.rogallab.mobile.data.remote

import de.rogallab.mobile.data.remote.dtos.ImageUrlDto
import okhttp3.MultipartBody
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface IImageWebservice {
   // Der Upload kennt keine Person. Die Antwort enthält nur die URL.
   // Erst ein späterer Person-Request verweist auf das Bild.
   @Multipart
   @POST("peopleapi/v1/images")
   suspend fun upload(
      @Part file: MultipartBody.Part,
   ): ImageUrlDto
}

/*
 * Didaktik
 * Ein Bild ist eine Datei und passt nicht gut in JSON. Multipart überträgt die
 * Datei unverändert. Der Name "file" ist Teil des Vertrags mit der API.
 *
 * Bild und Person sind zwei getrennte Ressourcen mit eigenen Adressen. Darum
 * gibt es auch zwei Interfaces.
 *
 * Lernziele
 * - Sie können eine Datei mit Retrofit als Multipart hochladen.
 */
```

## JSON einer Person

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/data/remote/dtos/PersonDto.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/remote/dtos/PersonDto.kt)
- Lernziel: Das JSON der API von der Domain trennen.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `280448b810a43dd6984650c04b7e1fa2036ad7a9c3f55916fc3b1a48d503d231`.

```kotlin
package de.rogallab.mobile.data.remote.dtos

import kotlinx.serialization.Serializable

// Bildet den JSON-Vertrag der PeopleApi ab.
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
 * Didaktik
 * PersonDto beschreibt das JSON der PeopleApi. @Serializable erzeugt beim
 * Kompilieren den Code für die Umwandlung. Das DTO bleibt in der Data-Schicht.
 * Die Domain kennt weder JSON noch Retrofit.
 *
 * Json aus Shared lässt null-Werte weg. Ein fehlendes imageUrl bedeutet für die
 * API: Diese Person hat kein Bild.
 *
 * Lernziele
 * - Sie können ein DTO mit kotlinx.serialization beschreiben.
 * - Sie können ein DTO von einer Entity der Domain unterscheiden.
 */
```

## JSON nach dem Upload

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/data/remote/dtos/ImageUrlDto.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/remote/dtos/ImageUrlDto.kt)
- Lernziel: Die Antwort der API auf einen Upload lesen.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `7c8a1a3b0de88033516677304fc081105db2293f9579f2d247038fe677e9de93`.

```kotlin
package de.rogallab.mobile.data.remote.dtos

import kotlinx.serialization.Serializable

// Die API liefert die absolute URL des hochgeladenen Bildes.
@Serializable
data class ImageUrlDto(
   val imageUrl: String,
)
```

## Datei als Multipart-Teil

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/data/remote/ImageRequestPart.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/remote/ImageRequestPart.kt)
- Lernziel: Aus einem Dateipfad einen Teil des Requests erzeugen.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `b586aa6ad673f697cecaeceb1ac180e963ea8c23a01905ee7151059ff67cb5c3`.

```kotlin
package de.rogallab.mobile.data.remote

import java.io.File
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody

internal fun String.toImageRequestPart(): MultipartBody.Part {

   val file = File(this)
   require(file.isFile) {
      "The selected image file does not exist: $this"
   }

   // Andere Formate lehnt die API mit HTTP 400 ab.
   val contentType = when (file.extension.lowercase()) {
      "jpg", "jpeg" -> "image/jpeg"
      "png" -> "image/png"
      "webp" -> "image/webp"
      else -> "application/octet-stream"
   }.toMediaType()

   return MultipartBody.Part.createFormData(
      "file",
      file.name,
      file.asRequestBody(contentType),
   )
}

/*
 * Didaktik
 * Die Funktion macht aus einem Dateipfad einen Teil eines Multipart-Requests.
 * Name und Medientyp gehören zum Vertrag mit der API. Die Datei selbst liest
 * OkHttp erst beim Senden. Sie liegt deshalb nicht vollständig im Speicher.
 *
 * Lernziele
 * - Sie können aus einer Datei einen MultipartBody.Part erzeugen.
 */
```

## Interface des Person-Repository

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/domain/repositories/IPersonRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/repositories/IPersonRepository.kt)
- Lernziel: Den Vertrag für Result und Cancellation lesen.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `5a7de14f6f8c1bd1bcafeb0d573fe44d082cff1e2e081aee4853238762fdbfd7`.

```kotlin
package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.Person

// Erwartbare Fehler liefert das Repository als Result.failure. Eine
// CancellationException wirft es weiter.
interface IPersonRepository {
   // Success mit null bedeutet: Der Server kennt diese ID nicht (HTTP 404).
   suspend fun findById(id: String): Result<Person?>
   suspend fun create(person: Person): Result<Unit>
   suspend fun update(person: Person): Result<Unit>
   suspend fun remove(id: String): Result<Unit>
}
```

## Person-Repository

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt)
- Lernziel: HTTP-Fehler in ein Result umwandeln und HTTP 404 deuten.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `ea18b4bd35ea617a281e41619be3538de9bc85c2c23261be1e3d9301a089e18b`.

```kotlin
package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.resultOf
import retrofit2.HttpException

// Jede Operation sendet genau einen Request.
class PersonRepository(
   private val _webservice: IPersonWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : IPersonRepository {

   override suspend fun findById(id: String): Result<Person?> =
      resultOf(
         block = {
            try {
               val person = _webservice.getById(id).toPerson()
               Alog.d(TAG, "findById: $person")
               person
            }
            catch (exception: HttpException) {
               // HTTP 404 bedeutet: Der Server kennt diese ID nicht. Das ist
               // hier kein Fehler.
               if (exception.code() == 404) null
               else throw exception
            }
         },
         mapException = _networkExceptionMapper::map,
      )

   // imagePath enthält bereits die URL des Servers oder null.
   // Der Use Case hat ein lokales Bild vorher hochgeladen.
   override suspend fun create(person: Person): Result<Unit> =
      resultOf(
         block = {
            _webservice.create(person.toPersonDto())
            Alog.d(TAG, "create: $person")
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(
         block = {
            _webservice.update(
               id = person.id,
               person = person.toPersonDto(),
            )
            Alog.d(TAG, "update: $person")
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun remove(id: String): Result<Unit> =
      resultOf(
         block = {
            // Response<Unit> wirft bei einem HTTP-Fehler keine Exception.
            val response = _webservice.delete(id)
            if (!response.isSuccessful)
               throw HttpException(response)
            Alog.d(TAG, "remove: $id")
         },
         mapException = _networkExceptionMapper::map,
      )

   companion object {
      private const val TAG = "<-PersonRepository"
   }
}

/*
 * Didaktik
 * Das Repository ist die Grenze zwischen Domain und HTTP. Nach außen arbeitet
 * es mit Person, nach innen mit PersonDto. ViewModels kennen dadurch weder
 * Pfade noch Statuscodes.
 *
 * An dieser Grenze wird aus einer Exception ein Result. resultOf übernimmt die
 * Umwandlung. Der NetworkExceptionMapper ordnet technische Fehler ein, zum
 * Beispiel Timeout oder HTTP 500. Die UI kann dazu passende Texte zeigen.
 *
 * Nicht jeder HTTP-Fehler ist ein Fehler der App. HTTP 404 beim Laden heißt nur,
 * dass es die Person nicht gibt. Das Repository meldet dafür success mit null,
 * so wie das Repository in A5_01.
 *
 * Lernziele
 * - Sie können Fehler an der Grenze zu HTTP in ein Result umwandeln.
 * - Sie können HTTP-Status fachlich deuten.
 * - Sie können die Repositories von A5_01 und A5_10 vergleichen.
 */
```

## Interface des Bild-Repository

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/domain/repositories/IImageRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/repositories/IImageRepository.kt)
- Lernziel: Den Upload ohne Retrofit-Typen beschreiben.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `332cec1e420fc842f7e023de57ebb41dbf7c6f0bcc4039c266a2712124e786a3`.

```kotlin
package de.rogallab.mobile.domain.repositories

// Erwartbare Fehler liefert das Repository als Result.failure. Eine
// CancellationException wirft es weiter.
interface IImageRepository {
   // Success enthält die absolute URL des Bildes auf dem Server.
   suspend fun upload(imagePath: String): Result<String>
}
```

## Bild-Repository

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/data/repositories/ImageRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/repositories/ImageRepository.kt)
- Lernziel: Den Upload vor der Domain verbergen.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `3f67bba523a7c9332fa0bd86a9ed8e1f3ef20ae94ed78a89888b4a93d3640d14`.

```kotlin
package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.remote.IImageWebservice
import de.rogallab.mobile.data.remote.toImageRequestPart
import de.rogallab.mobile.domain.repositories.IImageRepository
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.resultOf

class ImageRepository(
   private val _webservice: IImageWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : IImageRepository {

   override suspend fun upload(imagePath: String): Result<String> =
      resultOf(
         block = {
            // Eine fehlende Datei scheitert schon vor dem Request.
            val imageUrl = _webservice.upload(imagePath.toImageRequestPart()).imageUrl
            Alog.d(TAG, "upload: $imageUrl")
            imageUrl
         },
         mapException = _networkExceptionMapper::map,
      )

   companion object {
      private const val TAG = "<-ImageRepository"
   }
}

/*
 * Didaktik
 * Das Repository verbirgt den Upload vor der Domain. Nach außen nimmt es einen
 * Dateipfad und liefert eine URL. Multipart und Retrofit bleiben im Inneren.
 *
 * Bilder haben ein eigenes Repository, weil die API sie als eigene Ressource
 * führt. Ein Upload gehört noch zu keiner Person.
 *
 * Lernziele
 * - Sie können einen Upload hinter einem Interface der Domain verbergen.
 */
```

## Use Case zum Speichern

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/domain/usecases/PersonUcSave.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcSave.kt)
- Lernziel: Zwei Requests in fester Reihenfolge koordinieren.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `06137849ba30a2abf4d09e2b487ea4e2b7b09d0c9b60585b75d29541745297cd`.

```kotlin
package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IImageRepository
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog

class PersonUcSave(
   private val _personRepository: IPersonRepository,
   private val _imageRepository: IImageRepository,
   private val _imageFileStorage: IImageFileStorage,
) {
   suspend operator fun invoke(
      person: Person,
      isNew: Boolean,
   ): Result<Unit> {
      val localImagePath = person.imagePath?.takeIf { it.isLocalImagePath() }

      // 1. Ein lokales Bild zuerst hochladen. Scheitert der Upload,
      //    folgt kein Person-Request.
      // 2. Eine URL des Servers oder null bleibt unverändert.
      val imageUrl =
         if (localImagePath == null) person.imagePath
         else _imageRepository.upload(localImagePath)
            .getOrElse { return Result.failure(it) }

      // 3. Die Person mit der endgültigen Referenz speichern.
      val savedPerson = person.copy(imagePath = imageUrl)
      val result =
         if (isNew) _personRepository.create(savedPerson)
         else _personRepository.update(savedPerson)

      // 4. Erst nach Erfolg die lokale Datei löschen. Scheitert der
      //    Person-Request, bleibt sie für einen neuen Versuch erhalten.
      //    Ein Fehler beim Löschen ändert das Ergebnis nicht.
      result.onSuccess {
         if (localImagePath != null) {
            _imageFileStorage.deleteImageFromAppStorage(localImagePath)
               .onFailure { Alog.e(TAG, "delete local image: ${it.message}") }
         }
      }
      return result
   }

   companion object {
      private const val TAG = "<-PersonUcSave"
   }
}

/*
 * Didaktik
 * A5_01 speichert ohne Use Case. Room schreibt eine Person in einem Write.
 * Bei REST besteht Speichern aus zwei Requests in fester Reihenfolge. Erst
 * lädt der Client das Bild hoch. Dann speichert er die Person mit der URL.
 * PersonUcSave hält diese Reihenfolge an einer Stelle fest. Editor und
 * Seeding verwenden denselben Ablauf.
 *
 * Repositories liefern Fehler als Result.failure und werfen Cancellation
 * weiter. Der Use Case braucht deshalb kein try und kein catch.
 *
 * Scheitert der Person-Request nach dem Upload, bleibt ein unverknüpftes
 * Bild auf dem Server. Ein neuer Versuch lädt das Bild erneut hoch. Das
 * überzählige Serverbild nimmt das Projekt bewusst in Kauf.
 *
 * Lernziele
 * - Sie können begründen, wann ein Use Case mehrere Requests koordiniert.
 * - Sie können Upload und Person-Request in der richtigen Reihenfolge
 *   verbinden.
 */
```

## Lokaler Pfad oder URL

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/domain/usecases/ImagePathExtensions.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/usecases/ImagePathExtensions.kt)
- Lernziel: Eine Regel an einer Stelle ausdrücken.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `d3f2dddeacaa5377ea2b044036a1aa8c5cbcc25406de8964f5774ac160b971fd`.

```kotlin
package de.rogallab.mobile.domain.usecases

// Jeder Wert ohne http:// oder https:// gilt als lokaler Pfad. Ob die Datei
// existiert, prüft erst der Upload.
internal fun String?.isLocalImagePath(): Boolean =
   !isNullOrBlank() &&
      !startsWith("http://", ignoreCase = true) &&
      !startsWith("https://", ignoreCase = true)

/*
 * Didaktik
 * Das Formular kennt nur einen Bildpfad. Er bezeichnet eine neue lokale Datei
 * oder ein Bild auf dem Server. Diese Funktion unterscheidet beide Fälle an
 * einer einzigen Stelle. Nur lokale Dateien müssen hochgeladen werden.
 *
 * Lernziele
 * - Sie können eine Regel mit mehreren Aufrufern an einer Stelle ausdrücken.
 */
```

## Interface des ReadModel

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/domain/readmodels/IPersonReadModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/readmodels/IPersonReadModel.kt)
- Lernziel: Einen einmaligen Abruf beschreiben.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `b7751db0ae854bf754ad24040819858664e4695af3c12ad711301c9928a2f926`.

```kotlin
package de.rogallab.mobile.domain.readmodels

interface IPersonReadModel {
   // Jeder Aufruf fragt den Server genau einmal.
   suspend fun selectListItems(): Result<List<PersonListItem>>
}

/*
 * Didaktik
 * Das Interface gehört zur Domain, die Implementierung zu Retrofit. Das
 * PeopleViewModel kennt nur das Interface. Im Test ersetzt ein Fake den Server.
 *
 * Der Rückgabetyp zeigt den Unterschied zu A5_01. Dort liefert ein Flow immer
 * neue Listen. Hier liefert eine suspend-Funktion genau ein Ergebnis.
 *
 * Lernziele
 * - Sie können die Aufgaben von ReadModel und Repository trennen.
 * - Sie können Flow und suspend-Funktion nach der Datenquelle auswählen.
 */
```

## ReadModel

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt)
- Lernziel: Ein GET direkt auf PersonListItem abbilden.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `2c268a2f34fb456292b0a29b3970e41551035809a7a4d07815a9a9103de799b2`.

```kotlin
package de.rogallab.mobile.data.readmodels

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
            // Der Server liefert die Liste bereits sortiert.
            _webservice.getAll()
               .map { it.toPersonListItem() }
         },
         mapException = _networkExceptionMapper::map,
      )
}

/*
 * Didaktik
 * Lesen und Schreiben sind hier getrennt. Das Repository lädt und schreibt
 * einzelne Personen. Das ReadModel lädt die ganze Liste. Beide verwenden
 * denselben Webservice.
 *
 * In A5_01 liefert das ReadModel einen Flow. Room meldet damit jede Änderung.
 * HTTP kennt nur Anfrage und Antwort. Ein Aufruf liefert deshalb genau eine
 * Liste. Wann die App neu lädt, entscheidet das ViewModel.
 *
 * Die Liste verwendet PersonListItem. Das Mapping führt direkt vom DTO dorthin,
 * ohne Umweg über Person.
 *
 * Lernziele
 * - Sie können eine suspend-Funktion für einen einmaligen Abruf schreiben.
 * - Sie können den Unterschied zu einem Flow aus Room erklären.
 */
```

## Mapping

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/data/mapping/mappings.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/mapping/mappings.kt)
- Lernziel: Modelle der Schichten ineinander umwandeln.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `c258b2a876750c8a6cd5bac2e1c3086aa5ac046e6a60b240837835580ae4eb07`.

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
 * Didaktik
 * Jede Schicht verwendet ihr eigenes Modell. PersonDto passt zum JSON der API,
 * Person zur Domain und PersonListItem zur Liste. Ändert die API ein Feld,
 * betrifft das zuerst nur das DTO und dieses Mapping.
 *
 * Im JSON heißt das Feld imageUrl, in der Domain imagePath. imagePath enthält
 * eine URL des Servers oder den Pfad einer neuen lokalen Datei. Das Mapping
 * kopiert nur den Wert. PersonUcSave ersetzt einen lokalen Pfad vorher durch
 * die URL.
 *
 * Lernziele
 * - Sie können Daten zwischen den Schichten mit Extension Functions abbilden.
 * - Sie können den Nutzen getrennter Modelle begründen.
 */
```

## Intents der Liste

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/ui/people/list/PeopleIntent.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleIntent.kt)
- Lernziel: Laden, Wiederholen und fachliche Aktionen unterscheiden.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `0bde3f86cfeea60e542fa313df1c85deb47f8c418eafb2c06b8aec5dd08e9c6c`.

```kotlin
package de.rogallab.mobile.ui.people.list

sealed interface PeopleIntent {
   // Der Adapter sendet Read, sobald die Liste aktiv wird.
   data object Read : PeopleIntent
   data object Create : PeopleIntent
   data class Detail(val personId: String) : PeopleIntent

   // RequestRemove fragt nur nach. Erst ConfirmRemove löscht die Person.
   data class RequestRemove(val personId: String) : PeopleIntent

   data class ConfirmRemove(val personId: String) : PeopleIntent
   data object RetryLoad : PeopleIntent
}
```

## UiState der Liste

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/ui/people/list/PeopleUiState.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleUiState.kt)
- Lernziel: Liste, Ladeanzeige und Ladefehler in einem Zustand halten.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `1ea3f4dddfe0db1c81d3c2ecbeb6fb35b8860a3c42b763fd4bba6af8d357a762`.

```kotlin
package de.rogallab.mobile.ui.people.list

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.readmodels.PersonListItem

@Immutable
data class PeopleUiState(
   val isLoading: Boolean = false,
   val listItems: List<PersonListItem> = emptyList(),
   val loadFailure: String? = null,
)

/*
 * Didaktik
 * Der UiState enthält alles, was der Screen dauerhaft zeigt. Dazu gehören
 * Liste, Ladeanzeige und Ladefehler. Nach einer Drehung des Geräts zeigt
 * Compose dieselben Werte erneut.
 *
 * Eine Rückfrage oder eine Meldung erscheint dagegen nur einmal. Im UiState
 * würde sie nach der Drehung noch einmal erscheinen. Sie ist deshalb ein
 * Effect.
 *
 * Die Liste enthält PersonListItems und keine Entities. Der Screen erhält nur
 * die Werte, die er anzeigt.
 *
 * Lernziele
 * - Sie können zwischen UiState und Effect wählen.
 */
```

## ViewModel der Liste

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt)
- Lernziel: Über das Neuladen entscheiden und Fehler behandeln.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `cf82a187e593821472f6762aa8a2141c5a8ec518c0f59d1f5f30fb52f5498d27`.

```kotlin
package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.shared.ui.network.userMessageOr
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PeopleViewModel(
   private val readModel: IPersonReadModel,
   private val repository: IPersonRepository,
   private val strings: IStringProvider,
   effectDelegate: EffectDelegate<PeopleEffect>,
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<PeopleEffect> by effectDelegate {
   private val effectsOut = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = strings,
      _errorEffect = { PeopleEffect.ShowError(it) },
      _messageEffect = { PeopleEffect.ShowMessage(it) },
      _tag = "<-PeopleViewModel",
   )
   private val state = MutableStateFlow(PeopleUiState())
   val stateFlow = state.asStateFlow()
   private var readJob: Job? = null

   fun onIntent(intent: PeopleIntent) {
      Alog.d("<-PeopleViewModel", "intent: $intent")
      when (intent) {
         PeopleIntent.Read -> readPeople()
         PeopleIntent.RetryLoad -> if (state.value.loadFailure != null) readPeople()
         PeopleIntent.Create -> effectsOut.launchEmit(PeopleEffect.NavigateTo(null))
         is PeopleIntent.Detail -> effectsOut.launchEmit(PeopleEffect.NavigateTo(intent.personId))
         is PeopleIntent.RequestRemove -> requestRemove(intent.personId)
         is PeopleIntent.ConfirmRemove -> confirmRemove(intent.personId)
      }
   }

   private fun readPeople() {
      // Ein neuer Abruf ersetzt den laufenden. Der abgebrochene Abruf
      // ändert den UiState nicht mehr.
      readJob?.cancel()
      state.update { it.copy(isLoading = true, loadFailure = null) }
      readJob = viewModelScope.launch {
         readModel.selectListItems().onSuccess { items ->
            state.update { it.copy(listItems = items, isLoading = false) }
         }.onFailure { throwable ->
            Alog.e("<-PeopleViewModel", "Failed to read people", throwable)
            val fallback = strings.getString(R.string.error_people_observe)
            val message = throwable.userMessageOr(fallback, strings)
            // Die bisherige Liste bleibt im UiState.
            state.update { it.copy(loadFailure = message, isLoading = false) }
         }
      }
   }

   private fun requestRemove(id: String) {
      val item = findPerson(id) ?: return
      effectsOut.launchEmit(
         PeopleEffect.ConfirmRemove(
            message = strings.getString(R.string.message_person_remove_confirm, item.fullName),
            actionLabel = strings.getString(R.string.action_confirm),
            personId = item.id,
         ),
      )
   }

   private fun confirmRemove(id: String) {
      val item = findPerson(id) ?: return
      viewModelScope.launch {
         repository.remove(id)
            .onSuccess {
               // Nach dem DELETE lädt die Liste neu. Scheitert nur das
               // Neuladen, ist das ein Ladefehler und kein Löschfehler.
               readPeople()
               effectsOut.showMessage(R.string.message_person_removed, item.fullName)
            }
            .onFailure {
               val fallback = strings.getString(R.string.error_person_remove)
               effectsOut.showError(it.userMessageOr(fallback, strings), it)
            }
      }
   }
   // Die Liste kann sich seit der Geste geändert haben.
   private fun findPerson(id: String): PersonListItem? {
      val item = state.value.listItems.find { it.id == id }
      if (item == null) effectsOut.launchShowMessage(R.string.error_person_not_found)
      return item
   }
}

/*
 * Didaktik
 * REST liefert keine Änderungen von selbst. Jeder Read ruft die Liste einmal
 * vom Server ab. Der Adapter sendet Read, sobald die Liste aktiv wird. Nach
 * einem Delete lädt das ViewModel die Liste selbst neu.
 *
 * Deshalb entfernt confirmRemove die Person nicht selbst aus dem UiState. Der
 * Server bleibt damit die einzige maßgebliche Datenquelle.
 *
 * Löschen braucht zwei Intents. RequestRemove fragt über einen Effect nach.
 * Erst ConfirmRemove löscht. Dazwischen entscheidet der Nutzer in der
 * Snackbar.
 *
 * Ein Lesefehler bleibt im UiState sichtbar. Die bisherige Liste bleibt
 * erhalten. Retry startet einen neuen Abruf.
 *
 * Lernziele
 * - Sie können einen One-Shot Read mit einem UiState verbinden.
 * - Sie können begründen, wann die Liste neu geladen wird.
 * - Sie können eine Rückfrage vor dem Löschen umsetzen.
 */
```

## Adapter der Liste

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt)
- Lernziel: Beim Aktivieren laden und die alte Liste sichtbar halten.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `f5c1ae4a45b6ae8901d35621c7488ddb89bee0467ca74677eb3ad25ab2ec89cf`.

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
import androidx.compose.runtime.LaunchedEffect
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
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Der Adapter sammelt den UiState nur, solange die App sichtbar ist.
   val peopleUiState: PeopleUiState
      by viewModel.stateFlow.collectAsStateWithLifecycle()
   val loadFailure = peopleUiState.loadFailure

   // REST liefert keine Änderungen von selbst. Die Liste lädt neu, sobald
   // sie aktiv wird, auch nach der Rückkehr aus dem Editor.
   LaunchedEffect(viewModel, isActiveDestination) {
      if (isActiveDestination) viewModel.onIntent(PeopleIntent.Read)
   }

   // AppNavigation hält Snackbar und Navigator. Deshalb gibt der Adapter die
   // Effects über Callbacks weiter.
   EffectHandler(viewModel.effects) { peopleEffect ->
      when (peopleEffect) {
         is PeopleEffect.ShowMessage -> onMessage(peopleEffect.message)
         is PeopleEffect.ShowError -> onError(peopleEffect.message)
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
      // consumeWindowInsets verhindert, dass der Inhalt die Insets ein
      // zweites Mal einrechnet.
      val contentModifier = Modifier.fillMaxSize()
         .padding(innerPadding).consumeWindowInsets(innerPadding)
      // Die große Ladeanzeige erscheint nur bei leerer Liste. Sonst bleibt die
      // Liste beim Neuladen stehen und behält ihre Scrollposition.
      if (peopleUiState.isLoading && peopleUiState.listItems.isEmpty()) {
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
 * Didaktik
 * Der Adapter verbindet PeopleViewModel und PeopleScreen. Er sammelt den
 * UiState und wählt zwischen Ladeanzeige, Fehlertext und Liste. Aktionen des
 * Screens gibt er als Intents weiter.
 *
 * Der UiState wird nur gesammelt, solange die App sichtbar ist. Das spart
 * Arbeit im Hintergrund. Eine REST-Liste aktualisiert sich nicht von selbst.
 * Deshalb sendet der Adapter Read, sobald die Liste aktiv wird.
 *
 * Das Scaffold ordnet TopAppBar, FAB und Snackbar an. Es hält die Abstände
 * zwischen ihnen selbst ein. Der Adapter gibt nur das innerPadding an den
 * Inhalt weiter.
 *
 * Lernziele
 * - Sie können UiState, Effects und Scaffold in einem Adapter verbinden.
 * - Sie können erklären, wozu collectAsStateWithLifecycle dient.
 */
```

## ViewModel des Editors

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt)
- Lernziel: Den Use Case aufrufen und das Ergebnis verarbeiten.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `64c2a4b492c633cb94e25b41b548a8063f1441108177114d2c4c1dc60c646cb5`.

```kotlin
package de.rogallab.mobile.ui.people.create_detail

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.usecases.PersonUcSave
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.shared.ui.network.userMessageOr
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import de.rogallab.mobile.shared.R as SharedR

class PersonViewModel(
   personId: String?,
   private val repository: IPersonRepository,
   private val personUcSave: PersonUcSave,
   private val storage: IImageFileStorage,
   private val strings: IStringProvider,
   private val validator: PersonValidator,
   effectDelegate: EffectDelegate<PersonEffect>,
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<PersonEffect> by effectDelegate {

   private val id = personId?.toNullableInput()

   private val effectsOut = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = strings,
      _errorEffect = { PersonEffect.ShowError(it) },
      _tag = "<-PersonViewModel",
   )

   // Ohne id legt der Editor eine neue Person an (Create).
   // Mit id ändert er eine vorhandene Person (Update).
   private val state = MutableStateFlow(
      PersonUiState(
         form = if (id == null) PersonForm() else PersonForm(id = id),
         isNew = id == null,
      ),
   )
   val stateFlow = state.asStateFlow()

   // Der Entry bleibt bis zum Ende der Exit-Animation bestehen.
   // Der Guard sperrt in dieser Zeit weitere Intents.
   private var isFinished = false

   init {
      // Nur beim Update lädt der Editor zuerst die Person vom Server.
      if (id != null) load(id)
   }

   // onIntent ist der einzige Eingang für Aktionen der UI.
   // Jeder erlaubte Intent führt zu einer privaten Funktion oder Änderung.
   fun onIntent(intent: PersonIntent) {
      val current = state.value
      if (isFinished || !allows(intent, current)) return
      when (intent) {
         is PersonIntent.FirstNameChange -> updateForm { it.copy(firstName = intent.firstName) }
         is PersonIntent.LastNameChange -> updateForm { it.copy(lastName = intent.lastName) }
         is PersonIntent.EmailChange -> updateForm { it.copy(email = intent.email) }
         is PersonIntent.PhoneChange -> updateForm { it.copy(phone = intent.phone) }
         is PersonIntent.GalleryImageSelected -> importImage(intent.sourceUri)
         // Der Picker hat die Datei schon gespeichert und geprüft.
         is PersonIntent.CameraImageTaken ->
            updateForm { it.copy(imagePath = intent.imagePath) }
         is PersonIntent.ImageFailed -> effectsOut.launchShowError(intent.message)
         PersonIntent.RemoveImage -> updateForm { it.copy(imagePath = null) }
         PersonIntent.RetryLoad -> load(checkNotNull(id))
         PersonIntent.Save -> save(current)
         PersonIntent.Cancel -> {
            isFinished = true
            effectsOut.launchEmit(PersonEffect.Cancelled)
         }
      }
   }

   // Der EditorMode bestimmt, welche Intents erlaubt sind.
   private fun allows(
      intent: PersonIntent,
      current: PersonUiState,
   ): Boolean = when (intent) {
      PersonIntent.Cancel -> current.mode != EditorMode.Saving
      PersonIntent.RetryLoad -> current.mode == EditorMode.LoadFailed &&
         current.loadFailure is PersonLoadFailure.Failed
      is PersonIntent.FirstNameChange,
      is PersonIntent.LastNameChange,
      is PersonIntent.EmailChange,
      is PersonIntent.PhoneChange -> current.mode == EditorMode.Ready ||
         current.mode == EditorMode.ImportingImage
      else -> current.mode == EditorMode.Ready
   }

   // load überträgt die gespeicherte Person in das Formular.
   // Auch Retry verwendet diese Funktion.
   private fun load(id: String) {
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      state.update { it.copy(mode = EditorMode.Loading, loadFailure = null) }
      viewModelScope.launch {
         repository.findById(id).onSuccess { person ->
            if (person == null) {
               failLoad(PersonLoadFailure.NotFound(
                  strings.getString(R.string.error_person_not_found),
               ))
            } else {
               state.update { it.copy(form = person.toPersonForm(), mode = EditorMode.Ready) }
            }
         }.onFailure {
            Alog.e("<-PersonViewModel", "Failed to load person", it)
            // Netzwerkfehler erhalten einen genaueren Text als den Fallback.
            val fallback = strings.getString(R.string.error_person_load)
            failLoad(PersonLoadFailure.Failed(it.userMessageOr(fallback, strings)))
         }
      }
   }

   // Die Galerie liefert nur eine Content-URI auf ein fremdes Bild.
   // Der Storage kopiert es deshalb in das private Verzeichnis der App.
   // Das Formular erhält den Pfad dieser Kopie.
   private fun importImage(uri: Uri) {
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      setMode(EditorMode.ImportingImage)
      viewModelScope.launch {
         storage.copyImageToAppStorage(uri)
            .onSuccess { path -> updateForm { it.copy(imagePath = path) } }
            .onFailure {
               // Nach Cancel soll kein Fehler mehr auf der Liste erscheinen.
               if (!isFinished) effectsOut.showError(SharedR.string.error_image_save, it)
            }
         setMode(EditorMode.Ready)
      }
   }

   // Create legt eine neue Person an. Update ändert die vorhandene Person.
   private fun save(current: PersonUiState) {
      val form = current.form.normalized()
      updateForm { form }
      validator.validatePerson(form)?.let { error ->
         effectsOut.launchShowError(error)
         return
      }
      // Der Write verwendet genau diesen geprüften Snapshot.
      val person = form.toPerson()
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      setMode(EditorMode.Saving)

      viewModelScope.launch {
         // Der Use Case lädt ein lokales Bild hoch und speichert danach
         // die Person.
         personUcSave(person = person, isNew = current.isNew).onSuccess {
            isFinished = true
            // Der Modus bleibt Saving, bis AppNavigation den Visit schließt.
            effectsOut.emit(PersonEffect.Saved(person.fullName))
         }.onFailure {
            setMode(EditorMode.Ready)
            val fallback = strings.getString(R.string.error_person_save)
            effectsOut.showError(it.userMessageOr(fallback, strings), it)
         }
      }
   }

   private fun updateForm(change: (PersonForm) -> PersonForm) {
      state.update { it.copy(form = change(it.form)) }
   }

   private fun setMode(mode: EditorMode) {
      state.update { it.copy(mode = mode) }
   }

   private fun failLoad(failure: PersonLoadFailure) {
      // Modus und Fehler wechseln zusammen. Der Screen sieht keinen
      // Zwischenstand.
      state.update { it.copy(mode = EditorMode.LoadFailed, loadFailure = failure) }
   }
}

/*
 * Didaktik
 * Das ViewModel ist die Mitte des MVI-Musters. Der Adapter sendet einen
 * Intent. allows prüft an einer Stelle, ob der EditorMode ihn erlaubt. Danach
 * ändert das ViewModel den UiState, und Compose zeichnet den Screen neu.
 *
 * Der UiState beschreibt, was dauerhaft sichtbar ist. Dazu gehören Formular,
 * Modus und Ladefehler.
 *
 * Fehlermeldungen und Anweisungen zur Navigation gelten nur einmal. Das
 * ViewModel sendet sie als Effects an den Adapter zurück. ShowError zeigt
 * eine Fehlermeldung. Saved und Cancelled führen zurück zur Liste. Nach Saved
 * erscheint dort die Erfolgsmeldung.
 *
 * Repository, Use Case und Storage liefern ein Result. onSuccess und onFailure
 * behandeln beide Fälle direkt am Aufruf. Cancellation ist kein Fehler. Sie
 * beendet die Coroutine und erreicht keinen der beiden Zweige.
 *
 * Save läuft in einer festen Reihenfolge: aufbereiten, prüfen, sperren,
 * schreiben. Nur ein Erfolg schließt den Editor. Nach einem Fehler bleibt das
 * Formular erhalten.
 *
 * Das Formular hält nur den Bildpfad. Erst Save lädt ein lokales Bild hoch
 * und speichert die Person auf dem Server. Danach löscht der Use Case die
 * lokale Datei. Cancel ändert nichts. Eine schon gewählte Datei bleibt dann
 * liegen. Das nimmt dieses Projekt bewusst in Kauf.
 *
 * Lernziele
 * - Sie können Intents, UiState, Effects und Result in einem ViewModel
 *   verbinden.
 * - Sie können erlaubte Aktionen aus einem Modus ableiten.
 * - Sie können den gespeicherten Bildpfad vom Lebenslauf der Datei trennen.
 */
```

## Adapter des Editors

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt)
- Lernziel: Effects an AppNavigation weitergeben. Der Code ist derselbe wie in A5_01.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `b04c28bb3a05920e9117ba917f45170f6d06c04d745ef0033b32b331fbda9ef5`.

```kotlin
package de.rogallab.mobile.ui.people.create_detail.comp

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.navigationevent.NavigationEventInfo
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.shared.ui.images.CameraPickerHandler
import de.rogallab.mobile.shared.ui.images.GalleryPickerHandlerSingle
import de.rogallab.mobile.ui.people.create_detail.EditorMode
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.create_detail.PersonIntent
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import org.koin.compose.koinInject
import de.rogallab.mobile.shared.R as SharedR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonAdapter(
   viewModel: PersonViewModel,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   onSaved: (String) -> Unit,
   onCancelled: () -> Unit,
   onError: (String) -> Unit,
   imageFileStorage: IImageFileStorage = koinInject(),
) {
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c("<-PersonAdapter", "Composition #${nComp.intValue++}") }

   val state by viewModel.stateFlow.collectAsStateWithLifecycle()
   val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
   val pickerError = stringResource(SharedR.string.error_image_save)

   // Der Handler bleibt beim Speichern aktiv. Sonst würde Back den Visit vor
   // dem Ende des Write schließen.
   NavigationBackHandler(
      state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
      isBackEnabled = isActiveDestination && lifecycle.isAtLeast(Lifecycle.State.RESUMED),
      onBackCompleted = { viewModel.onIntent(PersonIntent.Cancel) },
   )
   EffectHandler(viewModel.effects) { effect ->
      when (effect) {
         is PersonEffect.Saved -> onSaved(effect.fullName)
         PersonEffect.Cancelled -> onCancelled()
         is PersonEffect.ShowError -> onError(effect.message)
      }
   }

   // Die Picker liegen außerhalb des PersonScreen. So bleiben ihre Launcher
   // bei jedem Moduswechsel registriert.
   // Ein Ergebnis während Loading verwirft das ViewModel.
   GalleryPickerHandlerSingle(
      onImageSelected = { viewModel.onIntent(PersonIntent.GalleryImageSelected(it)) },
   ) { gallery ->
      CameraPickerHandler(
         imageFileStorage = imageFileStorage,
         onPhotoStored = { viewModel.onIntent(PersonIntent.CameraImageTaken(it)) },
         onError = { viewModel.onIntent(PersonIntent.ImageFailed(pickerError)) },
      ) { camera ->
         val actionsEnabled = isActiveDestination && state.mode == EditorMode.Ready &&
            !camera.isBusy
         val failure = state.loadFailure

         Scaffold(
            modifier = Modifier.fillMaxSize().imePadding(),
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
               TopAppBar(
                  title = {
                     val title = if (state.isNew) R.string.person_create else R.string.person_detail
                     Text(stringResource(title))
                  },
                  navigationIcon = {
                     IconButton(
                        enabled = actionsEnabled || isActiveDestination && failure != null,
                        onClick = {
                           val intent = if (failure == null) PersonIntent.Save else PersonIntent.Cancel
                           viewModel.onIntent(intent)
                        },
                     ) {
                        val action = if (failure == null) R.string.action_save else R.string.action_back
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(action))
                     }
                  },
               )
            },
            snackbarHost = {
               if (isActiveDestination) {
                  val personId = state.form.id.takeUnless { state.isNew }
                  SnackbarHost(
                     hostState = snackbarHostState,
                     modifier = Modifier.testTag("personSnackbarHost:$personId"),
                  )
               }
            },
         ) { padding ->
            // consumeWindowInsets verhindert, dass der Inhalt die Insets ein
            // zweites Mal einrechnet.
            PersonScreen(
               state = state,
               isActiveDestination = isActiveDestination,
               cameraBusy = camera.isBusy,
               actionsEnabled = actionsEnabled,
               onIntent = viewModel::onIntent,
               onSelectPhoto = gallery.selectFromGallery,
               onTakePhoto = camera.takePhoto,
               modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
            )
         }
      }
   }
}

/*
 * Didaktik
 * Der Adapter steht zwischen ViewModel und Screen. Er sammelt den UiState und
 * gibt ihn an den PersonScreen weiter. Eingaben gehen als Intents zurück an
 * das ViewModel. So bleibt der Datenfluss in beide Richtungen sichtbar.
 *
 * Der Adapter bündelt außerdem die Technik, die Android vorgibt. Galerie und
 * Kamera sind eigene Activities. Ihre Ergebnisse kommen später über einen
 * Callback an. Der Adapter macht daraus Intents. Das ViewModel braucht
 * deshalb keine Kenntnis von Activities.
 *
 * Einmalige Ereignisse meldet das ViewModel als Effects, zum Beispiel Saved
 * oder Cancelled. Der Adapter navigiert nicht selbst. Er ruft nur die
 * Callbacks von AppNavigation auf.
 *
 * Jeder Screen besitzt sein eigenes Scaffold. Deshalb liegen TopAppBar und
 * SnackbarHost hier und nicht in AppNavigation. Während einer Animation sind
 * zwei Entries sichtbar. Nur der aktive Entry zeigt dann Meldungen.
 *
 * Lernziele
 * - Sie können die Aufgaben von ViewModel, Adapter und Screen unterscheiden.
 * - Sie können Ergebnisse von Galerie und Kamera als Intents weitergeben.
 * - Sie können begründen, warum der Adapter nicht selbst navigiert.
 */
```

## Navigation der App

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt)
- Lernziel: Navigation, ViewModels und Snackbar verbinden. Der Code ist derselbe wie in A5_01.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `0a822dfed2f183737107deff2c95892987ee7974388a1db80cd781c5e81349a0`.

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
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.IStringProvider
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
   val strings = koinInject<IStringProvider>()
   val navigationState = rememberSingleNavigationState(startKey = PeopleKey)
   val navigator = remember(navigationState) {
      SingleNavigator(navigationState)
   }

   // Das ViewModel der Liste liegt oberhalb der Entries. So bleibt es während
   // eines Editor-Visits erhalten.
   val peopleViewModel = koinViewModel<PeopleViewModel>()

   // Liste und Editor teilen diesen Zustand. Eine Meldung übersteht so den
   // Wechsel zwischen beiden.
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
            // Erst die Aktion der Snackbar sendet ConfirmRemove.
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
         // Das ViewModel liegt im ViewModelStore dieses Entry. Jeder Visit
         // erhält deshalb ein eigenes ViewModel.
         val personViewModel = koinViewModel<PersonViewModel> {
            parametersOf(key.personId)
         }

         PersonAdapter(
            viewModel = personViewModel,
            snackbarHostState = snackbarHostState,
            isActiveDestination = navigationState.isActive(key),
            onSaved = { fullName ->
               // Ist dieser Visit nicht mehr aktiv, liefert navigateBack
               // false.
               // Dann erscheint auch keine Meldung.
               if (navigator.navigateBack(from = key, reason = PopReason.SAVE)) {
                  snackbarController.showMessage(
                     strings.getString(R.string.message_person_saved, fullName),
                  )
               }
            },
            onCancelled = {
               navigator.navigateBack(from = key, reason = PopReason.CANCEL)
            },
            onError = { message ->
               if (navigationState.isActive(key)) snackbarController.showError(message)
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

/*
 * Didaktik
 * AppNavigation verbindet die Features mit der Navigation. Hier treffen
 * NavKeys, ViewModels, Adapter und Snackbar zusammen. Kein Feature kennt ein
 * anderes Feature.
 *
 * Der Editor meldet Saved oder Cancelled. Das sind fachliche Ergebnisse.
 * Shared kennt nur den PopReason, und dieser wählt die Animation.
 * AppNavigation übersetzt zwischen beiden Welten. Deshalb bleibt Shared
 * unabhängig von der App.
 *
 * Jeder Callback nennt mit key seinen Absender. Der Navigator führt ihn nur
 * aus, wenn dieser Visit noch aktiv ist. Ein doppelter Klick oder ein später
 * Effect bleibt so ohne Folgen.
 *
 * Die Lebensdauer folgt der Position im Code. Das ViewModel der Liste liegt
 * oberhalb der Entries und bleibt erhalten. Das ViewModel des Editors gehört
 * zu seinem Entry und endet mit ihm.
 *
 * Lernziele
 * - Sie können fachliche Effects mit der technischen Navigation verbinden.
 * - Sie können einen Callback an seinen Visit binden.
 * - Sie können die Lebensdauer eines ViewModels aus seiner Position ableiten.
 */
```

## Dependency Injection

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/di/appModules.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/di/appModules.kt)
- Lernziel: Webservices, Repositories und Use Case mit Koin verbinden.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `bdac3a9b31f67bfda6b5af3e38959085bed5b68e634d6335cfb2573f516a65e6`.

```kotlin
package de.rogallab.mobile.di

import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.data.readmodels.PersonReadModel
import de.rogallab.mobile.data.remote.IImageWebservice
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.data.remote.Seed
import de.rogallab.mobile.data.remote.SeedApi
import de.rogallab.mobile.data.repositories.ImageRepository
import de.rogallab.mobile.data.repositories.PersonRepository
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.repositories.IImageRepository
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.usecases.PersonUcSave
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.create_detail.PersonValidator
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import retrofit2.Retrofit

fun appModule(): Module = module {
   single { AppTiming() }
   // Retrofit aus Shared erzeugt die Clients für beide Webservices.
   single<IPersonWebservice> { get<Retrofit>().create(IPersonWebservice::class.java) }
   single<IImageWebservice> { get<Retrofit>().create(IImageWebservice::class.java) }
   single<IPersonRepository> {
      PersonRepository(_webservice = get(), _networkExceptionMapper = get())
   }
   single<IImageRepository> {
      ImageRepository(_webservice = get(), _networkExceptionMapper = get())
   }
   single<IPersonReadModel> {
      PersonReadModel(_webservice = get(), _networkExceptionMapper = get())
   }
   factory {
      PersonUcSave(
         _personRepository = get(),
         _imageRepository = get(),
         _imageFileStorage = get(),
      )
   }
   single { Seed(_imageFileStorage = get()) }
   single { SeedApi(_personWeb = get(), _seed = get(), _personUcSave = get()) }
   single { PersonValidator(context = androidContext()) }
   // Jeder Visit übergibt seine personId und erhält ein eigenes ViewModel.
   viewModel { parameters ->
      PersonViewModel(
         personId = parameters.getOrNull<String>(),
         repository = get(),
         personUcSave = get(),
         storage = get(),
         strings = get(),
         validator = get(),
         effectDelegate = get<EffectDelegate<PersonEffect>>(personEffectQualifier),
      )
   }
   viewModel {
      PeopleViewModel(
         readModel = get(),
         repository = get(),
         strings = get(),
         effectDelegate = get<EffectDelegate<PeopleEffect>>(peopleEffectQualifier),
      )
   }
}
```

## Seeding

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/data/remote/SeedApi.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/remote/SeedApi.kt)
- Lernziel: Beispieldaten über denselben Use Case anlegen.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `25ec0d56bb9fe196da3e013474c1c54718e20624fcce95eeb7302049f5934dc9`.

```kotlin
package de.rogallab.mobile.data.remote

import de.rogallab.mobile.domain.usecases.PersonUcSave
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.resultOf

class SeedApi(
   private val _personWeb: IPersonWebservice,
   private val _seed: Seed,
   private val _personUcSave: PersonUcSave,
) {

   // Das Seeding läuft im Scope der Anwendung. Ein Fehler darf die App
   // nicht beenden. resultOf fängt ihn ab, Cancellation läuft weiter.
   suspend fun seedPeople() {
      resultOf(block = { seedIfEmpty() })
         .onFailure { throwable ->
            Alog.e(TAG, "seed: ${throwable.message}")
         }
   }

   private suspend fun seedIfEmpty() {
      // Den Bestand prüfen, bevor lokale Dateien für den Upload entstehen.
      if (_personWeb.countAll() > 0) {
         Alog.d(TAG, "seed: api already seeded")
         return
      }
      val people = _seed.createPeople()
      // Der erste Fehler beendet das Seeding. Bereits gespeicherte Personen
      // bleiben auf dem Server. Es gibt kein Rollback.
      for (person in people) {
         _personUcSave(person = person, isNew = true).getOrThrow()
      }
      Alog.i(TAG, "seed: ${people.size} people created")
   }

   companion object {
      private const val TAG = "<-SeedApi"
   }
}

/*
 * Didaktik
 * Das Seeding füllt einen leeren Server mit Beispieldaten. Zuerst fragt es nur
 * die Anzahl der Personen ab. Sind schon Personen vorhanden, ist es fertig.
 *
 * Jede Beispielperson läuft durch PersonUcSave. Für Beispieldaten gelten damit
 * dieselben Schritte wie für den Editor: Bild hochladen, Person speichern,
 * lokale Datei löschen.
 *
 * Scheitert ein Schritt, endet das Seeding. Es löscht bereits gespeicherte
 * Personen nicht. Beim nächsten Start ist der Server dann nicht mehr leer. Für
 * neue Beispieldaten muss man die Datenbank des Servers löschen.
 *
 * Lernziele
 * - Sie können einen Use Case an zwei Stellen wiederverwenden.
 * - Sie können begründen, warum ein Fehler im Hintergrund abgefangen wird.
 */
```

## Start der App

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/MainApplication.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/MainApplication.kt)
- Lernziel: Das Seeding im Scope der Application starten.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `cd95f5b8302b625e494572e1782d9064c6835391c57ebf80903966a3cc60eac4`.

```kotlin
package de.rogallab.mobile

import android.app.Application
import de.rogallab.mobile.data.remote.SeedApi
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.di.effectModule
import de.rogallab.mobile.shared.di.imageStorageModule
import de.rogallab.mobile.shared.di.networkModule
import de.rogallab.mobile.shared.di.utilitiesModule
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

class MainApplication : Application() {

   // Der Scope überdauert einzelne Screens. Der SupervisorJob schützt andere
   // Jobs, wenn ein Job scheitert.
   private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

   // MainActivity wartet auf diesen Job. Nur die Anwendung setzt ihn.
   lateinit var seedJob: Job
      private set

   override fun onCreate() {
      super.onCreate()

      Alog.set(
         useAndroidLog = true,
         isVerbose = true,
         isDebug = true,
         isInfo = true,
         isComp = false,
      )

      // Koin erzeugt ein Objekt erst, wenn eine Klasse es anfordert.
      Alog.i(TAG, "onCreate(): startKoin{...}")
      startKoin {
         androidLogger(Level.DEBUG)
         androidContext(androidContext = this@MainApplication)

         // Shared stellt Retrofit und OkHttp bereit.
         modules(
            networkModule(
               baseUrl = Globals.baseUrl,
               isDebug = BuildConfig.DEBUG,
            )
         )

         // Jedes ViewModel erhält seinen eigenen EffectDelegate.
         modules(effectModule())

         // Shared stellt Hilfsdienste und den lokalen Bildspeicher bereit.
         modules(utilitiesModule())
         modules(imageStorageModule(Globals.imageDirectoryName))
         modules(appModule())
      }

      // Der appScope überlebt eine Drehung des Geräts. Das Seeding bricht
      // deshalb nicht ab.
      val seedApi: SeedApi = get()
      seedJob = appScope.launch {
         seedApi.seedPeople()
      }
   }

   companion object {
      private const val TAG = "<-MainApplication"
   }
}

/*
 * Didaktik
 * MainApplication ist der erste eigene Code der App. Sie startet Koin mit den
 * Modulen der App und von Shared. Shared liefert Retrofit, OkHttp und Json. Die
 * App gibt nur die Basis-URL vor.
 *
 * Beim Start legt die App Beispieldaten an, falls der Server noch leer ist.
 * Das Seeding läuft im Scope der Application. Dieser Scope lebt so lange wie
 * der Prozess. MainActivity wartet auf den Job und zeigt erst danach die Liste.
 *
 * Lernziele
 * - Sie können den Einstieg einer App mit Koin erklären.
 * - Sie können begründen, warum das Seeding in den Application-Scope gehört.
 */
```

## Warten auf das Seeding

- Projekt: A5_10_PeopleRetrofit
- Pfad: [src/main/java/de/rogallab/mobile/ui/MainActivity.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/MainActivity.kt)
- Lernziel: Mit join auf einen Job warten.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `81ddd461e466c6bf244a0c4c98c08fc666bedbf905729413ad15062e1d498acb`.

```kotlin
package de.rogallab.mobile.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import de.rogallab.mobile.MainApplication
import de.rogallab.mobile.shared.ui.BaseActivity
import de.rogallab.mobile.ui.navigation.comp.AppNavigation
import de.rogallab.mobile.ui.theme.AppTheme

class MainActivity : BaseActivity(TAG) {

   override fun onCreate(savedInstanceState: Bundle?) {
      super.onCreate(savedInstanceState)

      // Edge-to-Edge erlaubt Inhalte hinter Systemleisten.
      // Die Scaffolds berücksichtigen deren Insets.
      enableEdgeToEdge()

      val seedJob = (application as MainApplication).seedJob

      setContent {
         AppTheme {
            // Nach einer Drehung ist der Job meist schon fertig.
            // Dann zeigt bereits der erste Frame die Navigation.
            var isSeeded by remember { mutableStateOf(seedJob.isCompleted) }

            // join() wartet nur auf den Job. Eine Drehung bricht das
            // Warten ab, aber nicht das Seeding im appScope.
            LaunchedEffect(seedJob) {
               seedJob.join()
               isSeeded = true
            }

            if (isSeeded) {
               AppNavigation()
            } else {
               Box(
                  modifier = Modifier.fillMaxSize(),
                  contentAlignment = Alignment.Center,
               ) {
                  CircularProgressIndicator()
               }
            }
         }
      }
   }

   companion object {
      private const val TAG = "<-MainActivity"
   }
}

/*
 * Didaktik
 * Die Activity startet Theme und Navigation. Zustand und Datenzugriffe liegen
 * in den ViewModels.
 *
 * Beim ersten Start füllt die App den leeren Server mit Beispieldaten. Die
 * Liste lädt nur einmal, sobald sie erscheint. Käme sie zu früh, bliebe sie
 * leer. Deshalb wartet die Activity auf das Ende des Seedings.
 *
 * Lernziele
 * - Sie können den Einstieg einer Compose-App vom Code der Features trennen.
 * - Sie können mit join auf einen laufenden Job warten.
 */
```

## Result und Cancellation

- Projekt: Shared
- Pfad: [src/main/java/de/rogallab/mobile/shared/domain/utilities/resultOf.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/resultOf.kt)
- Lernziel: Exceptions in ein Result umwandeln und Cancellation weiterwerfen.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `f3d7ce78343c980b7399e26fe4c72789cca63eb2011075fd3cb0e0805bac6fd8`.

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

## Einordnung von Netzwerkfehlern

- Projekt: Shared
- Pfad: [src/main/java/de/rogallab/mobile/shared/data/network/NetworkExceptionMapper.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/NetworkExceptionMapper.kt)
- Lernziel: Technische Fehler und HTTP-Status unterscheiden.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `36b15f032e9f50cf8f650b4740824f4ff4766398c75c11ee80263b6829467907`.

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

## Versand von Effects

- Projekt: Shared
- Pfad: [src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcher.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcher.kt)
- Lernziel: Meldungen und Effects aus dem ViewModel senden.
- Version: AP 11.9k, Commit `88147ea6`. SHA-256: `b9da5a5e76a9fb7ec17aa49d1888e8911e6c592582736eeea9ef624c6f7de8c5`.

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
