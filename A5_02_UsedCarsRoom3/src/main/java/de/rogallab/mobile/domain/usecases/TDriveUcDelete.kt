package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.shared.domain.utilities.resultOf

// Eine Probefahrt löschen.
// Nur die ID empfangen, da die Liste Projektionen hält, und das Aggregat laden,
// wie bei Person und Car, damit alle Listen-Screens einheitlich löschen.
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
