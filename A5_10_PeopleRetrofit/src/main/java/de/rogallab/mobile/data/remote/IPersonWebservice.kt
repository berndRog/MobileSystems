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
   // imageUrl ist eine URL der API oder fehlt.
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
 *   PeopleApi. Die Retrofit-Annotationen legen fest, welche HTTP-Methode,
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
 *   serialisiert PersonDto als JSON. imageUrl enthält die URL eines zuvor
 *   hochgeladenen Bildes. Ein fehlendes imageUrl bedeutet kein Bild.
 *
 * - Bilder lädt IImageWebservice getrennt von den Personendaten hoch.
 *
 * - DELETE liefert keinen PersonDto zurück. Response<Unit> wird verwendet,
 *   damit das Repository trotzdem den HTTP-Status auswerten
 *   und Fehler erkennen kann.
 *
 * - Die Rolle ähnelt IPersonDao aus A5_01: Beide Schnittstellen kapseln
 *   den Zugang zur Datenquelle. Das DAO beschreibt jedoch lokale
 *   Room-Operationen, während IPersonWebservice den entfernten HTTP-Vertrag
 *   der PeopleApi beschreibt.
 */
