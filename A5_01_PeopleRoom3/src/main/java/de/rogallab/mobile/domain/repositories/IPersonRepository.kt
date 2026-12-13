package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.Person

/**
 * Domain-Port zum Laden einer Person und Schreiben validierter Domain-Stände
 * Implementierungen melden Operationsfehler über Result und geben Cancellation weiter.
 * Reaktive Listenbeobachtung gehört zu IPersonReadModel.
 */
interface IPersonRepository {
   /** Erfolg mit null bedeutet, dass zu dieser ID keine Person existiert. */
   suspend fun findById(id: String): Result<Person?>

   /** Neue Identität einfügen; die Room-Implementierung weist ID-Konflikte ab. */
   suspend fun create(person: Person): Result<Unit>
   /** Vorhandene Person aktualisieren; die Zeilenanzahlprüfung erkennt ein fehlendes Ziel. */
   suspend fun update(person: Person): Result<Unit>
   /** Nur die Zeile löschen. Der Delete-Use-Case koordiniert das Bilddatei-Cleanup. */
   suspend fun remove(person: Person): Result<Unit>
}

/*
 * Didaktik und Lernziele
 *
 * Der Repository-Vertrag verbirgt die Datenquelle vor ViewModel und Use Cases.
 * Result.success(null) unterscheidet einen fehlenden Datensatz von einem
 * technischen Fehler. Coroutine-Abbruch ist kein fachliches Fehlerergebnis.
 */
