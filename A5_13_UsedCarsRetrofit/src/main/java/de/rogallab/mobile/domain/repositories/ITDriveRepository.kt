package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.TDrive

// Erwartbare Fehler liefert das Repository als Result.failure. Eine
// CancellationException wirft es weiter.
interface ITDriveRepository {
   // Success mit null bedeutet: Der Server kennt diese ID nicht (HTTP 404).
   suspend fun findById(id: String): Result<TDrive?>
   // Ist das Auto schon gebucht, liefern create und update eine
   // CarAlreadyBookedException mit der nächsten freien Zeit. Liegt ein
   // geplanter Beginn nicht in der Zukunft, liefern sie eine
   // StartInPastException.
   suspend fun create(tDrive: TDrive): Result<Unit>
   suspend fun update(tDrive: TDrive): Result<Unit>
   suspend fun remove(id: String): Result<Unit>
}
