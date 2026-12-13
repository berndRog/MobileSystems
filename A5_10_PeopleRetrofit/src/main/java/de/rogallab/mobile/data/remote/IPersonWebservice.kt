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

   // Alle Personen anfordern
   @GET("peopleapi/v1/people")
   suspend fun getAll(): List<PersonDto>

   // Nur die Anzahl gespeicherter Personen anfordern, ohne die vollständige Liste zu übertragen.
   @GET("peopleapi/v1/people/count")
   suspend fun countAll(): Int

   // Übergebene ID in den {id}-Platzhalter des Request-Pfads einsetzen.
   // Erfolgreichen Response-Body in ein PersonDto umwandeln.
   @GET("peopleapi/v1/people/{id}")
   suspend fun getById(
      @Path("id") id: String,
   ): PersonDto

   // Das vollständige Transportobjekt wird als JSON serialisiert.
   @POST("peopleapi/v1/people")
   suspend fun create(
      @Body person: PersonDto,
   ): PersonDto

   // PUT adressiert eine Ressource und sendet das geänderte Transportobjekt als JSON.
   @PUT("peopleapi/v1/people/{id}")
   suspend fun update(
      @Path("id") id: String,
      @Body person: PersonDto,
   ): PersonDto

   // Nur die Bilddatei verwendet multipart/form-data. Der Server liefert das
   // aktualisierte Person, deren imageUrl nun das gespeicherte Serverbild adressiert.
   @Multipart
   @POST("peopleapi/v1/people/{id}/image")
   suspend fun uploadImage(
      @Path("id") id: String,
      @Part file: MultipartBody.Part,
   ): PersonDto

   // Auch das Entfernen eines Bildes ist eine eigene Ressourcenoperation.
   @DELETE("peopleapi/v1/people/{id}/image")
   suspend fun deleteImage(
      @Path("id") id: String,
   ): PersonDto

   // DELETE liefert keinen Person-Response-Body. Response<Unit> erhält den HTTP-Status,
   // damit das Repository den Erfolg des Requests prüfen kann.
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
