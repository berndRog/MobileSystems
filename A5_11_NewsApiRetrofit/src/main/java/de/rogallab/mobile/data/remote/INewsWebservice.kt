package de.rogallab.mobile.data.remote

import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.remote.dtos.NewsResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

interface INewsWebservice {
   // Der Webservice beschreibt den HTTP-Vertrag und liefert ein
   // Remote-DTO an das ReadModel.
   @GET("v2/everything")
   suspend fun getEverything(
      @Query("q") searchText: String,
      @Query("page") page: Int,
      @Query("pageSize") pageSize: Int = Globals.pageSize,
      @Query("sortBy") sortBy: String = "publishedAt",
      @Query("language") language: String = Globals.language,
   ): NewsResponseDto
}

/*
 * Didaktik und Lernziele
 *
 * - Retrofit erzeugt zur Laufzeit eine Implementierung dieses deklarativen
 *   HTTP-Vertrags. Annotationen beschreiben Pfad und Query-Parameter.
 * - language = "de" filtert deutschsprachige Artikel;
 *   sortBy = "publishedAt" sortiert nach Veröffentlichungszeit.
 *   Dieselben Defaults gelten für jede Seite.
 *
 * - Das Interface gehört zur Data-Schicht und liefert deshalb ein Remote-DTO,
 *   das im ReadModel in Domain-Entitäten umgewandelt wird.
 *
 * Lernziele:
 *
 * - Einen REST-Endpunkt mit Retrofit deklarativ beschreiben.
 * - Webservice-Vertrag und ReadModel voneinander trennen.
 */
