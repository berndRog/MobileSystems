package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.Car

// Erwartbare Fehler liefert das Repository als Result.failure. Eine
// CancellationException wirft es weiter.
interface ICarRepository {
   // Success mit null bedeutet: Room kennt diese ID nicht.
   suspend fun findById(id: String): Result<Car?>
   suspend fun create(car: Car): Result<Unit>
   suspend fun update(car: Car): Result<Unit>
   suspend fun remove(id: String): Result<Unit>
}
