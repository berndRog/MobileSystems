package de.rogallab.mobile.domain.repositories

// Erwartbare Fehler liefert das Repository als Result.failure. Eine
// CancellationException wirft es weiter.
interface IImageRepository {
   // Success enthält die absolute URL des Bildes auf dem Server.
   suspend fun upload(imagePath: String): Result<String>
}
