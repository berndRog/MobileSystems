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
