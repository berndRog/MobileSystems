package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.repositories.ITDriveRepository

class TDriveUcDelete(private val _repository: ITDriveRepository) {
   suspend operator fun invoke(tDriveId: String): Result<Unit> =
      _repository.remove(tDriveId)
}
