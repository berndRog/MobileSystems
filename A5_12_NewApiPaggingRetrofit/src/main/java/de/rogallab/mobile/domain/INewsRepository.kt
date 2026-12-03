package de.rogallab.mobile.domain

import androidx.paging.PagingData
import de.rogallab.mobile.domain.entities.Article
import kotlinx.coroutines.flow.Flow

interface INewsRepository {
   // Each collection represents a submitted query; Paging owns page loading and retry.
   fun searchPaged(searchText: String): Flow<PagingData<Article>>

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
 * - searchPaged liefert PagingData für die Suche mit Nachladen. search bleibt
 *   für einzelne Seiten und die bestehenden Netzwerk-Vertragstests erhalten.
 * - Der Paging-Port verwendet bewusst PagingData; Retrofit-DTOs bleiben verborgen.
 *
 * Lernziele:
 *
 * - Eine entfernte Datenquelle hinter einem Repository-Port abstrahieren.
 * - Einmalige Netzwerkzugriffe von beobachtbaren Datenströmen unterscheiden.
 */
