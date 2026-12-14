package de.rogallab.mobile.shared.ui.images

import de.rogallab.mobile.shared.domain.images.IImageEdit
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.resultOf

/**
 * Hält die ursprüngliche und aktuelle Bildauswahl einer Editor-Session.
 * Pfade, die erst in der laufenden Session ausgewählt wurden,
 * können beim Abwählen sofort bereinigt werden.
 * Originale dürfen erst nach einem erfolgreichen Save entfernt werden.
 * Fehler beim Löschen werden protokolliert. Cancellation wird weitergegeben.
 */
class ImageEdit(
   private val _imageFileStorage: IImageFileStorage,
): IImageEdit {
   private var _originalImages: List<String> = emptyList()
   private var _images: List<String> = emptyList()

   // Beginnt die Editor-Session mit den gespeicherten Bildpfaden der Entität.
   override fun start(imagePaths: List<String>) {
      val images = normalized(imagePaths)
      _originalImages = images
      _images = images
   }

   // Ersetzt die bisherige Auswahl. Entfallen dabei Bilder aus dieser Session,
   // können ihre Dateien direkt gelöscht werden.
   override suspend fun replace(imagePaths: List<String>): List<String> {
      val images = normalized(imagePaths)
      val obsoleteImages = _images.filter { imagePath ->
         imagePath !in _originalImages && imagePath !in images
      }

      _images = images
      deleteImages(obsoleteImages, "delete replacement image failed")
      return _images
   }

   // Ergänzt die Auswahl um weitere Bilder, etwa bei der Bearbeitung
   // eines Fahrzeugs mit mehreren Fotos.
   override suspend fun add(imagePaths: List<String>): List<String> =
      replace(_images + imagePaths)

   // Entfernt ein Bild aus der Auswahl. Eine bereits gespeicherte Originaldatei
   // bleibt bis zum erfolgreichen Speichern erhalten.
   override suspend fun remove(imagePath: String): List<String> =
      replace(_images.filterNot { it == imagePath })

   // Schließt eine erfolgreiche Speicherung ab.
   // Jetzt dürfen die Originaldateien gelöscht werden, auf die die neue
   // Auswahl nicht mehr verweist.
   override suspend fun commit() {
      val obsoleteOriginals = _originalImages.filter { it !in _images }
      deleteImages(obsoleteOriginals, "delete original image failed")
      _originalImages = _images
   }

   // Verwirft die Bearbeitung. Nur Bilder, die in dieser Editor-Session
   // hinzugekommen sind, kommen für das Löschen infrage.
   override suspend fun discard() {
      val unsavedImages = _images.filter { it !in _originalImages }
      deleteImages(unsavedImages, "delete unsaved image failed")
      _images = _originalImages
   }

   private fun normalized(imagePaths: List<String>): List<String> =
      imagePaths.mapNotNull { it.takeUnless(String::isBlank) }.distinct()

   private suspend fun deleteImages(imagePaths: List<String>, message: String) {
      imagePaths.forEach { imagePath ->
         // Fehlgeschlagene Löschversuche werden protokolliert.
         // Ein Coroutine-Abbruch läuft weiter zum Aufrufer.
         resultOf(block = { _imageFileStorage.deleteImageFromAppStorage(imagePath).getOrThrow() })
            .onFailure { throwable ->
               Alog.e(TAG, "$message: ${throwable.message}")
            }
      }
   }

   companion object {
      private const val TAG = "<-ImageEdit"
   }
}

/*
 * Didaktik und Lernziele
 *
 * - ImageEdit kapselt die technische Lebensdauer von Bilddateien und
 *   kennt keine fachliche Entität wie Person oder Car.
 *
 * - start(...) übernimmt den persistenten Ausgangszustand einer Bearbeitung.
 *   replace(...), add(...) und remove(...) können dabei
 *   neue Dateien bereinigen.
 *
 * - commit() versucht erst nach erfolgreichem Speichern, abgewählte Originale
 *   zu löschen. discard() versucht, die während der Bearbeitung hinzugekommenen
 *   Dateien zu löschen, und stellt die ursprüngliche Auswahl wieder her.
 *
 * - Der Delegate besitzt bewusst keinen eigenen StateFlow. Der Feature-State
 *   bleibt weiterhin der einzige StateFlow, den der Screen beobachtet.
 *
 * Lernziele:
 *
 * - Gemeinsame Logik durch Delegation statt durch ViewModel-Vererbung nutzen.
 * - Fachlichen UI-State von technischer Dateiverwaltung trennen.
 * - Dieselbe Bildlogik für Einzel- und Mehrfachbilder wiederverwenden.
 */
