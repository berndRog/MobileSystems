package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IImageRepository
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog

class PersonUcSave(
   private val _personRepository: IPersonRepository,
   private val _imageRepository: IImageRepository,
   private val _imageFileStorage: IImageFileStorage,
) {
   suspend operator fun invoke(
      person: Person,
      isNew: Boolean,
   ): Result<Unit> {
      val localImagePath = person.imagePath?.takeIf { it.isLocalImagePath() }

      // 1. Ein lokales Bild zuerst hochladen. Scheitert der Upload,
      //    folgt kein Person-Request.
      // 2. Eine URL des Servers oder null bleibt unverändert.
      val imageUrl =
         if (localImagePath == null) person.imagePath
         else _imageRepository.upload(localImagePath)
            .getOrElse { return Result.failure(it) }

      // 3. Die Person mit der endgültigen Referenz speichern.
      val savedPerson = person.copy(imagePath = imageUrl)
      val result =
         if (isNew) _personRepository.create(savedPerson)
         else _personRepository.update(savedPerson)

      // 4. Erst nach Erfolg die lokale Datei löschen. Scheitert der
      //    Person-Request, bleibt sie für einen neuen Versuch erhalten.
      //    Ein Fehler beim Löschen ändert das Ergebnis nicht.
      result.onSuccess {
         if (localImagePath != null) {
            _imageFileStorage.deleteImageFromAppStorage(localImagePath)
               .onFailure { Alog.e(TAG, "delete local image: ${it.message}") }
         }
      }
      return result
   }

   companion object {
      private const val TAG = "<-PersonUcSave"
   }
}

/*
 * Didaktik
 * A5_01 speichert ohne Use Case. Room schreibt eine Person in einem Write.
 * Bei REST besteht Speichern aus zwei Requests in fester Reihenfolge. Erst
 * lädt der Client das Bild hoch. Dann speichert er die Person mit der URL.
 * PersonUcSave hält diese Reihenfolge an einer Stelle fest. Editor und
 * Seeding verwenden denselben Ablauf.
 *
 * Repositories liefern Fehler als Result.failure und werfen Cancellation
 * weiter. Der Use Case braucht deshalb kein try und kein catch.
 *
 * Scheitert der Person-Request nach dem Upload, bleibt ein unverknüpftes
 * Bild auf dem Server. Ein neuer Versuch lädt das Bild erneut hoch. Das
 * überzählige Serverbild nimmt das Projekt bewusst in Kauf.
 *
 * Lernziele
 * - Sie können begründen, wann ein Use Case mehrere Requests koordiniert.
 * - Sie können Upload und Person-Request in der richtigen Reihenfolge
 *   verbinden.
 */
