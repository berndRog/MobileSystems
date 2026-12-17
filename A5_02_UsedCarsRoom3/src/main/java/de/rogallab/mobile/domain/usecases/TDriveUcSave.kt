package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.CarAlreadyBookedException
import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import kotlin.time.Duration.Companion.minutes

class TDriveUcSave(
   private val _repository: ITDriveRepository,
) {
   suspend operator fun invoke(
      tDrive: TDrive,
      isNew: Boolean,
   ): Result<Unit> {
      // 1. Die Probefahrten des Autos lesen. Scheitert das Lesen,
      //    folgt kein Write.
      val drives = _repository.findByCarId(tDrive.carId)
         .getOrElse { return Result.failure(it) }

      // 2. Die nächste freie Startzeit suchen. Die eigene Probefahrt zählt
      //    beim Ändern nicht. Abgeschlossene Probefahrten zählen mit.
      //    Die sortierte Reihenfolge überspringt auch mehrere Buchungen
      //    direkt hintereinander.
      var freeFrom = tDrive.start
      drives.filter { it.id != tDrive.id }
         .sortedBy { it.start }
         .forEach {
            if ((it.start - freeFrom).absoluteValue <= MIN_GAP)
               freeFrom = it.start + MIN_GAP + 1.minutes
         }
      if (freeFrom != tDrive.start)
         return Result.failure(CarAlreadyBookedException(freeFrom))

      // 3. Erst dann schreiben.
      return if (isNew) _repository.create(tDrive)
         else _repository.update(tDrive)
   }

   companion object {
      // Zwischen zwei Probefahrten eines Autos liegen mehr als 30 Minuten.
      private val MIN_GAP = 30.minutes
   }
}

/*
 * Didaktik
 * Person und Auto speichert das ViewModel direkt über das Repository. Dort
 * genügt ein Write. Eine Probefahrt braucht mehrere Schritte: lesen, Regel
 * prüfen, schreiben. Diese Schritte gehören fachlich zusammen. Dafür gibt es
 * den Use Case.
 *
 * Die Regel steht weder in der Datenbank noch im ViewModel. Ein eindeutiger
 * Index erkennt nur gleiche Werte, keinen Abstand. Im ViewModel wäre die Regel
 * an eine Ansicht gebunden. Im Use Case lässt sie sich ohne Android testen.
 *
 * Bei einer Ablehnung nennt der Use Case die nächste freie Startzeit. Er
 * liefert einen Instant und keinen Text. Sprache und Zeitzone kennt erst das
 * ViewModel.
 *
 * Lernziele
 * - Sie können begründen, wann sich ein Use Case lohnt.
 * - Sie können eine fachliche Regel unabhängig von Datenbank und UI umsetzen.
 */
