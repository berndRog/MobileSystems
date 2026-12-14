package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlin.coroutines.cancellation.CancellationException
import de.rogallab.mobile.shared.domain.images.IImageEdit
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog

/**
 * Wartet auf das JSON-Update und die erforderliche Bildoperation. Danach
 * versucht der Use Case, die lokale Datei zu löschen. Der Use Case übergibt
 * nur lokale Bildpfade an den Dateispeicher. Scheitert eine Serveroperation,
 * bleibt die lokale Auswahl für Retry oder Cancel erhalten.
 */
class PersonUcUpdate(
   private val _repository: IPersonRepository,
   private val _imageEdit: IImageEdit,
   private val _imageFileStorage: IImageFileStorage,
) {

   suspend operator fun invoke(person: Person): Result<Unit> =
      resultOf(
         block = {
            _repository.update(person).getOrThrow()

            // Die lokale Datei erst nach Erfolg aller benötigten
            // Server-Requests bereinigen.
            deleteLocalImageQuietly(person.imagePath)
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
      }
      catch (cancelled: CancellationException) { throw cancelled }
      catch (exception: Exception) {
         Alog.e(TAG, "delete temporary image failed: ${exception.message}")
      }
   }

   companion object {
      private const val TAG = "<-PersonUcUpdate"
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Der Use Case kapselt die vollständige Aktualisierung einschließlich eines
 *   möglichen Bild-Uploads oder der serverseitigen Bildlöschung.
 *
 * - Nach erfolgreicher Serveroperation versucht der Use Case, eine lokale
 *   Ersatzdatei zu löschen. HTTP(S)-URLs bleiben unter Kontrolle des Servers.
 *
 * Lernziele:
 *
 * - Lokale Dateipfade und entfernte Ressourcen sicher unterscheiden.
 * - Mehrschrittige REST-Operationen hinter einem Use Case verbergen.
 * - Aufräumlogik erst nach erfolgreicher Persistenz ausführen.
 */
