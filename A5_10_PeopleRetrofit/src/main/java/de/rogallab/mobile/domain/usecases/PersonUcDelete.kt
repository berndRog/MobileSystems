package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlin.coroutines.cancellation.CancellationException
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog

/**
 * Lädt die aktuelle Person zur ID und löscht sie über das Repository.
 * Danach kann der Use Case einen noch vorhandenen lokalen Bildpfad bereinigen.
 * Die API verwaltet Serverbilder. Fehler der Bildbereinigung werden
 * protokolliert. Cancellation wird weitergegeben.
 */
class PersonUcDelete(
   private val _repository: IPersonRepository,
   private val _imageFileStorage: IImageFileStorage,
) {

   suspend operator fun invoke(personId: String): Result<Unit> =
      resultOf(
         block = {
            // Vor dem Entfernen die aktuelle Bildreferenz laden.
            // Die Listenprojektion kann veraltet sein.
            val person = _repository.findById(personId).getOrThrow()
               ?: throw NoSuchElementException("Person $personId not found")

            _repository.remove(person).getOrThrow()

            // Nur lokale Pfade kommen für die Dateibereinigung infrage.
            if (person.imagePath.isLocalImagePath()) {
               // Ein gewöhnlicher Fehler bei der Bereinigung ändert
               // das Ergebnis der Serverlöschung nicht.
               try {
                  _imageFileStorage.deleteImageFromAppStorage(person.imagePath)
                     .onFailure { throwable ->
                        if (throwable is CancellationException) throw throwable
                        Alog.e(TAG, "delete local person image failed: ${throwable.message}")
                     }
               }
               catch (cancelled: CancellationException) { throw cancelled }
               catch (exception: Exception) {
                  Alog.e(TAG, "delete local person image failed: ${exception.message}")
               }
            }
            Unit
         },
         onFinally = {}
      )

   companion object {
      private const val TAG = "<-PersonUcDelete"
   }
}

/*
 * Didaktik und Lernziele
 *
 * - PeopleImagesApi besitzt persistierte Bilder und entfernt sie
 *   zusammen mit der Person. Android darf eine zurückgegebene HTTP(S)-URL
 *   nicht lokal löschen.
 *
 * - Nur falls eine Person ausnahmsweise noch auf eine lokale temporäre
 *   Datei verweist, wird diese nach erfolgreicher Serverlöschung
 *   bestmöglich bereinigt.
 *
 * Lernziele:
 *
 * - Verantwortungsgrenzen zwischen Client und Server erkennen.
 * - Ressourcen nur über den jeweils zuständigen Speichermechanismus löschen.
 * - Serverfehler von nachgelagertem lokalem Aufräumen unterscheiden.
 */
