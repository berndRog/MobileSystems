package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.domain.repositories.IImageRepository
import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlin.coroutines.cancellation.CancellationException
import de.rogallab.mobile.shared.domain.images.IImageEdit
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog

class CarUcCreate(
   private val _repository: ICarRepository,
   private val _imageEdit: IImageEdit,
   private val _imageFileStorage: IImageFileStorage,
   private val _imageRepository: IImageRepository,
) {

   suspend operator fun invoke(car: Car): Result<Unit> =
      resultOf(
         block = {
            val imageUrls = car.imagePaths.map { path ->
               if (path.isLocalImagePath()) _imageRepository.upload(path).getOrThrow()
               else path
            }
            _repository.create(car.copy(imagePaths = imageUrls)).getOrThrow()

            // Lokale Dateien bleiben bis zum erfolgreichen Speichern erhalten.
            car.imagePaths.forEach { deleteLocalImageQuietly(it) }
            _imageEdit.commit()
         },
         onFinally = {}
      )

   private suspend fun deleteLocalImageQuietly(imagePath: String?) {
      if (!imagePath.isLocalImagePath()) return

      try {
         _imageFileStorage.deleteImageFromAppStorage(imagePath)
            .onFailure { throwable ->
               if (throwable is CancellationException) throw throwable
               Alog.e(TAG, "delete temporary image failed: ${throwable.message}")
            }
      } catch (e: CancellationException) {
         throw e
      } catch (e: Exception) {
         Alog.e(TAG, "delete temporary image failed: ${e.message}")
      }
   }

   companion object {
      private const val TAG = "<-CarUcCreate"
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Der Use Case umfasst das Anlegen der Car, einen möglichen Multipart-
 *   Upload im Repository und das anschließende Aufräumen der lokalen Datei.
 *
 * - Erst nach dem vollständigen Erfolg besitzt UsedCarsApi eine dauerhafte
 *   Bildkopie. Bei einem Fehler bleibt die lokale Datei für einen Retry erhalten.
 *
 * Lernziele:
 *
 * - Eine Anwendungsoperation über Server- und Dateigrenzen hinweg koordinieren.
 * - Persistente Serverbilder von temporärem lokalem Transportzustand trennen.
 * - Fehlerpfade gezielt und unabhängig vom ViewModel testen.
 */
