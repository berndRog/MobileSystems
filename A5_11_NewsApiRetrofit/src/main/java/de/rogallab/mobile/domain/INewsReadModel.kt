package de.rogallab.mobile.domain

import de.rogallab.mobile.domain.entities.Article

interface INewsReadModel {
   // Lädt eine Ergebnisseite für den angegebenen Suchbegriff aus der Nachrichtenquelle.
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
