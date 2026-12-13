package de.rogallab.mobile.shared.ui.images

import de.rogallab.mobile.shared.domain.images.IImageEdit
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.resultOf

/**
 * Verwaltet Bilddateien, die zu einer Edit-Session gehören.
 *
 * Das Delegate ist unabhängig von Person, Car oder anderen Fachbereichen. Es
 * vergleicht nur die bei Bearbeitungsbeginn vorhandenen Bilder mit den
 * aktuell ausgewählten Bildern.
 */
class ImageEdit(
   private val _imageFileStorage: IImageFileStorage,
): IImageEdit {
   private var _originalImages: List<String> = emptyList()
   private var _images: List<String> = emptyList()

   // Startet eine Edit-Session mit den aktuell in der Entität gespeicherten Bildern.
   override fun start(imagePaths: List<String>) {
      val images = normalized(imagePaths)
      _originalImages = images
      _images = images
   }

   // Ersetzt die aktuelle Auswahl. Während dieser Edit-Session erzeugte Bilder,
   // die nicht mehr ausgewählt sind, können sofort gelöscht werden.
   override suspend fun replace(imagePaths: List<String>): List<String> {
      val images = normalized(imagePaths)
      val obsoleteImages = _images.filter { imagePath ->
         imagePath !in _originalImages && imagePath !in images
      }

      _images = images
      deleteImages(obsoleteImages, "delete replacement image failed")
      return _images
   }

   // Fügt der aktuellen Auswahl Bilder hinzu. Dies ist etwa für Entitäten geeignet wie
   // Fahrzeuge, die mehrere Bilder besitzen können.
   override suspend fun add(imagePaths: List<String>): List<String> =
      replace(_images + imagePaths)

   // Entfernt ein Bild aus der aktuellen Auswahl, ohne ein persistiertes
   // Original zu löschen, bevor Save erfolgreich war.
   override suspend fun remove(imagePath: String): List<String> =
      replace(_images.filterNot { it == imagePath })

   // Schließt ein erfolgreiches Save ab. Nicht mehr verwendete persistierte Originale
   // können jetzt sicher gelöscht werden.
   override suspend fun commit() {
      val obsoleteOriginals = _originalImages.filter { it !in _images }
      deleteImages(obsoleteOriginals, "delete original image failed")
      _originalImages = _images
   }

   // Verwirft die Edit-Session. Nur während dieser Session erzeugte Bilder werden
   // entfernt; persistierte Originale bleiben unverändert.
   override suspend fun discard() {
      val unsavedImages = _images.filter { it !in _originalImages }
      deleteImages(unsavedImages, "delete unsaved image failed")
      _images = _originalImages
   }

   private fun normalized(imagePaths: List<String>): List<String> =
      imagePaths.mapNotNull { it.takeUnless(String::isBlank) }.distinct()

   private suspend fun deleteImages(imagePaths: List<String>, message: String) {
      imagePaths.forEach { imagePath ->
         // Bereinigungsfehler dürfen eine bereits geänderte Auswahl nicht vor dem Aufrufer verbergen.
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
 *   replace(...), add(...) und remove(...) ändern nur die aktuelle Auswahl.
 *
 * - Ein persistiertes Originalbild wird erst nach erfolgreichem Save durch
 *   commit() gelöscht. discard() entfernt dagegen nur neu erzeugte, noch nicht
 *   persistierte Bilder.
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
