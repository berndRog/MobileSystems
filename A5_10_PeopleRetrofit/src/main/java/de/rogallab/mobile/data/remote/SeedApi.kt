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
 * Didaktik und Lernziele
 *
 * - Vor dem Seeding fragt der Client nur GET /people/count ab. Die
 *   vollständige Personenliste muss für die Leerprüfung nicht übertragen
 *   werden.
 * - Ist die API leer, speichert SeedApi jede Person über PersonUcSave. So
 *   gelten für Beispieldaten dieselben Regeln wie für den Editor: erst das
 *   Bild hochladen, dann die Person speichern, dann die lokale Datei löschen.
 * - MainActivity zeigt die Navigation erst nach dem Seeding. Das erste
 *   Laden der Liste läuft deshalb nicht mehr parallel zum Seeding.
 *   Scheitert das Seeding, zeigt die Liste ihren Ladefehler.
 *   countAll ist keine atomare Sperre gegen paralleles Seeding
 *   mehrerer Clients.
 */
