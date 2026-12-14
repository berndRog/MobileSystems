package de.rogallab.mobile.data.remote

import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlin.coroutines.cancellation.CancellationException

class SeedApi(
   private val _personWeb: IPersonWebservice,
   private val _seed: Seed,
) {

   suspend fun seedPerson(): Boolean {
      val createdIds = mutableListOf<String>()

      try {
         // 1. Den Bestand prüfen, bevor lokale Dateien
         //    für den Upload entstehen.
         if (_personWeb.countAll() > 0) {
            Alog.d(TAG, "seed: api already seeded")
            return false
         }

         _seed.createPeopleList()

         // 2. Zuerst die Person anlegen. Ihre Server-ID
         //    ordnet den Bild-Upload zu.
         for (person: Person in _seed.people) {
            val created = _personWeb.create(
               person.copy(imagePath = null).toPersonDto()
            )
            createdIds += created.id

            person.imagePath
               ?.takeUnless(String::isBlank)
               ?.let { imagePath ->
                  _personWeb.uploadImage(
                     id = created.id,
                     file = imagePath.toImageRequestPart(),
                  )
               }
         }

         // 3. Nach allen erfolgreichen Requests versuchen,
         //    die lokalen Kopien zu löschen.
         _seed.deleteLocalImages()

         Alog.i(TAG, "seed: ${_seed.people.size} people created")
         return true
      }
      catch (cancelled: CancellationException) {
         rollback(createdIds)
         throw cancelled
      }
      catch (throwable: Throwable) {
         rollback(createdIds)
         Alog.e(TAG, "seed: ${throwable.message}")
         return false
      }
   }

   private suspend fun rollback(createdIds: List<String>) {
      createdIds.asReversed().forEach { id: String ->
         try {
            _personWeb.delete(id)
         }
         catch (throwable: Throwable) {
            Alog.e(TAG, "seed rollback $id: ${throwable.message}")
         }
      }
   }

   companion object {
      private const val TAG = "<-SeedApi"
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Vor dem Seeding fragt der Client nur GET /people/count ab. Die vollständige
 *   Personenliste muss für die Leerprüfung nicht übertragen werden.
 * - Ist die API leer, sendet SeedApi jede Person zuerst über den normalen JSON-
 *   Endpunkt. Das zugehörige Bild folgt danach über POST /people/{id}/image.
 * - Nach erfolgreicher Übertragung aller Personen und Bilder versucht
 *   der Client, die temporären Dateien zu löschen.
 * - Schlägt ein Request fehl, entfernt rollback() die in diesem Lauf
 *   bereits angelegten Personen bestmöglich. Ein fehlgeschlagener Rollback
 *   kann Restdaten hinterlassen; countAll ist keine atomare Sperre
 *   gegen paralleles Seeding.
 * - Rollback läuft im aktuellen Coroutine-Kontext; bei Cancellation ist sein
 *   Abschluss nicht garantiert. Nicht erfolgreiche DELETE-Statuscodes werden
 *   hier nicht gesondert geprüft.
 * - CancellationException wird nicht verschluckt, damit Coroutine-Cancellation
 *   weiterhin korrekt funktioniert.
 */
