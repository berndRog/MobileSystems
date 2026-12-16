package de.rogallab.mobile.domain.readmodels

import de.rogallab.mobile.domain.entities.Article

interface INewsReadModel {

   // Keine Treffer sind ein Erfolg mit leerer Liste. Erwartbare Fehler liefert
   // das ReadModel als Result.failure. Cancellation wirft es weiter.
   suspend fun search(
      searchText: String,
      page: Int = 1,
   ): Result<List<Article>>
}

/*
 * Didaktik
 * Das Interface gehört zur Domain, die Implementierung zu Retrofit. Das
 * ViewModel kennt nur das Interface. Es hängt damit nicht von der News API ab.
 *
 * search ist eine suspend-Funktion und kein Flow. HTTP kennt nur Anfrage und
 * Antwort. Neue Artikel auf dem Server meldet niemand. Die App sieht sie erst
 * bei der nächsten Suche.
 *
 * Lernziele
 * - Sie können eine Abhängigkeit durch ein Interface umkehren.
 * - Sie können zwischen suspend-Funktion und Flow wählen.
 */
