package de.rogallab.mobile.data.remote

import de.rogallab.mobile.domain.usecases.PersonUcSave
import de.rogallab.mobile.domain.usecases.CarUcSave
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toCar
import de.rogallab.mobile.data.mapping.toTestDrive
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.resultOf

class SeedApi(
   private val _personWeb: IPersonWebservice,
   private val _seed: Seed,
   private val _personUcSave: PersonUcSave,
   private val _carUcSave: CarUcSave,
   private val _tDriveRepository: ITDriveRepository,
) {

   // Das Seeding läuft im Scope der Anwendung. Ein Fehler darf die App
   // nicht beenden. resultOf fängt ihn ab, Cancellation läuft weiter.
   suspend fun seed() {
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
      // Die Fremdschlüssel brauchen zuerst Personen und dann Autos.
      for (person in _seed.createPersonDtos()) {
         _personUcSave(person = person.toPerson(), isNew = true).getOrThrow()
      }
      for (car in _seed.createCarDtos()) {
         _carUcSave(car = car.toCar(), isNew = true).getOrThrow()
      }
      for (tDrive in _seed.createsTestDriveDtos()) {
         _tDriveRepository.create(tDrive.toTestDrive()).getOrThrow()
      }
      Alog.i(TAG, "seed: sample data created")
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
 * Personen und Autos laufen durch ihre Save-Use-Cases. Für Beispieldaten gelten damit
 * dieselben Schritte wie für den Editor: Bild hochladen, Person speichern,
 * lokale Datei löschen.
 *
 * Scheitert ein Schritt, endet das Seeding. Es löscht bereits gespeicherte
 * Datensätze nicht. Beim nächsten Start ist der Server dann nicht mehr leer. Für
 * neue Beispieldaten muss man die Datenbank des Servers löschen.
 *
 * Lernziele
 * - Sie können einen Use Case an zwei Stellen wiederverwenden.
 * - Sie können begründen, warum ein Fehler im Hintergrund abgefangen wird.
 */
