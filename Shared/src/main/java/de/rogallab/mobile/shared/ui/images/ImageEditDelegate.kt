package de.rogallab.mobile.shared.ui.images

import android.net.Uri
import de.rogallab.mobile.shared.domain.images.IImageEdit
import de.rogallab.mobile.shared.domain.images.IImageEditDelegate
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.images.ImageChange
import de.rogallab.mobile.shared.domain.images.ImageSelectionMode
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

/**
 * Übernimmt Galerieimporte und Kameraergebnisse für eine [IImageEdit]-Session.
 * Der Delegate merkt sich bekannte Pfade, damit ein erneutes
 * Kameraergebnis eine Datei nicht nochmals übernimmt.
 * Die Auswahl wird nach dem Import begrenzt.
 * @param mode Ergänzt oder ersetzt die bisherige Auswahl.
 * @param maxImages Positives oberes Limit für die übernommene Auswahl.
 * @throws IllegalArgumentException Wenn [maxImages] kleiner als eins ist.
 */
class ImageEditDelegate(
   private val session: IImageEdit,
   private val storage: IImageFileStorage,
   private val mode: ImageSelectionMode,
   private val maxImages: Int,
) : IImageEditDelegate {

   init { require(maxImages > 0) { "maxImages must be positive" } }

   // Merkt sich, welche Pfade die Session bereits kennt, um doppelte
   // Ergebnisse zu erkennen.
   private val knownPaths = mutableSetOf<String>()

   override fun start(originalPaths: List<String>) {
      knownPaths.addAll(originalPaths)
      session.start(originalPaths)
   }

   override suspend fun importGallery(uris: List<Uri>): Result<ImageChange> = resultOf(block = {
      val pending = mutableListOf<String>()
      var failed = 0
      var firstFailure: Throwable? = null
      try {
         uris.forEach { uri ->
            currentCoroutineContext().ensureActive()
            storage.copyImageToAppStorage(uri)
               .onSuccess { path ->
                  if (knownPaths.add(path)) pending += path
               }
               .onFailure { error ->
                  if (error is CancellationException) throw error
                  failed++
                  if (firstFailure == null) firstFailure = error
               }
            currentCoroutineContext().ensureActive()
         }
         if (pending.isEmpty()) {
            if (failed > 0) throw IllegalStateException("No images could be imported", firstFailure)
            ImageChange()
         } else {
            val incoming = pending.toList()
            // Ab applyImages übernimmt die Session die neuen Pfade.
            // Überzählige Bilder werden über replace abgewählt.
            pending.clear()
            ImageChange(paths = applyImages(incoming), failedImports = failed)
         }
      }
      finally {
         cleanupUnadopted(pending)
      }
   })

   override suspend fun acceptCamera(path: String): Result<ImageChange> = resultOf(block = {
      if (!claimCamera(path)) return@resultOf ImageChange()
      var handedOver = false
      try {
         currentCoroutineContext().ensureActive()
         handedOver = true
         ImageChange(paths = applyImages(listOf(path)))
      }
      finally {
         if (!handedOver) cleanupUnadopted(listOf(path))
      }
   })

   override suspend fun rejectCamera(path: String): Result<Unit> {
      // Den Pfad vor der Suspension vormerken, damit ein doppeltes Ergebnis
      // ihn nicht erneut übernimmt.
      if (!claimCamera(path)) return Result.success(Unit)
      return deleteUnadopted(path).onFailure { error ->
         Alog.e("<-ImageEditDelegate", "Rejected camera cleanup failed", error)
      }
   }

   override suspend fun remove(path: String): Result<ImageChange> =
      resultOf(block = { ImageChange(paths = session.remove(path)) })

   override suspend fun discard(): Result<Unit> =
      resultOf(block = { session.discard() })

   private fun claimCamera(path: String): Boolean =
      path.isNotBlank() && knownPaths.add(path)

   private suspend fun applyImages(paths: List<String>): List<String> {
      val selection = when (mode) {
         ImageSelectionMode.APPEND -> session.add(paths)
         ImageSelectionMode.REPLACE -> session.replace(paths)
      }
      return if (selection.size > maxImages) {
         session.replace(selection.take(maxImages))
      } else selection
   }

   private suspend fun deleteUnadopted(path: String): Result<Unit> = resultOf(block = {
      // Der Löschversuch darf auch bei Abbruch der aufrufenden
      // Coroutine zu Ende laufen.
      withContext(NonCancellable) {
         storage.deleteImageFromAppStorage(path).getOrThrow()
      }
   })

   private suspend fun cleanupUnadopted(paths: List<String>) {
      if (paths.isEmpty()) return
      withContext(NonCancellable) {
         paths.forEach { path ->
            resultOf(block = { storage.deleteImageFromAppStorage(path).getOrThrow() })
               .onFailure { error ->
                  Alog.e("<-ImageEditDelegate", "Temporary image cleanup failed", error)
               }
         }
      }
   }
}
