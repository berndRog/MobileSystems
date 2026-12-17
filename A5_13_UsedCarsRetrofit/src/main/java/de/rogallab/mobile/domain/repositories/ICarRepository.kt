package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.Car

interface ICarRepository {
   suspend fun findById(id: String): Result<Car?>
   suspend fun create(car: Car): Result<Unit>
   suspend fun update(car: Car): Result<Unit>
   suspend fun remove(id: String): Result<Unit>
}
