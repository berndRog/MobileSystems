package de.rogallab.mobile.domain.readmodels

import de.rogallab.mobile.domain.entities.Article

interface INewsReadModel {
   // Loads one result page for the given search term from the news source.
   suspend fun search(
      searchText: String,
      page: Int = 1,
   ): Result<List<Article>>
}

/*
 * Didaktik und Lernziele
 *
 * - Das Interface bildet den Port zwischen ViewModel und entfernter Datenquelle.
 *   Weder Retrofit noch NewsAPI-Datentypen werden in die UI-Schicht weitergegeben.
 *
 * - search(...) ist bewusst ein suspendierender Einzelaufruf und kein Flow:
 *   Eine HTTP-Anfrage liefert genau einen Snapshot der Suchergebnisse.
 *
 * Lernziele:
 *
 * - Lesende REST-Zugriffe durch einen ReadModel-Port von der UI entkoppeln.
 * - Einmalige Netzwerkzugriffe von beobachtbaren Datenströmen unterscheiden.
 */
