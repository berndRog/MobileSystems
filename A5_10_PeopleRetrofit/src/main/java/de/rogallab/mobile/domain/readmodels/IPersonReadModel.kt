package de.rogallab.mobile.domain.readmodels

/**
 * Liefert für jeden Aufruf die Listenprojektion eines neuen REST-Abrufs.
 * Eine leere Liste ist ein gültiger Erfolg. Cancellation wird weitergegeben.
 */
interface IPersonReadModel {
   suspend fun selectListItems(): Result<List<PersonListItem>>
}

/*
 * Didaktik und Lernziele
 *
 * Retrofit liest einmal pro Aufruf. Der reaktive UiState gehört dem ViewModel.
 * Room verwendet dagegen weiterhin beobachtbare Abfragen.
 */
