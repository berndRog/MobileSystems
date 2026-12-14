package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.Person

/**
 * Definiert das Laden einer Person und fachliche Schreiboperationen.
 * Implementierungen melden Fehler als Result und geben Cancellation weiter.
 * Für die reaktive Listenbeobachtung ist IPersonReadModel zuständig.
 */
interface IPersonRepository {
   /** Result.success(null) bedeutet, dass es zur ID keinen Datensatz gibt. */
   suspend fun findById(id: String): Result<Person?>

   /**
    * Fügt eine Person ein. Room weist einen bereits vorhandenen
    * Primärschlüssel ab.
    */
   suspend fun create(person: Person): Result<Unit>
   /**
    * Aktualisiert eine vorhandene Person. Die Zeilenzahl zeigt,
    * ob das Ziel existiert.
    */
   suspend fun update(person: Person): Result<Unit>
   /**
    * Löscht den Datensatz. Der Lösch-Use-Case koordiniert anschließend
    * die Bildbereinigung.
    */
   suspend fun remove(person: Person): Result<Unit>
}

/*
 * Didaktik und Lernziele
 *
 * Der Repository-Vertrag verbirgt die Datenquelle vor ViewModel und Use Cases.
 * Result.success(null) unterscheidet einen fehlenden Datensatz von einem
 * technischen Fehler. Coroutine-Abbruch ist kein fachliches Fehlerergebnis.
 */
