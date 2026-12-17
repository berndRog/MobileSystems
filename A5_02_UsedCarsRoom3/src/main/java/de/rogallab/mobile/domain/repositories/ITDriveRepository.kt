package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.TDrive

// Erwartbare Fehler liefert das Repository als Result.failure. Eine
// CancellationException wirft es weiter.
interface ITDriveRepository {
   // Success mit null bedeutet: Room kennt diese ID nicht.
   suspend fun findById(id: String): Result<TDrive?>
   suspend fun findByCarId(carId: String): Result<List<TDrive>>
   suspend fun create(tDrive: TDrive): Result<Unit>
   suspend fun update(tDrive: TDrive): Result<Unit>
   suspend fun remove(id: String): Result<Unit>
}
