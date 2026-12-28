package de.rogallab.mobile.data.readmodels

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.remote.INewsWebservice
import de.rogallab.mobile.domain.readmodels.INewsReadModel
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper

class NewsReadModel(
   private val _newsWebservice: INewsWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : INewsReadModel {

   override fun searchPaged(searchText: String): Flow<PagingData<Article>> =
      Pager(
         config = PagingConfig(
            pageSize = Globals.pageSize,
            // Paging lädt am Anfang sonst drei Seiten auf einmal.
            initialLoadSize = Globals.pageSize,
            // Fünf Artikel vor dem Ende lädt Paging die nächste Seite.
            prefetchDistance = 5,
            enablePlaceholders = false,
         ),
         // Eine PagingSource lässt sich nur einmal verwenden. Deshalb erhält
         // der Pager eine Funktion, die sie erzeugt.
         pagingSourceFactory = {
            NewsPagingSource(
               _webservice = _newsWebservice,
               _searchText = searchText.trim(),
               _exceptionMapper = _networkExceptionMapper,
            )
         },
      ).flow

}

/*
 * Didaktik
 * Der Pager verbindet drei Dinge: die Konfiguration, die PagingSource und den
 * Flow für die Oberfläche. Er ruft load auf, sobald der Nutzer sich dem Ende
 * der Liste nähert.
 *
 * Auch hier liest das ReadModel nur. Es braucht kein Repository. In A5_11
 * liefert eine suspend-Funktion genau ein Ergebnis. Hier kommen die Seiten
 * nacheinander. Dafür passt ein Flow.
 *
 * Der Flow ist trotzdem nicht reaktiv wie in Room. Neue Artikel auf dem Server
 * meldet niemand. Paging lädt nur, was der Nutzer durch Scrollen anfordert.
 *
 * Lernziele
 * - Sie können einen Pager mit fester Seitengröße einrichten.
 * - Sie können die Aufgaben von Pager und PagingSource unterscheiden.
 * - Sie können diesen Flow von einem Flow aus Room abgrenzen.
 */
