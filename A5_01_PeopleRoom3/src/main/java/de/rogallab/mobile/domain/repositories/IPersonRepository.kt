package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.Person

/**
 * Domain port for loading one person and writing validated domain snapshots.
 * Implementations report operation failures through Result and propagate cancellation.
 * Reactive list observation belongs to IPersonReadModel.
 */
interface IPersonRepository {
   /** Success with null means that no person exists for this id. */
   suspend fun findById(id: String): Result<Person?>

   /** Inserts a new identity; the Room implementation rejects conflicting ids. */
   suspend fun create(person: Person): Result<Unit>
   /** Updates an existing person; an affected-row check detects a missing target. */
   suspend fun update(person: Person): Result<Unit>
   /** Deletes the row only. The delete use case coordinates image-file cleanup. */
   suspend fun remove(person: Person): Result<Unit>
}

/*
 * Didaktik und Lernziele
 *
 * Der Repository-Vertrag verbirgt die Datenquelle vor ViewModel und Use Cases.
 * Result.success(null) unterscheidet einen fehlenden Datensatz von einem
 * technischen Fehler. Coroutine-Abbruch ist kein fachliches Fehlerergebnis.
 */
