package de.rogallab.mobile.domain.readmodels

import androidx.paging.PagingData
import de.rogallab.mobile.domain.entities.Article
import kotlinx.coroutines.flow.Flow

interface INewsReadModel {
   // Ein PagingData steht für eine ganze Suche. Es wächst mit jeder Seite.
   // Fehler stehen im LoadState, nicht in einem Result.
   fun searchPaged(searchText: String): Flow<PagingData<Article>>

}

/*
 * Didaktik
 * Das Interface gehört zur Domain, die Implementierung zu Retrofit. Das
 * ViewModel kennt nur das Interface. Es hängt damit nicht von der News API ab.
 *
 * Die Domain ist hier nicht ganz frei von Technik. PagingData gehört zur
 * Paging-Library. Ein eigener Typ müsste Seiten, Ladezustand und Retry
 * nachbauen. Dieser Aufwand lohnt sich nicht.
 *
 * Lernziele
 * - Sie können eine Abhängigkeit durch ein Interface umkehren.
 * - Sie können eine Ausnahme von einer Architekturregel begründen.
 */
