package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.TDrive

// Vertrag für Zugriffe auf einzelne Probefahrten.
interface ITDriveRepository {

   // Liefert die Probefahrt für TDriveViewModel oder TDriveUcDelete.
   suspend fun findById(id: String): Result<TDrive?>

   suspend fun create(tDrive: TDrive): Result<Unit>
   suspend fun update(tDrive: TDrive): Result<Unit>
   suspend fun remove(tDrive: TDrive): Result<Unit>
}
