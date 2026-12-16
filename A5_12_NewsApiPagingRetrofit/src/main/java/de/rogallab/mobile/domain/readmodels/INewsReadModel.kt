package de.rogallab.mobile.domain.readmodels

import androidx.paging.PagingData
import de.rogallab.mobile.domain.entities.Article
import kotlinx.coroutines.flow.Flow

interface INewsReadModel {
   // Each collection represents a submitted query; Paging owns page loading and retry.
   fun searchPaged(searchText: String): Flow<PagingData<Article>>

}

/*
 * Didaktik und Lernziele
 *
 * - Das Interface bildet den Port zwischen ViewModel und entfernter Datenquelle.
 *   Weder Retrofit noch NewsAPI-Datentypen werden in die UI-Schicht weitergegeben.
 *
 * - Die Suche erfolgt ausschließlich über searchPaged als Paging-Datenstrom.
 *   Einzelne Seitenabrufe und Netzwerk-Vertragstests gehören zur PagingSource.
 * - Der Paging-Port verwendet bewusst PagingData; Retrofit-DTOs bleiben verborgen.
 *
 * Lernziele:
 *
 * - Lesende REST-Zugriffe durch einen ReadModel-Port von der UI entkoppeln.
 * - Seitenabrufe und Retry durch Paging statt durch die UI steuern.
 */
