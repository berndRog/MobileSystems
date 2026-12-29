package de.rogallab.mobile.data.remote

import de.rogallab.mobile.data.remote.dtos.CarDto
import de.rogallab.mobile.data.remote.dtos.CarListItemDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface ICarWebservice {

   @GET("usedcarsapi/v1/cars")
   suspend fun getAll(): List<CarDto>

   // Fertige Zeilen für die Liste. Der Server verbindet die Tabellen.
   @GET("usedcarsapi/v1/cars/list-items")
   suspend fun getListItems(): List<CarListItemDto>

   @GET("usedcarsapi/v1/cars/count")
   suspend fun countAll(): Int

   @GET("usedcarsapi/v1/cars/{id}")
   suspend fun getById(
      @Path("id") id: String,
   ): CarDto

   // Die Autos eines Verkäufers liegen unter der Adresse der Person.
   @GET("usedcarsapi/v1/people/{id}/cars")
   suspend fun getByPersonId(
      @Path("id") id: String,
   ): List<CarDto>

   @POST("usedcarsapi/v1/cars")
   suspend fun create(
      @Body car: CarDto,
   ): CarDto

   // PUT ersetzt alle Werte, auch die Liste der Bilder.
   @PUT("usedcarsapi/v1/cars/{id}")
   suspend fun update(
      @Path("id") id: String,
      @Body car: CarDto,
   ): CarDto

   @DELETE("usedcarsapi/v1/cars/{id}")
   suspend fun delete(
      @Path("id") id: String,
   ): Response<Unit>
}

/*
 * Didaktik
 * Das Interface folgt dem Muster aus A5_10. Neu sind zwei Adressen.
 * GET /cars/list-items liefert fertige Zeilen für die Liste, mit dem Namen
 * des Verkäufers und dem Hauptbild. GET /people/{id}/cars liefert die Autos
 * eines Verkäufers.
 *
 * Beide zeigen eine Regel für REST. Der Server bildet Beziehungen zwischen
 * Ressourcen ab. Die App lädt keine vollständigen Bestände, um sie selbst zu
 * verbinden.
 *
 * Lernziele
 * - Sie können eine Beziehung zwischen Ressourcen in einer URL erkennen.
 * - Sie können begründen, warum eine Liste nur einen Request braucht.
 */
