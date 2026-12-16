package de.rogallab.mobile.data.remote

import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.remote.dtos.NewsResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

interface INewsWebservice {
   // Die Standardwerte gelten für jede Suche. Der Aufrufer nennt nur Suchtext
   // und Seite.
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
 * Didaktik
 * Das Interface beschreibt den Vertrag mit der News API. Die Annotationen
 * nennen Methode, Pfad und Query-Parameter. Retrofit erzeugt daraus die
 * Implementierung.
 *
 * Query-Parameter stehen in der URL hinter dem Fragezeichen. Retrofit wandelt
 * Leerzeichen und Sonderzeichen im Suchtext selbst um. Der API-Schlüssel fehlt
 * hier mit Absicht. Er reist im Header und nie in der URL, denn URLs landen
 * leicht in Logs.
 *
 * Lernziele
 * - Sie können einen REST-Endpunkt mit Query-Parametern beschreiben.
 * - Sie können begründen, warum ein Schlüssel nicht in die URL gehört.
 */
