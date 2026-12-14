package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.shared.domain.utilities.resultOf

// Löscht eine Probefahrt anhand ihrer ID.
// Die Liste enthält Anzeigeprojektionen. Der Use Case lädt deshalb die
// Domain-Entität wie bei Personen und Fahrzeugen unmittelbar vor dem Löschen.
class TDriveUcDelete(
   private val _repository: ITDriveRepository,
) {
   suspend operator fun invoke(tDriveId: String): Result<Unit> =
      resultOf(
         block = {
            val tDrive = _repository.findById(tDriveId).getOrThrow()
               ?: throw NoSuchElementException("Test drive $tDriveId not found")
            _repository.remove(tDrive).getOrThrow()
         }
      )
}
