package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.TDrive

interface ITDriveRepository {
   suspend fun findById(id: String): Result<TDrive?>
   suspend fun create(tDrive: TDrive): Result<Unit>
   suspend fun update(tDrive: TDrive): Result<Unit>
   suspend fun remove(id: String): Result<Unit>
}
