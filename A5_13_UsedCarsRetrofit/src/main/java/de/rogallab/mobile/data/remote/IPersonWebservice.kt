package de.rogallab.mobile.data.remote

import de.rogallab.mobile.data.remote.dtos.PersonDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

// Die Funktionen entsprechen A5_10. Nur der Pfad der API ist anders.
interface IPersonWebservice {

   @GET("usedcarsapi/v1/people")
   suspend fun getAll(): List<PersonDto>

   // Das Seeding braucht nur die Anzahl und nicht alle Personen.
   @GET("usedcarsapi/v1/people/count")
   suspend fun countAll(): Int

   @GET("usedcarsapi/v1/people/{id}")
   suspend fun getById(
      @Path("id") id: String,
   ): PersonDto

   @POST("usedcarsapi/v1/people")
   suspend fun create(
      @Body person: PersonDto,
   ): PersonDto

   @PUT("usedcarsapi/v1/people/{id}")
   suspend fun update(
      @Path("id") id: String,
      @Body person: PersonDto,
   ): PersonDto

   // Response<Unit> wirft bei einem HTTP-Fehler keine Exception. Das
   // Repository prüft deshalb den Status.
   @DELETE("usedcarsapi/v1/people/{id}")
   suspend fun delete(
      @Path("id") id: String,
   ): Response<Unit>
}
