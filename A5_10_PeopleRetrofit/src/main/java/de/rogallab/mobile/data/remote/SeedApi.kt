package de.rogallab.mobile.data.remote

import de.rogallab.mobile.domain.usecases.PersonUcSave
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.resultOf

class SeedApi(
   private val _personWeb: IPersonWebservice,
   private val _seed: Seed,
   private val _personUcSave: PersonUcSave,
) {

   // Das Seeding läuft im Scope der Anwendung. Ein Fehler darf die App
   // nicht beenden. resultOf fängt ihn ab, Cancellation läuft weiter.
   suspend fun seedPeople() {
      resultOf(block = { seedIfEmpty() })
         .onFailure { throwable ->
            Alog.e(TAG, "seed: ${throwable.message}")
         }
   }

   private suspend fun seedIfEmpty() {
      // Den Bestand prüfen, bevor lokale Dateien für den Upload entstehen.
      if (_personWeb.countAll() > 0) {
         Alog.d(TAG, "seed: api already seeded")
         return
      }
      val people = _seed.createPeople()
      // Der erste Fehler beendet das Seeding. Bereits gespeicherte Personen
      // bleiben auf dem Server. Es gibt kein Rollback.
      for (person in people) {
         _personUcSave(person = person, isNew = true).getOrThrow()
      }
      Alog.i(TAG, "seed: ${people.size} people created")
   }

   companion object {
      private const val TAG = "<-SeedApi"
   }
}

/*
 * Didaktik
 * Das Seeding füllt einen leeren Server mit Beispieldaten. Zuerst fragt es nur
 * die Anzahl der Personen ab. Sind schon Personen vorhanden, ist es fertig.
 *
 * Jede Beispielperson läuft durch PersonUcSave. Für Beispieldaten gelten damit
 * dieselben Schritte wie für den Editor: Bild hochladen, Person speichern,
 * lokale Datei löschen.
 *
 * Scheitert ein Schritt, endet das Seeding. Es löscht bereits gespeicherte
 * Personen nicht. Beim nächsten Start ist der Server dann nicht mehr leer. Für
 * neue Beispieldaten muss man die Datenbank des Servers löschen.
 *
 * Lernziele
 * - Sie können einen Use Case an zwei Stellen wiederverwenden.
 * - Sie können begründen, warum ein Fehler im Hintergrund abgefangen wird.
 */
