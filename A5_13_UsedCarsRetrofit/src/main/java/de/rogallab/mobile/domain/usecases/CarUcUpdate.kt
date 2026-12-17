package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.domain.repositories.IImageRepository
import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlin.coroutines.cancellation.CancellationException
import de.rogallab.mobile.shared.domain.images.IImageEdit
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog

class CarUcUpdate(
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
            _repository.update(car.copy(imagePaths = imageUrls)).getOrThrow()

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
      private const val TAG = "<-CarUcUpdate"
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Der Use Case kapselt die vollständige Aktualisierung einschließlich eines
 *   möglichen Bild-Uploads oder der serverseitigen Bildlöschung.
 *
 * - Eine lokale Ersatzdatei wird erst nach Erfolg entfernt. Eine HTTP(S)-URL
 *   wird nie an den lokalen Dateispeicher übergeben, da sie dem Server gehört.
 *
 * Lernziele:
 *
 * - Lokale Dateipfade und entfernte Ressourcen sicher unterscheiden.
 * - Mehrschrittige REST-Operationen hinter einem Use Case verbergen.
 * - Aufräumlogik erst nach erfolgreicher Persistenz ausführen.
 */
