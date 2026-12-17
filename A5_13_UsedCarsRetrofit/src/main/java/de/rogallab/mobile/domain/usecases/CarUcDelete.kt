package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.repositories.ICarRepository

class CarUcDelete(private val _repository: ICarRepository) {
   suspend operator fun invoke(carId: String): Result<Unit> =
      _repository.remove(carId)
}
