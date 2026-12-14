package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlin.coroutines.cancellation.CancellationException
import de.rogallab.mobile.shared.domain.images.IImageEdit
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog

/**
 * Wartet auf das Anlegen der Person und einen möglichen Upload.
 * Danach versucht der Use Case, die lokale Datei zu löschen.
 * Fehler beim Löschen werden protokolliert. Cancellation wird weitergegeben.
 * commit übernimmt die Bildauswahl.
 */
class PersonUcCreate(
   private val _repository: IPersonRepository,
   private val _imageEdit: IImageEdit,
   private val _imageFileStorage: IImageFileStorage,
) {

   suspend operator fun invoke(person: Person): Result<Unit> =
      resultOf(
         block = {
            _repository.create(person).getOrThrow()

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
      private const val TAG = "<-PersonUcCreate"
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Der Use Case umfasst das Anlegen der Person, einen möglichen Multipart-
 *   Upload im Repository und das anschließende Aufräumen der lokalen Datei.
 *
 * - Gibt das Repository einen Fehler zurück, überspringt der Use Case
 *   die lokale Bereinigung. So kann der Editor die Auswahl
 *   für einen Retry behalten.
 *
 * Lernziele:
 *
 * - Eine Anwendungsoperation über Server- und Dateigrenzen hinweg koordinieren.
 * - Persistente Serverbilder von temporärem lokalem Transportzustand trennen.
 * - Fehlerpfade gezielt und unabhängig vom ViewModel testen.
 */
