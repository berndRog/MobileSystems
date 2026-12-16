# AP 10.2h.1 – Konkreter Codevergleich zur Bildverarbeitung

> Historischer Stand. A4_01, A5_01 und A5_10 verwenden seit AP 11.6 bis 11.10 keine Bildsession mehr. Den aktuellen Ablauf beschreibt die [Anleitung zu A4_01](../../A4_01_ImagePicker/readme401_ger.md).

## 1. Ausgangssituation

Arbeitsbranch `develop/navigation3`, HEAD `a9162bdc`. AP 10.2 liegt weiterhin mit vorbestehenden Arbeitsbaumänderungen vor. Der Ausgangsabgleich erfasst 76 geänderte, fehlende oder unversionierte Pfade außerhalb von `PPT_Folien/`. AP 10.1, AP 10.2 und AP 10.2h gehören zum Vergleichsbestand. [Analyse AP 10.2h](SharedImageHandlingAnalysis10_2h_ger.md) · [AGENTS.md](../../AGENTS.md)

## 2. Fragestellungen

Teil A vergleicht eine eng begrenzte Schärfung des Reject-Vertrags (A1) mit einem suspendierenden Aufruf für `changeImages` (A2). Teil B vergleicht eine technische Composable für Einzelbilder (B1) und für Mehrbilder (B2). A5_01 Person und A5_02 Car liefern den jeweiligen Ausgangscode. A4_01 und A5_10 belegen die Übertragbarkeit von Single-Image. A5_13 wird als späterer Verbraucher betrachtet. Die akzeptierte `deleteImageBestEffort`-Extension wird hier nicht erneut bewertet.

Alle Ist-Blöcke sind direkt aus dem Arbeitsbaum übernommen. Die Ziel-Blöcke sind Kotlin-Entwürfe. Die vollständige Person-Datei in Abschnitt 5 zeigt A2 als die unmittelbar auf `changeImages` bezogene Vergleichsvariante. A1 steht als vollständige Person-Datei zum direkten Vergleich daneben. Bei Car zeigt Abschnitt 4 die vollständige geänderte Kamerafunktion für A1. Die Entscheidung in Abschnitt 14 ergibt sich aus dem Vergleich.

## 3. ViewModel-Istcode und technische Verträge

Die vollständige Person-Datei in Abschnitt 5 enthält den tatsächlichen Init- und Ladepfad mit `_images.start` sowie `beginImageChange`, `changeImages`, `changeImagePath`, Gallery, Camera, Remove, Save und Cancel. Abschnitt 6 zeigt dieselben Zuständigkeiten für Car. Die nachfolgenden Vertragsdateien erklären, welche Ergebniswerte der App-Code bereits erhält.

### PersonUiState und PersonIntent

[PersonUiState](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonUiState.kt) · [PersonIntent](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonIntent.kt)

~~~kotlin
package de.rogallab.mobile.ui.people.create_detail

import androidx.compose.runtime.Immutable

/**
 * Hält Rohwerte, Status laufender Operationen und Ladefehler
 * für die Darstellung. isSaving und isEditingImages steuern die Bedienbarkeit.
 * Das ViewModel prüft diese Flags zusätzlich. Einmalige Meldungen
 * und Navigation werden als Effects übergeben.
 */
@Immutable
data class PersonUiState(
   val form: PersonForm = PersonForm(),
   val isNew: Boolean = true,
   val isLoading: Boolean = false,
   val isSaving: Boolean = false,
   val isEditingImages: Boolean = false,
   val loadFailure: PersonLoadFailure? = null,
)

/*
 * Didaktik und Lernziele
 *
 * UiState beschreibt, was Compose wiederholt darstellen darf.
 * Das Formular und ein Ladefehler bleiben lesbar, während einmalige Meldungen
 * und Navigation über PersonEffect transportiert werden.
 */
~~~

~~~kotlin
package de.rogallab.mobile.ui.people.create_detail

import android.net.Uri

/**
 * Beschreibt Benutzereingaben und Picker-Ergebnisse für den Editor.
 * Textänderungen enthalten Rohwerte. Bei Save normalisiert und validiert
 * das ViewModel. Verspätete Kameraergebnisse können am Guard
 * des ViewModels abgewiesen werden.
 */
sealed interface PersonIntent {
   data class FirstNameChange(val firstName: String) : PersonIntent
   data class LastNameChange(val lastName: String) : PersonIntent
   data class EmailChange(val email: String) : PersonIntent
   data class PhoneChange(val phone: String) : PersonIntent

   data class GalleryImageSelected(val sourceUri: Uri) : PersonIntent
   data class CameraImageTaken(val imagePath: String) : PersonIntent
   data class RemoveImage(val imagePath: String?) : PersonIntent

   data class ImageFailed(val message: String) : PersonIntent

   // Wiederholt einen fehlgeschlagenen Einzelabruf im bestehenden Editor.
   data object RetryLoad : PersonIntent
   data object Save : PersonIntent
   data object Cancel : PersonIntent
}
~~~

### IImageEditDelegate und ImageChange

[IImageEditDelegate](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEditDelegate.kt) · [ImageChange](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/ImageChange.kt)

~~~kotlin
package de.rogallab.mobile.shared.domain.images

import android.net.Uri

/**
 * Verbindet Dateiimport und Bildauswahl für eine Editor-Session.
 * Der Aufrufer koordiniert Änderungen an der Auswahl nacheinander.
 */
interface IImageEditDelegate {
   fun start(originalPaths: List<String>)
   /**
    * Kopiert Bilder aus den URIs in den privaten Speicher und übernimmt
    * die erfolgreichen Importe. Bei einem Teilfehler zählt [ImageChange]
    * die fehlgeschlagenen Kopiervorgänge. Wenn alle Kopien fehlschlagen,
    * liefert die Funktion einen Fehler. Cancellation wird weitergegeben.
    */
   suspend fun importGallery(uris: List<Uri>): Result<ImageChange>
   /**
    * Verarbeitet den bestätigten Pfad einer Kameraaufnahme. Die Implementierung
    * darf wiederholte Ergebnisse für denselben Pfad ignorieren.
    */
   suspend fun acceptCamera(path: String): Result<ImageChange>
   /**
    * Gibt eine vorläufige Kameraaufnahme zur Bereinigung frei,
    * sofern der Pfad noch nicht übernommen wurde. Das Result zeigt
    * einen Fehler der Bereinigung an.
    */
   suspend fun rejectCamera(path: String): Result<Unit>
   suspend fun remove(path: String): Result<ImageChange>
   suspend fun discard(): Result<Unit>
}
~~~

~~~kotlin
package de.rogallab.mobile.shared.domain.images

/**
 * Ergebnis einer Änderung der Bildauswahl. [failedImports] zählt die beim
 * Galerieimport fehlgeschlagenen Kopiervorgänge.
 */
data class ImageChange(
   // null bedeutet, dass die Auswahl gleich bleibt. Eine leere Liste leert sie.
   val paths: List<String>? = null,
   val failedImports: Int = 0,
)
~~~

### ImageEditDelegate

[ImageEditDelegate](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEditDelegate.kt)

~~~kotlin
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
~~~

Der Delegate zentralisiert bereits Kopieren, Übernahme, REPLACE/APPEND, Limit und Dateieigentum. `paths == null` lässt das Formular unverändert. Eine leere Liste leert bei Person den Pfad und bei Car die Liste. `failedImports` ergänzt eine übernommene Auswahl um einen Hinweis auf Teilerfolge. Welcher Pfad als Personenbild angezeigt wird und welche Meldung oder Navigation folgt, entscheidet weiterhin das ViewModel.

## 4. Alternative Shared-Implementierungen

### A1 – Reject-Vertrag an der bestehenden Methode schärfen

`rejectCamera` bleibt dieselbe suspendierende Methode. Der Delegate prüft Cancellation auch nach dem Cleanup und beim bereits bekannten Pfad. Vor dem Cleanup erfolgt bewusst keine zusätzliche Prüfung. Ein bereits abgebrochener Editor muss ein frisches, nicht angenommenes Ergebnis weiterhin an den bestehenden `NonCancellable`-Cleanup übergeben können. `claimCamera` bleibt vor der Suspension, und `deleteUnadopted` verwendet weiterhin `getOrThrow()` im `resultOf`-Block. Geworfener Abbruch und Cancellation aus dem Speicher-Result werden dort weitergegeben. Der gewöhnliche Cleanup-Fehler bleibt ein Result und wird im Delegate protokolliert.

Zielvertrag.

~~~kotlin
package de.rogallab.mobile.shared.domain.images

import android.net.Uri

/**
 * Verbindet Dateiimport und Bildauswahl für eine Editor-Session.
 * Der Aufrufer koordiniert Änderungen an der Auswahl nacheinander.
 */
interface IImageEditDelegate {
   fun start(originalPaths: List<String>)
   /**
    * Kopiert Bilder aus den URIs in den privaten Speicher und übernimmt
    * die erfolgreichen Importe. Bei einem Teilfehler zählt [ImageChange]
    * die fehlgeschlagenen Kopiervorgänge. Wenn alle Kopien fehlschlagen,
    * liefert die Funktion einen Fehler. Cancellation wird weitergegeben.
    */
   suspend fun importGallery(uris: List<Uri>): Result<ImageChange>
   /**
    * Verarbeitet den bestätigten Pfad einer Kameraaufnahme. Die Implementierung
    * darf wiederholte Ergebnisse für denselben Pfad ignorieren.
    */
   suspend fun acceptCamera(path: String): Result<ImageChange>
   /**
    * Gibt eine vorläufige Kameraaufnahme zur Bereinigung frei,
    * sofern der Pfad noch nicht übernommen wurde. Das Result zeigt
    * einen gewöhnlichen Fehler der Bereinigung an. Coroutine-Abbruch
    * wird auch nach dem Bereinigungsversuch weitergegeben.
    */
   suspend fun rejectCamera(path: String): Result<Unit>
   suspend fun remove(path: String): Result<ImageChange>
   suspend fun discard(): Result<Unit>
}
~~~

Zielimplementierung.

~~~kotlin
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
      val result =
         if (claimCamera(path)) {
            deleteUnadopted(path).onFailure { error ->
               Alog.e("<-ImageEditDelegate", "Rejected camera cleanup failed", error)
            }
         } else {
            Result.success(Unit)
         }
      currentCoroutineContext().ensureActive()
      return result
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
~~~

### A1 in den beiden Editoren

Die Entscheidung zwischen Accept und Reject bleibt lokal. Nach erfolgreicher Rückkehr liefert `onFailure` gemäß neuem Vertrag nur einen gewöhnlichen Fehler. Der Schließ-Guard und das bestehende Fehler-Effect bleiben sichtbar. Die tatsächlich im Projekt verwendeten Testdoubles müssten bei einer späteren Umsetzung den präzisierten Vertrag erfüllen.

A5_01 Person.

~~~kotlin
   private fun storeCameraImage(path: String) {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) {
         viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            _images.rejectCamera(path).onFailure {
               // Shared protokolliert den Fehler des Löschversuchs bereits.
               if (!_isClosing) _effects.showError(SharedR.string.error_image_save)
            }
         }
      } else changeImages { _images.acceptCamera(path) }
   }
~~~

A5_02 Car.

~~~kotlin
   private fun storeCameraImage(path: String) {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) {
         viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            _images.rejectCamera(path).onFailure {
               if (!_isClosing) _effects.showError(SharedR.string.error_image_save)
            }
         }
      } else changeImages { _images.acceptCamera(path) }
   }
~~~

### A2 – Technische Ausführung für ImageChange

Die Extension nimmt dieselbe suspendierende Operation entgegen und verwendet den Delegate als Receiver. Sie prüft den Coroutine-Zustand vor der Operation und vor dem Weiterreichen ihres Ergebnisses. Die Reihenfolge für eine im Result enthaltene Cancellation entspricht dem Istcode. Geworfene Cancellation läuft direkt weiter. Auch eine gewöhnliche direkt geworfene Exception wird wie im bisherigen `changeImages` nicht neu eingefangen. Erwartbare Speicherfehler kommen über den bestehenden Delegate als Result.

A2 gibt `ImageChange` vollständig zurück. Das ViewModel kann daher zuerst die Pfade übernehmen und danach gegebenenfalls den Teilerfolg melden. Eine separate Auswertungsfunktion mit `onPaths`, `onPartialFailure` und `onFailure` wurde verworfen, weil sie drei Callbacks und eine zusätzliche Reihenfolge hinter dem Aufruf verbergen würde. Busy- und Closing-Guards, `UNDISPATCHED`, `finally` und Save/Cancel liegen vollständig in der App.

~~~kotlin
package de.rogallab.mobile.shared.domain.images

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.cancellation.CancellationException

/**
 * Führt eine Bildoperation im Kontext des Aufrufers aus.
 * Cancellation wird vor der Operation und vor der Ergebnisverarbeitung
 * geprüft. Das unveränderte Result erhält auch Teilimporte und leere Listen.
 */
suspend fun IImageEditDelegate.runImageChange(
   operation: suspend IImageEditDelegate.() -> Result<ImageChange>,
): Result<ImageChange> {
   currentCoroutineContext().ensureActive()
   val result = operation(this)
   currentCoroutineContext().ensureActive()
   val failure = result.exceptionOrNull()
   if (failure is CancellationException) throw failure
   return result
}
~~~

Der bestehende Koin-Bezug für `IImageEditDelegate` reicht in beiden Varianten aus. A1 entwickelt den bestehenden Vertrag weiter. A2 benötigt einen Import und eine Receiver-Lambda am vorhandenen privaten `changeImages`. Keine Variante erzeugt einen Scope, einen Job oder eine weitere Zustandsquelle. `beginImageChange` bleibt in beiden Varianten unverändert. Eine Shared-Funktion mit fünf Zustandsargumenten würde weder den fachlichen Guard ersetzen noch das synchrone Setzen von Busy übernehmen.

## 5. Vollständiger PersonViewModel-Vergleich

### Ist – A5_01 PersonViewModel.kt

[PersonViewModel](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt)

~~~kotlin
package de.rogallab.mobile.ui.people.create_detail

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.usecases.PersonUcCreate
import de.rogallab.mobile.domain.usecases.PersonUcUpdate
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageEditDelegate
import de.rogallab.mobile.shared.domain.images.ImageChange
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import de.rogallab.mobile.shared.R as SharedR

/**
 * Verwaltet das Formular einer Person sowie Laden, Speichern und Abbrechen.
 * Der Adapter sendet Intents. Die Use Cases speichern den vorbereiteten Wert
 * und übernehmen die gemeinsame Bildauswahl. Ladefehler bleiben im UiState.
 * Einmalige Rückmeldungen laufen über typisierte Effects.
 */
class PersonViewModel(
   val personId: String?,
   private val _repository: IPersonRepository,
   private val _stringProvider: IStringProvider,
   private val _validator: PersonValidator,
   private val _images: IImageEditDelegate,
   private val _personUcCreate: PersonUcCreate,
   private val _personUcUpdate: PersonUcUpdate,
   private val _effectDelegate: EffectDelegate<PersonEffect>,
   private val _timing: AppTiming = AppTiming(),
) : ViewModel(), IEffectSource<PersonEffect> by _effectDelegate {

   // Der Dispatcher erzeugt Meldungs-Effects im Scope des ViewModels.
   private val _effects = EffectDispatcher<PersonEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { PersonEffect.ShowError(it) },
      _messageEffect = { PersonEffect.ShowMessage(it) },
      _tag = TAG,
   )
   // Der Closing-Guard sperrt weitere Aktionen nach einem
   // akzeptierten Abschluss.
   private var _isClosing = false

   private val _personId = personId?.toNullableInput()
   private val _isNew = _personId == null

   // Ein Editor zum Erstellen einer Person (Create)
   // beginnt mit einem leeren Formular.
   // Beim Bearbeiten einer person (Update) wird die Person zuerst geladen.
   private val _initialState =
      if (_isNew) PersonUiState(form = PersonForm(), isNew = true)
      else PersonUiState(isNew = false, isLoading = true)

   // PersonUiStateFlow
   private val _stateFlow = MutableStateFlow(_initialState)
   val stateFlow: StateFlow<PersonUiState> = _stateFlow.asStateFlow()

   init {
      if (_isNew) _images.start(emptyList())
      else loadPerson(_personId!!)
   }

   // Eingaben der UI und Ergebnisse der Picker laufen
   // über denselben Intent-Einstieg.
   fun onIntent(intent: PersonIntent) {
      // Die Bildbearbeitung allein sperrt Text- und Auswahländerungen nicht.
      if ((_stateFlow.value.isSaving || _isClosing) &&
         (intent is PersonIntent.FirstNameChange ||
            intent is PersonIntent.LastNameChange ||
            intent is PersonIntent.EmailChange ||
            intent is PersonIntent.PhoneChange)) return

      when (intent) {
         is PersonIntent.FirstNameChange -> changeFirstName(intent.firstName)
         is PersonIntent.LastNameChange -> changeLastName(intent.lastName)
         is PersonIntent.EmailChange -> changeEmail(intent.email)
         is PersonIntent.PhoneChange -> changePhone(intent.phone)
         is PersonIntent.GalleryImageSelected -> storeGalleryImage(intent.sourceUri)
         is PersonIntent.CameraImageTaken -> storeCameraImage(intent.imagePath)
         is PersonIntent.RemoveImage -> removeImage(intent.imagePath)
         is PersonIntent.ImageFailed -> _effects.launchShowError(intent.message)
         PersonIntent.RetryLoad ->
            if (!_isClosing && !_isNew && !_stateFlow.value.isLoading &&
               _stateFlow.value.loadFailure is PersonLoadFailure.Failed) {
               loadPerson(_personId!!)
            }
         PersonIntent.Save -> save()
         PersonIntent.Cancel -> cancel()
      }
   }

   // isLoading wird vor dem Start der Coroutine gesetzt und sperrt
   // überlappende Retry-Aufrufe.
   // Fehlt die Zeile, entsteht NotFound. Ladefehler werden als Failed
   // im UiState abgelegt.
   private fun loadPerson(id: String) {
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }

      viewModelScope.launch {
         try {
            delay(_timing.delayRead)
            val person = _repository.findById(id).getOrThrow()

            // Nach Abbruch darf das Ladeergebnis den Editorzustand
            // nicht mehr ändern.
            currentCoroutineContext().ensureActive()
            if (_isClosing) return@launch
            if (person == null) {
               _stateFlow.update {
                  it.copy(isLoading = false, loadFailure = PersonLoadFailure.NotFound(
                     _stringProvider.getString(R.string.error_person_not_found)))
               }
            } else {
               _images.start(listOfNotNull(person.imagePath))
               _stateFlow.update {
                  it.copy(form = person.toPersonForm(),
                     isLoading = false, loadFailure = null)
               }
            }
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            // Vor der Fehleranzeige erneut prüfen,
            // ob der Ladevorgang noch aktiv ist.
            currentCoroutineContext().ensureActive()
            if (_isClosing) return@launch
            _stateFlow.update {
               it.copy(isLoading = false, loadFailure = PersonLoadFailure.Failed(
                  _stringProvider.getString(R.string.error_person_load)))
            }
         }
      }
   }

   // Das Formular hält bis zu Save die Rohwerte.
   private fun changeFirstName(firstName: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(firstName = firstName))
      }

   private fun changeLastName(lastName: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(lastName = lastName))
      }

   private fun changeEmail(email: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(email = email))
      }

   private fun changePhone(phone: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(phone = phone))
      }

   private fun changeImagePath(imagePath: String?) {
      if (_stateFlow.value.isSaving || _isClosing) return
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(imagePath = imagePath))
      }
   }

   // Die Bildaktionen und ihre Guards laufen wie die übrigen
   // Intents auf dem Main Thread.
   private fun beginImageChange(): Boolean {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) return false
      _stateFlow.update { it.copy(isEditingImages = true) }
      return true
   }

   // Das Delegate verwaltet die Auswahl. Das ViewModel übernimmt
   // die zurückgegebenen Pfade.
   // UNDISPATCHED beginnt den try-Block vor der ersten Suspension.
   // finally setzt das Busy-Flag zurück.
   private fun changeImages(
      operation: suspend () -> Result<ImageChange>
   ) {
      if (!beginImageChange()) return
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
            currentCoroutineContext().ensureActive()
            operation()
               .onSuccess { change ->
                  currentCoroutineContext().ensureActive()
                  change.paths?.let { paths -> changeImagePath(paths.firstOrNull()) }
                  if (change.failedImports > 0) {
                     _effects.showError(SharedR.string.error_image_save)
                  }
               }
               .onFailure { error ->
                  currentCoroutineContext().ensureActive()
                  if (error is CancellationException) throw error
                  _effects.showError(SharedR.string.error_image_save, error)
               }
         }
         finally {
            _stateFlow.update { it.copy(isEditingImages = false) }
         }
      }
   }

   private fun storeGalleryImage(uri: Uri) =
      changeImages { _images.importGallery(listOf(uri)) }

   // Ein Kameraergebnis kann eintreffen, während ein Save,
   // Cancel oder eine Bildaktion läuft.
   // Das Delegate versucht dann, die nicht übernommene Datei zu löschen.
   // Das Formular bleibt unverändert.
   private fun storeCameraImage(path: String) {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) {
         viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            _images.rejectCamera(path).onFailure { error ->
               if (error is CancellationException) throw error
               currentCoroutineContext().ensureActive()
               // Shared protokolliert den Fehler des Löschversuchs bereits.
               if (!_isClosing) _effects.showError(SharedR.string.error_image_save)
            }
         }
      } else changeImages { _images.acceptCamera(path) }
   }

   // Ein abgewähltes Original bleibt bis zum erfolgreichen Speichern
   // als Datei erhalten.
   private fun removeImage(path: String?) {
      val imagePath = path ?: _stateFlow.value.form.imagePath ?: return
      changeImages { _images.remove(imagePath) }
   }

   private fun save() {
      val state = _stateFlow.value
      if (state.isSaving || state.isEditingImages || _isClosing || state.isLoading || state.loadFailure != null) return

      // Die normalisierte Kopie gelangt in den UiState und wird vor dem
      // Domain-Mapping validiert.
      // Der Schreibvorgang verwendet anschließend genau diesen Formularwert.
      val form = state.form.normalized()
      _stateFlow.update { it.copy(form = form) }
      val error = _validator.validatePerson(form)
      if (error != null) {
         _effects.launchShowError(error)
         return
      }
      val person: Person = form.toPerson()

      // Das Busy-Flag wird synchron vor dem Start
      // der Schreib-Coroutine gesetzt.
      _stateFlow.update { it.copy(isSaving = true) }
      // UNDISPATCHED betritt den try-Block sofort, damit finally das Busy-Flag
      // auch bei Abbruch zurücksetzt.
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
            currentCoroutineContext().ensureActive()
            delay(_timing.delayWrite)
            val result =
               if (_isNew) _personUcCreate(person)
               else _personUcUpdate(person)

            result.getOrThrow()
            currentCoroutineContext().ensureActive()
            _isClosing = true
            // Die Speicher-Coroutine sendet die Meldung vor
            // dem Navigations-Effect.
            _effects.showMessage(R.string.message_person_saved, person.fullName)
            _effects.emit(PersonEffect.NavigateBack(BackReason.Save))
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            _effects.showError(R.string.error_person_save, exception)
         }
         finally {
            _stateFlow.update { it.copy(isSaving = false) }
         }
      }
   }

   // Cancel versucht zuerst, die neu hinzugekommenen Dateien zu bereinigen.
   // Originalpfade bleiben erhalten.
   // Ein akzeptierter Abschluss blockiert weitere Aktionen während
   // der angeforderten Rücknavigation.
   private fun cancel() {
      if (_stateFlow.value.isSaving || _stateFlow.value.isEditingImages || _isClosing) return
      // Der Closing-Guard sperrt Save sofort, sobald Cancel angenommen wurde.
      _isClosing = true
      viewModelScope.launch {
         try {
            _images.discard().getOrThrow()
            currentCoroutineContext().ensureActive()
            _effects.emit(PersonEffect.NavigateBack(BackReason.Cancel))
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            _isClosing = false
            _effects.showError(SharedR.string.error_image_save, exception)
         }
      }
   }

   companion object { private const val TAG = "<-PersonViewModel" }
}

/*
 * Didaktik und Lernziele
 *
 * PersonViewModel verbindet Intents mit Formularzustand
 * und Anwendungsoperationen. Rohwerte bleiben während der Eingabe erhalten,
 * etwa der Zwischenstand "Anna ". Save übernimmt die normalisierte Form
 * in den UiState, validiert sie und erstellt erst danach den unveränderlichen
 * Domain-Snapshot für Create oder Update.
 *
 * Die Bildsession merkt sich Originale und aktuelle Auswahl. Das Delegate
 * koordiniert Import und Kameraergebnisse; der Use Case persistiert vor Commit.
 * Cancel verwirft die Session vor dem NavigateBack-Effect.
 *
 * isSaving und isEditingImages machen Arbeit sichtbar und sperren
 * konkurrierende Aktionen. Der Closing-Guard schützt den Übergang
 * zur Navigation. Ein verspätetes Kameraergebnis wird über das Delegate
 * abgewiesen statt ins Formular übernommen.
 *
 * NotFound und Failed sind persistente Ladezustände. Retry lädt dieselbe ID;
 * eine neue Person startet ohne Datenbank-Lesezugriff.
 *
 * EffectDispatcher löst Meldungen auf und protokolliert übergebene Ursachen.
 * Save sendet Erfolgsmeldung und Navigation nacheinander.
 * Cancellation wird weitergegeben; ensureActive prüft
 * Abbruch vor Zustands- und Erfolgsverarbeitung.
 */
~~~

### Ziel – A2, vollständige PersonViewModel.kt

~~~kotlin
package de.rogallab.mobile.ui.people.create_detail

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.usecases.PersonUcCreate
import de.rogallab.mobile.domain.usecases.PersonUcUpdate
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageEditDelegate
import de.rogallab.mobile.shared.domain.images.ImageChange
import de.rogallab.mobile.shared.domain.images.runImageChange
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import de.rogallab.mobile.shared.R as SharedR

/**
 * Verwaltet das Formular einer Person sowie Laden, Speichern und Abbrechen.
 * Der Adapter sendet Intents. Die Use Cases speichern den vorbereiteten Wert
 * und übernehmen die gemeinsame Bildauswahl. Ladefehler bleiben im UiState.
 * Einmalige Rückmeldungen laufen über typisierte Effects.
 */
class PersonViewModel(
   val personId: String?,
   private val _repository: IPersonRepository,
   private val _stringProvider: IStringProvider,
   private val _validator: PersonValidator,
   private val _images: IImageEditDelegate,
   private val _personUcCreate: PersonUcCreate,
   private val _personUcUpdate: PersonUcUpdate,
   private val _effectDelegate: EffectDelegate<PersonEffect>,
   private val _timing: AppTiming = AppTiming(),
) : ViewModel(), IEffectSource<PersonEffect> by _effectDelegate {

   // Der Dispatcher erzeugt Meldungs-Effects im Scope des ViewModels.
   private val _effects = EffectDispatcher<PersonEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { PersonEffect.ShowError(it) },
      _messageEffect = { PersonEffect.ShowMessage(it) },
      _tag = TAG,
   )
   // Der Closing-Guard sperrt weitere Aktionen nach einem
   // akzeptierten Abschluss.
   private var _isClosing = false

   private val _personId = personId?.toNullableInput()
   private val _isNew = _personId == null

   // Ein Editor zum Erstellen einer Person (Create)
   // beginnt mit einem leeren Formular.
   // Beim Bearbeiten einer person (Update) wird die Person zuerst geladen.
   private val _initialState =
      if (_isNew) PersonUiState(form = PersonForm(), isNew = true)
      else PersonUiState(isNew = false, isLoading = true)

   // PersonUiStateFlow
   private val _stateFlow = MutableStateFlow(_initialState)
   val stateFlow: StateFlow<PersonUiState> = _stateFlow.asStateFlow()

   init {
      if (_isNew) _images.start(emptyList())
      else loadPerson(_personId!!)
   }

   // Eingaben der UI und Ergebnisse der Picker laufen
   // über denselben Intent-Einstieg.
   fun onIntent(intent: PersonIntent) {
      // Die Bildbearbeitung allein sperrt Text- und Auswahländerungen nicht.
      if ((_stateFlow.value.isSaving || _isClosing) &&
         (intent is PersonIntent.FirstNameChange ||
            intent is PersonIntent.LastNameChange ||
            intent is PersonIntent.EmailChange ||
            intent is PersonIntent.PhoneChange)) return

      when (intent) {
         is PersonIntent.FirstNameChange -> changeFirstName(intent.firstName)
         is PersonIntent.LastNameChange -> changeLastName(intent.lastName)
         is PersonIntent.EmailChange -> changeEmail(intent.email)
         is PersonIntent.PhoneChange -> changePhone(intent.phone)
         is PersonIntent.GalleryImageSelected -> storeGalleryImage(intent.sourceUri)
         is PersonIntent.CameraImageTaken -> storeCameraImage(intent.imagePath)
         is PersonIntent.RemoveImage -> removeImage(intent.imagePath)
         is PersonIntent.ImageFailed -> _effects.launchShowError(intent.message)
         PersonIntent.RetryLoad ->
            if (!_isClosing && !_isNew && !_stateFlow.value.isLoading &&
               _stateFlow.value.loadFailure is PersonLoadFailure.Failed) {
               loadPerson(_personId!!)
            }
         PersonIntent.Save -> save()
         PersonIntent.Cancel -> cancel()
      }
   }

   // isLoading wird vor dem Start der Coroutine gesetzt und sperrt
   // überlappende Retry-Aufrufe.
   // Fehlt die Zeile, entsteht NotFound. Ladefehler werden als Failed
   // im UiState abgelegt.
   private fun loadPerson(id: String) {
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }

      viewModelScope.launch {
         try {
            delay(_timing.delayRead)
            val person = _repository.findById(id).getOrThrow()

            // Nach Abbruch darf das Ladeergebnis den Editorzustand
            // nicht mehr ändern.
            currentCoroutineContext().ensureActive()
            if (_isClosing) return@launch
            if (person == null) {
               _stateFlow.update {
                  it.copy(isLoading = false, loadFailure = PersonLoadFailure.NotFound(
                     _stringProvider.getString(R.string.error_person_not_found)))
               }
            } else {
               _images.start(listOfNotNull(person.imagePath))
               _stateFlow.update {
                  it.copy(form = person.toPersonForm(),
                     isLoading = false, loadFailure = null)
               }
            }
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            // Vor der Fehleranzeige erneut prüfen,
            // ob der Ladevorgang noch aktiv ist.
            currentCoroutineContext().ensureActive()
            if (_isClosing) return@launch
            _stateFlow.update {
               it.copy(isLoading = false, loadFailure = PersonLoadFailure.Failed(
                  _stringProvider.getString(R.string.error_person_load)))
            }
         }
      }
   }

   // Das Formular hält bis zu Save die Rohwerte.
   private fun changeFirstName(firstName: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(firstName = firstName))
      }

   private fun changeLastName(lastName: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(lastName = lastName))
      }

   private fun changeEmail(email: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(email = email))
      }

   private fun changePhone(phone: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(phone = phone))
      }

   private fun changeImagePath(imagePath: String?) {
      if (_stateFlow.value.isSaving || _isClosing) return
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(imagePath = imagePath))
      }
   }

   // Die Bildaktionen und ihre Guards laufen wie die übrigen
   // Intents auf dem Main Thread.
   private fun beginImageChange(): Boolean {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) return false
      _stateFlow.update { it.copy(isEditingImages = true) }
      return true
   }

   // Das Delegate verwaltet die Auswahl. Das ViewModel übernimmt
   // die zurückgegebenen Pfade.
   // UNDISPATCHED beginnt den try-Block vor der ersten Suspension.
   // finally setzt das Busy-Flag zurück.
   private fun changeImages(
      operation: suspend IImageEditDelegate.() -> Result<ImageChange>,
   ) {
      if (!beginImageChange()) return
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
            _images.runImageChange(operation)
               .onSuccess { change ->
                  change.paths?.let { paths -> changeImagePath(paths.firstOrNull()) }
                  if (change.failedImports > 0) {
                     _effects.showError(SharedR.string.error_image_save)
                  }
               }
               .onFailure { error ->
                  _effects.showError(SharedR.string.error_image_save, error)
               }
         }
         finally {
            _stateFlow.update { it.copy(isEditingImages = false) }
         }
      }
   }

   private fun storeGalleryImage(uri: Uri) =
      changeImages { importGallery(listOf(uri)) }

   // Ein Kameraergebnis kann eintreffen, während ein Save,
   // Cancel oder eine Bildaktion läuft.
   // Das Delegate versucht dann, die nicht übernommene Datei zu löschen.
   // Das Formular bleibt unverändert.
   private fun storeCameraImage(path: String) {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) {
         viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            _images.rejectCamera(path).onFailure { error ->
               if (error is CancellationException) throw error
               currentCoroutineContext().ensureActive()
               // Shared protokolliert den Fehler des Löschversuchs bereits.
               if (!_isClosing) _effects.showError(SharedR.string.error_image_save)
            }
         }
      } else changeImages { acceptCamera(path) }
   }

   // Ein abgewähltes Original bleibt bis zum erfolgreichen Speichern
   // als Datei erhalten.
   private fun removeImage(path: String?) {
      val imagePath = path ?: _stateFlow.value.form.imagePath ?: return
      changeImages { remove(imagePath) }
   }

   private fun save() {
      val state = _stateFlow.value
      if (state.isSaving || state.isEditingImages || _isClosing || state.isLoading || state.loadFailure != null) return

      // Die normalisierte Kopie gelangt in den UiState und wird vor dem
      // Domain-Mapping validiert.
      // Der Schreibvorgang verwendet anschließend genau diesen Formularwert.
      val form = state.form.normalized()
      _stateFlow.update { it.copy(form = form) }
      val error = _validator.validatePerson(form)
      if (error != null) {
         _effects.launchShowError(error)
         return
      }
      val person: Person = form.toPerson()

      // Das Busy-Flag wird synchron vor dem Start
      // der Schreib-Coroutine gesetzt.
      _stateFlow.update { it.copy(isSaving = true) }
      // UNDISPATCHED betritt den try-Block sofort, damit finally das Busy-Flag
      // auch bei Abbruch zurücksetzt.
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
            currentCoroutineContext().ensureActive()
            delay(_timing.delayWrite)
            val result =
               if (_isNew) _personUcCreate(person)
               else _personUcUpdate(person)

            result.getOrThrow()
            currentCoroutineContext().ensureActive()
            _isClosing = true
            // Die Speicher-Coroutine sendet die Meldung vor
            // dem Navigations-Effect.
            _effects.showMessage(R.string.message_person_saved, person.fullName)
            _effects.emit(PersonEffect.NavigateBack(BackReason.Save))
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            _effects.showError(R.string.error_person_save, exception)
         }
         finally {
            _stateFlow.update { it.copy(isSaving = false) }
         }
      }
   }

   // Cancel versucht zuerst, die neu hinzugekommenen Dateien zu bereinigen.
   // Originalpfade bleiben erhalten.
   // Ein akzeptierter Abschluss blockiert weitere Aktionen während
   // der angeforderten Rücknavigation.
   private fun cancel() {
      if (_stateFlow.value.isSaving || _stateFlow.value.isEditingImages || _isClosing) return
      // Der Closing-Guard sperrt Save sofort, sobald Cancel angenommen wurde.
      _isClosing = true
      viewModelScope.launch {
         try {
            _images.discard().getOrThrow()
            currentCoroutineContext().ensureActive()
            _effects.emit(PersonEffect.NavigateBack(BackReason.Cancel))
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            _isClosing = false
            _effects.showError(SharedR.string.error_image_save, exception)
         }
      }
   }

   companion object { private const val TAG = "<-PersonViewModel" }
}

/*
 * Didaktik und Lernziele
 *
 * PersonViewModel verbindet Intents mit Formularzustand
 * und Anwendungsoperationen. Rohwerte bleiben während der Eingabe erhalten,
 * etwa der Zwischenstand "Anna ". Save übernimmt die normalisierte Form
 * in den UiState, validiert sie und erstellt erst danach den unveränderlichen
 * Domain-Snapshot für Create oder Update.
 *
 * Die Bildsession merkt sich Originale und aktuelle Auswahl. Das Delegate
 * koordiniert Import und Kameraergebnisse; der Use Case persistiert vor Commit.
 * Cancel verwirft die Session vor dem NavigateBack-Effect.
 *
 * isSaving und isEditingImages machen Arbeit sichtbar und sperren
 * konkurrierende Aktionen. Der Closing-Guard schützt den Übergang
 * zur Navigation. Ein verspätetes Kameraergebnis wird über das Delegate
 * abgewiesen statt ins Formular übernommen.
 *
 * NotFound und Failed sind persistente Ladezustände. Retry lädt dieselbe ID;
 * eine neue Person startet ohne Datenbank-Lesezugriff.
 *
 * EffectDispatcher löst Meldungen auf und protokolliert übergebene Ursachen.
 * Save sendet Erfolgsmeldung und Navigation nacheinander.
 * Cancellation wird weitergegeben; ensureActive prüft
 * Abbruch vor Zustands- und Erfolgsverarbeitung.
 */
~~~

### Ziel – A1, vollständige PersonViewModel.kt

Die übrige Editor-Koordination entspricht der Ist-Datei. Geändert ist ausschließlich der Reject-Zweig.

~~~kotlin
package de.rogallab.mobile.ui.people.create_detail

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.usecases.PersonUcCreate
import de.rogallab.mobile.domain.usecases.PersonUcUpdate
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageEditDelegate
import de.rogallab.mobile.shared.domain.images.ImageChange
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import de.rogallab.mobile.shared.R as SharedR

/**
 * Verwaltet das Formular einer Person sowie Laden, Speichern und Abbrechen.
 * Der Adapter sendet Intents. Die Use Cases speichern den vorbereiteten Wert
 * und übernehmen die gemeinsame Bildauswahl. Ladefehler bleiben im UiState.
 * Einmalige Rückmeldungen laufen über typisierte Effects.
 */
class PersonViewModel(
   val personId: String?,
   private val _repository: IPersonRepository,
   private val _stringProvider: IStringProvider,
   private val _validator: PersonValidator,
   private val _images: IImageEditDelegate,
   private val _personUcCreate: PersonUcCreate,
   private val _personUcUpdate: PersonUcUpdate,
   private val _effectDelegate: EffectDelegate<PersonEffect>,
   private val _timing: AppTiming = AppTiming(),
) : ViewModel(), IEffectSource<PersonEffect> by _effectDelegate {

   // Der Dispatcher erzeugt Meldungs-Effects im Scope des ViewModels.
   private val _effects = EffectDispatcher<PersonEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { PersonEffect.ShowError(it) },
      _messageEffect = { PersonEffect.ShowMessage(it) },
      _tag = TAG,
   )
   // Der Closing-Guard sperrt weitere Aktionen nach einem
   // akzeptierten Abschluss.
   private var _isClosing = false

   private val _personId = personId?.toNullableInput()
   private val _isNew = _personId == null

   // Ein Editor zum Erstellen einer Person (Create)
   // beginnt mit einem leeren Formular.
   // Beim Bearbeiten einer person (Update) wird die Person zuerst geladen.
   private val _initialState =
      if (_isNew) PersonUiState(form = PersonForm(), isNew = true)
      else PersonUiState(isNew = false, isLoading = true)

   // PersonUiStateFlow
   private val _stateFlow = MutableStateFlow(_initialState)
   val stateFlow: StateFlow<PersonUiState> = _stateFlow.asStateFlow()

   init {
      if (_isNew) _images.start(emptyList())
      else loadPerson(_personId!!)
   }

   // Eingaben der UI und Ergebnisse der Picker laufen
   // über denselben Intent-Einstieg.
   fun onIntent(intent: PersonIntent) {
      // Die Bildbearbeitung allein sperrt Text- und Auswahländerungen nicht.
      if ((_stateFlow.value.isSaving || _isClosing) &&
         (intent is PersonIntent.FirstNameChange ||
            intent is PersonIntent.LastNameChange ||
            intent is PersonIntent.EmailChange ||
            intent is PersonIntent.PhoneChange)) return

      when (intent) {
         is PersonIntent.FirstNameChange -> changeFirstName(intent.firstName)
         is PersonIntent.LastNameChange -> changeLastName(intent.lastName)
         is PersonIntent.EmailChange -> changeEmail(intent.email)
         is PersonIntent.PhoneChange -> changePhone(intent.phone)
         is PersonIntent.GalleryImageSelected -> storeGalleryImage(intent.sourceUri)
         is PersonIntent.CameraImageTaken -> storeCameraImage(intent.imagePath)
         is PersonIntent.RemoveImage -> removeImage(intent.imagePath)
         is PersonIntent.ImageFailed -> _effects.launchShowError(intent.message)
         PersonIntent.RetryLoad ->
            if (!_isClosing && !_isNew && !_stateFlow.value.isLoading &&
               _stateFlow.value.loadFailure is PersonLoadFailure.Failed) {
               loadPerson(_personId!!)
            }
         PersonIntent.Save -> save()
         PersonIntent.Cancel -> cancel()
      }
   }

   // isLoading wird vor dem Start der Coroutine gesetzt und sperrt
   // überlappende Retry-Aufrufe.
   // Fehlt die Zeile, entsteht NotFound. Ladefehler werden als Failed
   // im UiState abgelegt.
   private fun loadPerson(id: String) {
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }

      viewModelScope.launch {
         try {
            delay(_timing.delayRead)
            val person = _repository.findById(id).getOrThrow()

            // Nach Abbruch darf das Ladeergebnis den Editorzustand
            // nicht mehr ändern.
            currentCoroutineContext().ensureActive()
            if (_isClosing) return@launch
            if (person == null) {
               _stateFlow.update {
                  it.copy(isLoading = false, loadFailure = PersonLoadFailure.NotFound(
                     _stringProvider.getString(R.string.error_person_not_found)))
               }
            } else {
               _images.start(listOfNotNull(person.imagePath))
               _stateFlow.update {
                  it.copy(form = person.toPersonForm(),
                     isLoading = false, loadFailure = null)
               }
            }
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            // Vor der Fehleranzeige erneut prüfen,
            // ob der Ladevorgang noch aktiv ist.
            currentCoroutineContext().ensureActive()
            if (_isClosing) return@launch
            _stateFlow.update {
               it.copy(isLoading = false, loadFailure = PersonLoadFailure.Failed(
                  _stringProvider.getString(R.string.error_person_load)))
            }
         }
      }
   }

   // Das Formular hält bis zu Save die Rohwerte.
   private fun changeFirstName(firstName: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(firstName = firstName))
      }

   private fun changeLastName(lastName: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(lastName = lastName))
      }

   private fun changeEmail(email: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(email = email))
      }

   private fun changePhone(phone: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(phone = phone))
      }

   private fun changeImagePath(imagePath: String?) {
      if (_stateFlow.value.isSaving || _isClosing) return
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(imagePath = imagePath))
      }
   }

   // Die Bildaktionen und ihre Guards laufen wie die übrigen
   // Intents auf dem Main Thread.
   private fun beginImageChange(): Boolean {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) return false
      _stateFlow.update { it.copy(isEditingImages = true) }
      return true
   }

   // Das Delegate verwaltet die Auswahl. Das ViewModel übernimmt
   // die zurückgegebenen Pfade.
   // UNDISPATCHED beginnt den try-Block vor der ersten Suspension.
   // finally setzt das Busy-Flag zurück.
   private fun changeImages(
      operation: suspend () -> Result<ImageChange>
   ) {
      if (!beginImageChange()) return
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
            currentCoroutineContext().ensureActive()
            operation()
               .onSuccess { change ->
                  currentCoroutineContext().ensureActive()
                  change.paths?.let { paths -> changeImagePath(paths.firstOrNull()) }
                  if (change.failedImports > 0) {
                     _effects.showError(SharedR.string.error_image_save)
                  }
               }
               .onFailure { error ->
                  currentCoroutineContext().ensureActive()
                  if (error is CancellationException) throw error
                  _effects.showError(SharedR.string.error_image_save, error)
               }
         }
         finally {
            _stateFlow.update { it.copy(isEditingImages = false) }
         }
      }
   }

   private fun storeGalleryImage(uri: Uri) =
      changeImages { _images.importGallery(listOf(uri)) }

   // Ein Kameraergebnis kann eintreffen, während ein Save,
   // Cancel oder eine Bildaktion läuft.
   // Das Delegate versucht dann, die nicht übernommene Datei zu löschen.
   // Das Formular bleibt unverändert.
   private fun storeCameraImage(path: String) {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) {
         viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            _images.rejectCamera(path).onFailure {
               // Shared protokolliert den Fehler des Löschversuchs bereits.
               if (!_isClosing) _effects.showError(SharedR.string.error_image_save)
            }
         }
      } else changeImages { _images.acceptCamera(path) }
   }

   // Ein abgewähltes Original bleibt bis zum erfolgreichen Speichern
   // als Datei erhalten.
   private fun removeImage(path: String?) {
      val imagePath = path ?: _stateFlow.value.form.imagePath ?: return
      changeImages { _images.remove(imagePath) }
   }

   private fun save() {
      val state = _stateFlow.value
      if (state.isSaving || state.isEditingImages || _isClosing || state.isLoading || state.loadFailure != null) return

      // Die normalisierte Kopie gelangt in den UiState und wird vor dem
      // Domain-Mapping validiert.
      // Der Schreibvorgang verwendet anschließend genau diesen Formularwert.
      val form = state.form.normalized()
      _stateFlow.update { it.copy(form = form) }
      val error = _validator.validatePerson(form)
      if (error != null) {
         _effects.launchShowError(error)
         return
      }
      val person: Person = form.toPerson()

      // Das Busy-Flag wird synchron vor dem Start
      // der Schreib-Coroutine gesetzt.
      _stateFlow.update { it.copy(isSaving = true) }
      // UNDISPATCHED betritt den try-Block sofort, damit finally das Busy-Flag
      // auch bei Abbruch zurücksetzt.
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
            currentCoroutineContext().ensureActive()
            delay(_timing.delayWrite)
            val result =
               if (_isNew) _personUcCreate(person)
               else _personUcUpdate(person)

            result.getOrThrow()
            currentCoroutineContext().ensureActive()
            _isClosing = true
            // Die Speicher-Coroutine sendet die Meldung vor
            // dem Navigations-Effect.
            _effects.showMessage(R.string.message_person_saved, person.fullName)
            _effects.emit(PersonEffect.NavigateBack(BackReason.Save))
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            _effects.showError(R.string.error_person_save, exception)
         }
         finally {
            _stateFlow.update { it.copy(isSaving = false) }
         }
      }
   }

   // Cancel versucht zuerst, die neu hinzugekommenen Dateien zu bereinigen.
   // Originalpfade bleiben erhalten.
   // Ein akzeptierter Abschluss blockiert weitere Aktionen während
   // der angeforderten Rücknavigation.
   private fun cancel() {
      if (_stateFlow.value.isSaving || _stateFlow.value.isEditingImages || _isClosing) return
      // Der Closing-Guard sperrt Save sofort, sobald Cancel angenommen wurde.
      _isClosing = true
      viewModelScope.launch {
         try {
            _images.discard().getOrThrow()
            currentCoroutineContext().ensureActive()
            _effects.emit(PersonEffect.NavigateBack(BackReason.Cancel))
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            _isClosing = false
            _effects.showError(SharedR.string.error_image_save, exception)
         }
      }
   }

   companion object { private const val TAG = "<-PersonViewModel" }
}

/*
 * Didaktik und Lernziele
 *
 * PersonViewModel verbindet Intents mit Formularzustand
 * und Anwendungsoperationen. Rohwerte bleiben während der Eingabe erhalten,
 * etwa der Zwischenstand "Anna ". Save übernimmt die normalisierte Form
 * in den UiState, validiert sie und erstellt erst danach den unveränderlichen
 * Domain-Snapshot für Create oder Update.
 *
 * Die Bildsession merkt sich Originale und aktuelle Auswahl. Das Delegate
 * koordiniert Import und Kameraergebnisse; der Use Case persistiert vor Commit.
 * Cancel verwirft die Session vor dem NavigateBack-Effect.
 *
 * isSaving und isEditingImages machen Arbeit sichtbar und sperren
 * konkurrierende Aktionen. Der Closing-Guard schützt den Übergang
 * zur Navigation. Ein verspätetes Kameraergebnis wird über das Delegate
 * abgewiesen statt ins Formular übernommen.
 *
 * NotFound und Failed sind persistente Ladezustände. Retry lädt dieselbe ID;
 * eine neue Person startet ohne Datenbank-Lesezugriff.
 *
 * EffectDispatcher löst Meldungen auf und protokolliert übergebene Ursachen.
 * Save sendet Erfolgsmeldung und Navigation nacheinander.
 * Cancellation wird weitergegeben; ensureActive prüft
 * Abbruch vor Zustands- und Erfolgsverarbeitung.
 */
~~~


## 6. Multiple-Image-Vergleich

A5_02 bindet Car mit APPEND und `MAX_CAR_IMAGE_COUNT`. Im Formular bleibt die komplette geordnete Liste erhalten. Der Selector sendet mehrere URIs, Camera einen Pfad, Remove den konkret ausgewählten Pfad. Der Code setzt beim Laden die Originale aus dem geladenen Fahrzeug. Der Save-Snapshot kopiert die Liste vor Validierung und Persistierung. [Car-DI](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/di/appModules.kt#L214) · [CarImageLimits](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/cars/input_detail/CarImageLimits.kt)

[CarUiState](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/cars/input_detail/CarUiState.kt) · [CarIntent](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/cars/input_detail/CarIntent.kt)

~~~kotlin
package de.rogallab.mobile.ui.cars.input_detail

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.readmodels.PersonSelectItem
import de.rogallab.mobile.ui.cars.input_detail.comp.CarForm

@Immutable
data class CarUiState(
   val form: CarForm = CarForm(),
   val people: List<PersonSelectItem> = emptyList(),   // Verkäuferauswahl
   val isNew: Boolean = true,
   val isLoading: Boolean = false,
   val isSaving: Boolean = false,
   val isEditingImages: Boolean = false,
   val loadFailure: CarLoadFailure? = null,
   val isPeopleLoading: Boolean = false,
   val peopleLoadFailure: String? = null,
)
~~~

~~~kotlin
package de.rogallab.mobile.ui.cars.input_detail

import android.net.Uri

sealed interface CarIntent {
   data class ManufacturerChanged(val value: String) : CarIntent
   data class ModelChanged(val value: String) : CarIntent
   data class PriceChanged(val value: String) : CarIntent
   data class SellerChanged(val personId: String?) : CarIntent

   // GalleryPickerHandlerMultiple liefert Content-URIs. Das ViewModel kopiert
   // die Bilder über IImageFileStorage in den privaten App-Speicher.
   data class GalleryImagesSelected(val sourceUris: List<Uri>) : CarIntent

   // CameraPickerHandler liefert den bereits bestätigten internen Bildpfad.
   data class CameraImageTaken(val imagePath: String) : CarIntent

   data class ImageRemoved(val imagePath: String) : CarIntent
   data class ImageFailed(val message: String) : CarIntent

   data object RetryLoad : CarIntent
   data object RetryPeople : CarIntent
   data object Save : CarIntent
   data object Cancel : CarIntent
}
~~~

### Ist – Session-Initialisierung, Intents und Laden

[CarViewModel](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/cars/input_detail/CarViewModel.kt#L77)

~~~kotlin
   init {
      observePeople()
      if (_isNew) _images.start(emptyList())
      else loadCar(_carId!!)
   }

   fun onIntent(intent: CarIntent) {
      // Die Bildbearbeitung allein sperrt Text- und Auswahländerungen nicht.
      if ((_stateFlow.value.isSaving || _isClosing) &&
         (intent is CarIntent.ManufacturerChanged ||
            intent is CarIntent.ModelChanged ||
            intent is CarIntent.PriceChanged ||
            intent is CarIntent.SellerChanged)) return

      when (intent) {
         is CarIntent.ManufacturerChanged -> changeManufacturer(intent.value)

         is CarIntent.ModelChanged -> changeModel(intent.value)

         is CarIntent.PriceChanged -> changePrice(intent.value)

         is CarIntent.SellerChanged -> changeSeller(intent.personId)

         is CarIntent.GalleryImagesSelected ->
            storeGalleryImages(intent.sourceUris)

         is CarIntent.CameraImageTaken ->
            storeCameraImage(intent.imagePath)

         is CarIntent.ImageRemoved ->
            removeImage(intent.imagePath)

         is CarIntent.ImageFailed ->
            _effects.launchShowError(intent.message)

         CarIntent.RetryLoad ->
            if (!_isNew && !_stateFlow.value.isLoading &&
               _stateFlow.value.loadFailure is CarLoadFailure.Failed) {
               loadCar(_carId!!)
            }
         CarIntent.RetryPeople ->
            if (!_stateFlow.value.isPeopleLoading && _stateFlow.value.peopleLoadFailure != null) {
               observePeople()
            }
         CarIntent.Save -> save()
         CarIntent.Cancel -> cancel()
      }
   }

   // isLoading sperrt überlappende Abrufe. Retry verwendet
   // dieselbe Fahrzeug-ID.
   private fun loadCar(id: String) {
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }
      viewModelScope.launch {
         try {
            delay(_timing.delayRead)
            val car = _carRepository.findById(id).getOrThrow()
            currentCoroutineContext().ensureActive()
            if (car == null) {
               _stateFlow.update {
                  it.copy(isLoading = false, loadFailure = CarLoadFailure.NotFound(
                     _stringProvider.getString(R.string.error_car_not_found)))
               }
            } else {
               _images.start(car.imagePaths)
               _stateFlow.update {
                  it.copy(form = car.toCarForm(),
                     isLoading = false, loadFailure = null)
               }
            }
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            _stateFlow.update {
               it.copy(isLoading = false, loadFailure = CarLoadFailure.Failed(
                  _stringProvider.getString(R.string.error_car_load)))
            }
         }
      }
   }

   // Neue Werte der Verkäuferauswahl verändern das bearbeitete Formular nicht.
~~~

### Ist – Bildfunktionen, Save und Cancel

[CarViewModel](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/cars/input_detail/CarViewModel.kt#L224)

~~~kotlin
   private fun changeImagePaths(imagePaths: List<String>) {
      if (_stateFlow.value.isSaving || _isClosing) return
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(imagePaths = imagePaths))
      }
   }

   // Die Bildaktionen und ihre Guards laufen wie die übrigen
   // Intents auf dem Main Thread.
   private fun beginImageChange(): Boolean {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) return false
      _stateFlow.update { it.copy(isEditingImages = true) }
      return true
   }

   private fun changeImages(operation: suspend () -> Result<ImageChange>) {
      if (!beginImageChange()) return
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
            currentCoroutineContext().ensureActive()
            operation()
               .onSuccess { change ->
                  currentCoroutineContext().ensureActive()
                  change.paths?.let { paths -> changeImagePaths(paths) }
                  if (change.failedImports > 0) {
                     _effects.showError(SharedR.string.error_image_save)
                  }
               }
               .onFailure { error ->
                  currentCoroutineContext().ensureActive()
                  if (error is CancellationException) throw error
                  _effects.showError(SharedR.string.error_image_save, error)
               }
         }
         finally {
            _stateFlow.update { it.copy(isEditingImages = false) }
         }
      }
   }

   private fun storeGalleryImages(uris: List<Uri>) {
      if (uris.isNotEmpty()) changeImages { _images.importGallery(uris) }
   }

   private fun storeCameraImage(path: String) {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) {
         viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            _images.rejectCamera(path).onFailure { error ->
               if (error is CancellationException) throw error
               if (!_isClosing) _effects.showError(SharedR.string.error_image_save)
            }
         }
      } else changeImages { _images.acceptCamera(path) }
   }

   private fun removeImage(path: String) = changeImages { _images.remove(path) }

   private fun save() {
      val state = _stateFlow.value
      if (state.isSaving || state.isEditingImages || _isClosing || state.isLoading || state.loadFailure != null) return

      // Der Schreibvorgang verwendet eine normalisierte Kopie einschließlich
      // der aktuellen Bildpfade.
      val form = state.form.normalized().copy(imagePaths = state.form.imagePaths.toList())
      _stateFlow.update { it.copy(form = form) }
      val error = _validator.validateCar(form)
      if (error != null) {
         _effects.launchShowError(error)
         return
      }
      val car: Car = form.toCar()

      // Das Busy-Flag wird synchron vor dem Start
      // der Schreib-Coroutine gesetzt.
      _stateFlow.update { it.copy(isSaving = true) }
      // UNDISPATCHED betritt den try-Block sofort, damit finally das Busy-Flag
      // auch bei Abbruch zurücksetzt.
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
            delay(_timing.delayWrite)
            val result =
               if (_isNew) _carUcCreate(car)
               else _carUcUpdate(car)

            result.getOrThrow()
            currentCoroutineContext().ensureActive()
            _isClosing = true
            _effects.showMessage(R.string.message_car_saved, car.displayName)
            _effects.emit(CarEffect.NavigateBack(BackReason.Save))
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            _effects.showError(R.string.error_car_save, exception)
         }
         finally {
            _stateFlow.update { it.copy(isSaving = false) }
         }
      }
   }

   private fun cancel() {
      if (_stateFlow.value.isSaving || _stateFlow.value.isEditingImages || _isClosing) return
      // Der Closing-Guard sperrt Save sofort, sobald Cancel angenommen wurde.
      _isClosing = true
      viewModelScope.launch {
         try {
            _images.discard().getOrThrow()
            _effects.emit(CarEffect.NavigateBack(BackReason.Cancel))
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            _isClosing = false
            _effects.showError(SharedR.string.error_image_save, exception)
         }
      }
   }
~~~

### Ziel – A2 mit APPEND

Init, Intent-Zuordnung und Laden verwenden den direkt darüber gezeigten derzeitigen Pfad. A2 greift nach dem Guard ausschließlich bei Bildoperationen ein. Der folgende Zielblock umfasst sämtliche Bildfunktionen einschließlich Save und Cancel. Der Import ist `de.rogallab.mobile.shared.domain.images.runImageChange`. Das von Car verwendete Limit kommt weiterhin aus dem lokalen Koin-Binding.

~~~kotlin
   private fun changeImagePaths(imagePaths: List<String>) {
      if (_stateFlow.value.isSaving || _isClosing) return
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(imagePaths = imagePaths))
      }
   }

   // Die Bildaktionen und ihre Guards laufen wie die übrigen
   // Intents auf dem Main Thread.
   private fun beginImageChange(): Boolean {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) return false
      _stateFlow.update { it.copy(isEditingImages = true) }
      return true
   }

   private fun changeImages(
      operation: suspend IImageEditDelegate.() -> Result<ImageChange>,
   ) {
      if (!beginImageChange()) return
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
            _images.runImageChange(operation)
               .onSuccess { change ->
                  change.paths?.let { paths -> changeImagePaths(paths) }
                  if (change.failedImports > 0) {
                     _effects.showError(SharedR.string.error_image_save)
                  }
               }
               .onFailure { error ->
                  _effects.showError(SharedR.string.error_image_save, error)
               }
         }
         finally {
            _stateFlow.update { it.copy(isEditingImages = false) }
         }
      }
   }

   private fun storeGalleryImages(uris: List<Uri>) {
      if (uris.isNotEmpty()) changeImages { importGallery(uris) }
   }

   private fun storeCameraImage(path: String) {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) {
         viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            _images.rejectCamera(path).onFailure { error ->
               if (error is CancellationException) throw error
               if (!_isClosing) _effects.showError(SharedR.string.error_image_save)
            }
         }
      } else changeImages { acceptCamera(path) }
   }

   private fun removeImage(path: String) = changeImages { remove(path) }

   private fun save() {
      val state = _stateFlow.value
      if (state.isSaving || state.isEditingImages || _isClosing || state.isLoading || state.loadFailure != null) return

      // Der Schreibvorgang verwendet eine normalisierte Kopie einschließlich
      // der aktuellen Bildpfade.
      val form = state.form.normalized().copy(imagePaths = state.form.imagePaths.toList())
      _stateFlow.update { it.copy(form = form) }
      val error = _validator.validateCar(form)
      if (error != null) {
         _effects.launchShowError(error)
         return
      }
      val car: Car = form.toCar()

      // Das Busy-Flag wird synchron vor dem Start
      // der Schreib-Coroutine gesetzt.
      _stateFlow.update { it.copy(isSaving = true) }
      // UNDISPATCHED betritt den try-Block sofort, damit finally das Busy-Flag
      // auch bei Abbruch zurücksetzt.
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
            delay(_timing.delayWrite)
            val result =
               if (_isNew) _carUcCreate(car)
               else _carUcUpdate(car)

            result.getOrThrow()
            currentCoroutineContext().ensureActive()
            _isClosing = true
            _effects.showMessage(R.string.message_car_saved, car.displayName)
            _effects.emit(CarEffect.NavigateBack(BackReason.Save))
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            _effects.showError(R.string.error_car_save, exception)
         }
         finally {
            _stateFlow.update { it.copy(isSaving = false) }
         }
      }
   }

   private fun cancel() {
      if (_stateFlow.value.isSaving || _stateFlow.value.isEditingImages || _isClosing) return
      // Der Closing-Guard sperrt Save sofort, sobald Cancel angenommen wurde.
      _isClosing = true
      viewModelScope.launch {
         try {
            _images.discard().getOrThrow()
            _effects.emit(CarEffect.NavigateBack(BackReason.Cancel))
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            _isClosing = false
            _effects.showError(SharedR.string.error_image_save, exception)
         }
      }
   }
~~~

## 7. Vollständige Picker-Entwürfe

Beide Entwürfe delegieren direkt an die bestehenden Handler. Sie übernehmen weder die Activity-Result-Registrierung noch den Camera-Pending-State. Die getrennten `GalleryPickerActions` und `CameraPickerActions` halten die beiden Eingabepfade im Slot sichtbar. Storage wird wie bisher vom Adapter übergeben. [GalleryPickerHandlerSingle](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/GalleryPickerHandlerSingle.kt#L17) · [GalleryPickerHandlerMultiple](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/GalleryPickerHandlerMultiple.kt#L19) · [CameraPickerHandler](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/CameraPickerHandler.kt#L28) · [GalleryPickerActions](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/GalleryPickerActions.kt) · [CameraPickerActions](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/CameraPickerActions.kt)

### B1a – Getrennte Actions, Single

~~~kotlin
package de.rogallab.mobile.shared.ui.images

import android.net.Uri
import androidx.compose.runtime.Composable
import de.rogallab.mobile.shared.domain.images.IImageFileStorage

/**
 * Komponiert Galerie- und Kamera-Launcher für einen Editor mit Einzelbild.
 * Der Aufrufer verarbeitet die Ergebnisse und steuert die Bildaktionen.
 */
@Composable
fun ImagePickerHandlerSingle(
   imageFileStorage: IImageFileStorage,
   onImageSelected: (Uri) -> Unit,
   onImageCaptured: (String) -> Unit,
   onError: (Throwable) -> Unit,
   content: @Composable (GalleryPickerActions, CameraPickerActions) -> Unit,
) {
   GalleryPickerHandlerSingle(
      onImageSelected = onImageSelected,
   ) { galleryActions ->
      CameraPickerHandler(
         imageFileStorage = imageFileStorage,
         onPhotoStored = onImageCaptured,
         onError = onError,
      ) { cameraActions ->
         content(galleryActions, cameraActions)
      }
   }
}
~~~

### B2a – Getrennte Actions, Multiple

~~~kotlin
package de.rogallab.mobile.shared.ui.images

import android.net.Uri
import androidx.compose.runtime.Composable
import de.rogallab.mobile.shared.domain.images.IImageFileStorage

/**
 * Komponiert beide Galerie-Launcher und den Kamera-Launcher für Mehrbilder.
 * Freie Plätze bestimmen, welcher Picker geöffnet werden kann.
 * Das verbindliche Limit prüft die Editor-Session über ihren Delegate.
 */
@Composable
fun ImagePickerHandlerMultiple(
   imageFileStorage: IImageFileStorage,
   selectedImageCount: Int,
   maxImages: Int,
   onImagesSelected: (List<Uri>) -> Unit,
   onImageCaptured: (String) -> Unit,
   onError: (Throwable) -> Unit,
   content: @Composable (GalleryPickerActions, CameraPickerActions) -> Unit,
) {
   val remainingSlots = (maxImages - selectedImageCount).coerceAtLeast(0)
   GalleryPickerHandlerSingle(
      onImageSelected = { uri -> onImagesSelected(listOf(uri)) },
   ) { singleGalleryActions ->
      GalleryPickerHandlerMultiple(
         maxSelectionCount = remainingSlots.coerceAtLeast(2),
         onImagesSelected = onImagesSelected,
      ) { multipleGalleryActions ->
         CameraPickerHandler(
            imageFileStorage = imageFileStorage,
            onPhotoStored = onImageCaptured,
            onError = onError,
         ) { cameraActions ->
            val galleryActions = GalleryPickerActions(
               selectFromGallery = {
                  when {
                     remainingSlots == 0 -> Unit
                     remainingSlots == 1 -> singleGalleryActions.selectFromGallery()
                     else -> multipleGalleryActions.selectFromGallery()
                  }
               },
            )
            val availableCameraActions = cameraActions.copy(
               takePhoto = {
                  if (remainingSlots > 0) cameraActions.takePhoto()
               },
            )
            content(galleryActions, availableCameraActions)
         }
      }
   }
}
~~~

`remainingSlots` ist eine Ableitung aus den übergebenen Werten. Bei null freien Plätzen sind beide Start-Aktionen wirkungslos. Bei einem Platz wird Single geöffnet. Bei mehreren Plätzen wird Multiple geöffnet, dessen Vertrag mindestens zwei verlangt. Auch bei voller Auswahl und bei genau einem Platz bleibt der Multiple-Launcher komponiert. Er erhält wie zuvor mindestens zwei als zulässigen Vertragswert. Ein bereits gestartetes Ergebnis wird weitergereicht. Das verbindliche Limit und die Reihenfolge überprüft weiterhin der Delegate, weil sich die Auswahl zwischen Start und Result ändern kann.

B1b/B2b könnten beide Werte in `ImagePickerActions(gallery, camera)` zusammenfassen. Dadurch würde sich ausschließlich der Slot von zwei Parametern auf einen ändern. Die Nutzungsstellen würden `actions.gallery` und `actions.camera` lesen. Die neue öffentliche Klasse würde weder Fehler, Zustand noch Launcher-Lebensdauer vereinfachen. Ein eigener Werttyp ist deshalb nicht Teil des Entwurfs.

## 8. Vollständiger PersonAdapter-Vergleich

### Ist – A5_01 PersonAdapter.kt

[PersonAdapter](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt)

~~~kotlin
package de.rogallab.mobile.ui.people.create_detail.comp

import androidx.compose.runtime.collectAsState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.shared.ui.images.CameraPickerHandler
import de.rogallab.mobile.shared.ui.images.GalleryPickerHandlerSingle
import de.rogallab.mobile.ui.people.create_detail.BackReason
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.create_detail.PersonIntent
import de.rogallab.mobile.ui.people.create_detail.PersonLoadFailure
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import org.koin.compose.koinInject
import de.rogallab.mobile.shared.R as SharedR

/**
 * Verbindet Editorzustand, Effects und Activity Result Picker mit dem
 * PersonViewModel. Host-Callbacks melden Navigation und Snackbar-Anforderungen.
 * Das Scaffold berücksichtigt Systemleisten und IME.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonAdapter(
   viewModel: PersonViewModel,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onNavigateBack: (BackReason) -> Unit,
   imageFileStorage: IImageFileStorage = koinInject(),
   modifier: Modifier = Modifier,
) {
   val tag = "<-PersonAdapter"
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Der Adapter sammelt den UiState entsprechend seinem Lifecycle.
   // Die Operationen des ViewModels haben ihre eigene Lebensdauer.
   val personUiState by viewModel.stateFlow.collectAsStateWithLifecycle()

   // Das Formular zeigt die Rohwerte des Editors.
   val person = personUiState.form
   val loadFailure = personUiState.loadFailure

   // EffectHandler sammelt Effects während der Composition.
   // Die Host-Callbacks melden Navigation oder fordern eine Snackbar an.
   // Der lokale SnackbarHost zeigt den gemeinsamen Zustand an.
   EffectHandler(viewModel.effects) { personEffect ->
      when (personEffect) {
         is PersonEffect.ShowMessage -> onMessage(personEffect.message)
         is PersonEffect.ShowError -> onError(personEffect.message)
         is PersonEffect.NavigateBack -> onNavigateBack(personEffect.reason)
      }
   }

   // Der Adapter löst Fehlertexte für diejenigen Kameraoperationen auf,
   // die direkt in der Android-Kamerainteraktion fehlschlagen.
   val imageSaveError =
      stringResource(SharedR.string.error_image_save)

   val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()

   // Die Activity Result Handler bleiben auch während Laden,
   // Fehleranzeige und Speichern Teil der Composition, damit ausstehende
   // Ergebnisse ankommen können.
   GalleryPickerHandlerSingle(
      onImageSelected = { viewModel.onIntent(PersonIntent.GalleryImageSelected(it)) },
   ) { galleryActions ->
      CameraPickerHandler(
         imageFileStorage = imageFileStorage,
         onPhotoStored = { viewModel.onIntent(PersonIntent.CameraImageTaken(it)) },
         onError = { viewModel.onIntent(PersonIntent.ImageFailed(imageSaveError)) },
      ) { cameraActions ->
         // Der Busy-Zustand umfasst Dateivorbereitung und Bildbearbeitung.
         val imageBusy = personUiState.isEditingImages || cameraActions.isBusy
         // System Back sendet Cancel. Der Toolbar-Pfeil sendet
         // bei nutzbarem Formular Save.
         // Beim Bearbeiten von Bildern fängt der Adapter System Back ab.
         // Weitere Guards prüft das ViewModel.
         NavigationBackHandler(
            state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
            isBackEnabled = lifecycleState.isAtLeast(Lifecycle.State.RESUMED),
            onBackCompleted = {
               if (!imageBusy) viewModel.onIntent(PersonIntent.Cancel)
            },
         )

         Scaffold(
            modifier = modifier.fillMaxSize().imePadding(),
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
               TopAppBar(
                  navigationIcon = {
                     IconButton(
                        enabled = !personUiState.isSaving && !personUiState.isLoading && !imageBusy,
                        // Bei nutzbarem Formular fordert
                        // der Toolbar-Pfeil Save an.
                        // Bei Ladefehler kann der Editor stattdessen
                        // über Cancel verlassen werden.
                        onClick = {
                           viewModel.onIntent(if (loadFailure == null) PersonIntent.Save else PersonIntent.Cancel)
                        }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                           contentDescription = stringResource(if (loadFailure == null) R.string.action_save else R.string.action_back))
                     }
                  },
                  title = {
                     Text(text = stringResource(if (personUiState.isNew) R.string.person_create
                     else R.string.person_detail))
                  },
               )
            },
            snackbarHost = {
               if (isActiveDestination) {
                  SnackbarHost(hostState = snackbarHostState, modifier = Modifier.testTag("personSnackbarHost:${viewModel.personId}"))
               }
            },
         ) { innerPadding ->
            Box(
               modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding),
            ) {
               // Während des initialen Ladens erscheint
               // die Fortschrittsanzeige.
               if (personUiState.isLoading) {
                  CircularProgressIndicator(
                     modifier = Modifier.align(Alignment.TopCenter).size(64.dp),
                  )
               }
               // Ein Ladefehler ersetzt das Formular.
               // NotFound bietet das Verlassen an.
               // Failed ermöglicht Retry mit derselben ID und zeigt den Fehler
               // dauerhaft im UiState.
               else if (loadFailure != null) {
                  Column(
                     modifier = Modifier.fillMaxSize().padding(24.dp),
                     verticalArrangement = Arrangement.Center,
                     horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                     Text(
                        text = loadFailure.message,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 16.dp),
                     )
                     Button(enabled = !imageBusy, onClick = {
                        viewModel.onIntent(
                           if (loadFailure is PersonLoadFailure.NotFound) PersonIntent.Cancel
                           else PersonIntent.RetryLoad
                        )
                     }) {
                        Text(text = stringResource(
                           if (loadFailure is PersonLoadFailure.NotFound) R.string.action_back
                           else R.string.action_retry
                        ))
                     }
                  }
               }
               // Die folgende Verzweigung ist der bedienbare Formularzustand.
               else {
                  // Der Adapter übergibt die Werte und übersetzt
                  // Formulareingaben in Intents.
                  PersonScreen(
                     isNew = personUiState.isNew,
                     isLoading = personUiState.isLoading,
                     isSaving = personUiState.isSaving,
                     isEditingImages = imageBusy,
                     firstName = person.firstName,
                     onFirstNameChange = { viewModel.onIntent(PersonIntent.FirstNameChange(it)) },
                     lastName = person.lastName,
                     onLastNameChange = { viewModel.onIntent(PersonIntent.LastNameChange(it)) },
                     email = person.email,
                     onEmailChange = { viewModel.onIntent(PersonIntent.EmailChange(it)) },
                     phone = person.phone,
                     onPhoneChange = { viewModel.onIntent(PersonIntent.PhoneChange(it)) },
                     // Die UI zeigt die aktuelle Bildauswahl.
                     // Die Editor-Session verwaltet die Dateien.
                     imagePath = person.imagePath,
                     // Die deaktivierten Buttons ergänzen
                     // die Guards des ViewModels.
                     imageActionsEnabled = !personUiState.isSaving && !imageBusy,
                     // Der Activity Result Handler öffnet den Galerie-Picker.
                     onSelectPhoto = galleryActions.selectFromGallery,
                     // Der Activity Result Handler startet die Kameraaufnahme.
                     onTakePhoto = cameraActions.takePhoto,
                     // Das Delegate verarbeitet die Abwahl eines Bildes
                     // über das ViewModel.
                     // Neu hinzugekommene Dateien können sofort bereinigt
                     // werden. Originale bleiben bis zum Commit erhalten.
                     onRemovePhoto = { viewModel.onIntent(PersonIntent.RemoveImage(null)) },
                     // Save und Cancel werden als Intents an
                     // das ViewModel gemeldet.
                     onSave = { viewModel.onIntent(PersonIntent.Save) },
                     onCancel = { viewModel.onIntent(PersonIntent.Cancel) },
                     modifier = Modifier
                        .fillMaxSize().padding(horizontal = 16.dp)
                        .verticalScroll(rememberScrollState())
                  )
                  // Die Fortschrittsanzeige blockiert Eingaben in das Formular.
                  // Die Picker-Handler außerhalb dieses Inhalts
                  // bleiben komponiert.
                  if (personUiState.isSaving) {
                     Box(
                        modifier = Modifier
                           .matchParentSize()
                           .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                           .clickable(
                              interactionSource = remember { MutableInteractionSource() },
                              indication = null,
                              onClick = {},
                           ),
                        contentAlignment = Alignment.TopCenter,
                     ) {
                        CircularProgressIndicator(
                           modifier = Modifier.padding(top = 24.dp).size(64.dp),
                        )
                     }
                  }
               }
            }
         }
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation besitzt SnackbarHostState, Controller und dessen
 * CoroutineScope. Der Adapter besitzt das Screen-Scaffold mit TopAppBar
 * und SnackbarHost. Nur der aktive Navigationseintrag komponiert einen Host
 * für den gemeinsamen Zustand. Material 3 koordiniert Systemleisten
 * und den an die Tastatur angepassten Scaffold-Bereich. innerPadding wird
 * einmal angewendet und konsumiert; manuelle Abstandsformeln entfallen.
 * imePadding liegt am Scaffold. Das Formular scrollt innerhalb seines
 * Content-Bereichs. SavingOverlay und Interaktionssperre bleiben erhalten.
 * Gallery- und Camera-Handler bleiben auch bei Loading, LoadFailure und Saving
 * außerhalb der Content-Zweige komponiert.

 * Effects übergeben Meldungen und Navigation an Host-Callbacks.
 * Der Screen rendert Zustand und meldet Aktionen zurück,
 * ohne Snackbar- oder Navigationsverwaltung. Ein Scaffold
 * ist ein Layout-Container und keine Architekturgrenze.
 */
~~~

### Ziel – B1a, vollständige PersonAdapter.kt

~~~kotlin
package de.rogallab.mobile.ui.people.create_detail.comp

import androidx.compose.runtime.collectAsState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.shared.ui.images.ImagePickerHandlerSingle
import de.rogallab.mobile.ui.people.create_detail.BackReason
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.create_detail.PersonIntent
import de.rogallab.mobile.ui.people.create_detail.PersonLoadFailure
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import org.koin.compose.koinInject
import de.rogallab.mobile.shared.R as SharedR

/**
 * Verbindet Editorzustand, Effects und Activity Result Picker mit dem
 * PersonViewModel. Host-Callbacks melden Navigation und Snackbar-Anforderungen.
 * Das Scaffold berücksichtigt Systemleisten und IME.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonAdapter(
   viewModel: PersonViewModel,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onNavigateBack: (BackReason) -> Unit,
   imageFileStorage: IImageFileStorage = koinInject(),
   modifier: Modifier = Modifier,
) {
   val tag = "<-PersonAdapter"
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Der Adapter sammelt den UiState entsprechend seinem Lifecycle.
   // Die Operationen des ViewModels haben ihre eigene Lebensdauer.
   val personUiState by viewModel.stateFlow.collectAsStateWithLifecycle()

   // Das Formular zeigt die Rohwerte des Editors.
   val person = personUiState.form
   val loadFailure = personUiState.loadFailure

   // EffectHandler sammelt Effects während der Composition.
   // Die Host-Callbacks melden Navigation oder fordern eine Snackbar an.
   // Der lokale SnackbarHost zeigt den gemeinsamen Zustand an.
   EffectHandler(viewModel.effects) { personEffect ->
      when (personEffect) {
         is PersonEffect.ShowMessage -> onMessage(personEffect.message)
         is PersonEffect.ShowError -> onError(personEffect.message)
         is PersonEffect.NavigateBack -> onNavigateBack(personEffect.reason)
      }
   }

   // Der Adapter löst Fehlertexte für diejenigen Kameraoperationen auf,
   // die direkt in der Android-Kamerainteraktion fehlschlagen.
   val imageSaveError =
      stringResource(SharedR.string.error_image_save)

   val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()

   // Die Activity Result Handler bleiben auch während Laden,
   // Fehleranzeige und Speichern Teil der Composition, damit ausstehende
   // Ergebnisse ankommen können.
   ImagePickerHandlerSingle(
      imageFileStorage = imageFileStorage,
      onImageSelected = { viewModel.onIntent(PersonIntent.GalleryImageSelected(it)) },
      onImageCaptured = { viewModel.onIntent(PersonIntent.CameraImageTaken(it)) },
      onError = { viewModel.onIntent(PersonIntent.ImageFailed(imageSaveError)) },
   ) { galleryActions, cameraActions ->
      // Der Busy-Zustand umfasst Dateivorbereitung und Bildbearbeitung.
      val imageBusy = personUiState.isEditingImages || cameraActions.isBusy
      // System Back sendet Cancel. Der Toolbar-Pfeil sendet
      // bei nutzbarem Formular Save.
      // Beim Bearbeiten von Bildern fängt der Adapter System Back ab.
      // Weitere Guards prüft das ViewModel.
      NavigationBackHandler(
         state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
         isBackEnabled = lifecycleState.isAtLeast(Lifecycle.State.RESUMED),
         onBackCompleted = {
            if (!imageBusy) viewModel.onIntent(PersonIntent.Cancel)
         },
      )

      Scaffold(
         modifier = modifier.fillMaxSize().imePadding(),
         containerColor = MaterialTheme.colorScheme.surface,
         topBar = {
            TopAppBar(
               navigationIcon = {
                  IconButton(
                     enabled = !personUiState.isSaving && !personUiState.isLoading && !imageBusy,
                     // Bei nutzbarem Formular fordert
                     // der Toolbar-Pfeil Save an.
                     // Bei Ladefehler kann der Editor stattdessen
                     // über Cancel verlassen werden.
                     onClick = {
                        viewModel.onIntent(if (loadFailure == null) PersonIntent.Save else PersonIntent.Cancel)
                     }) {
                     Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(if (loadFailure == null) R.string.action_save else R.string.action_back))
                  }
               },
               title = {
                  Text(text = stringResource(if (personUiState.isNew) R.string.person_create
                  else R.string.person_detail))
               },
            )
         },
         snackbarHost = {
            if (isActiveDestination) {
               SnackbarHost(hostState = snackbarHostState, modifier = Modifier.testTag("personSnackbarHost:${viewModel.personId}"))
            }
         },
      ) { innerPadding ->
         Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding),
         ) {
            // Während des initialen Ladens erscheint
            // die Fortschrittsanzeige.
            if (personUiState.isLoading) {
               CircularProgressIndicator(
                  modifier = Modifier.align(Alignment.TopCenter).size(64.dp),
               )
            }
            // Ein Ladefehler ersetzt das Formular.
            // NotFound bietet das Verlassen an.
            // Failed ermöglicht Retry mit derselben ID und zeigt den Fehler
            // dauerhaft im UiState.
            else if (loadFailure != null) {
               Column(
                  modifier = Modifier.fillMaxSize().padding(24.dp),
                  verticalArrangement = Arrangement.Center,
                  horizontalAlignment = Alignment.CenterHorizontally,
               ) {
                  Text(
                     text = loadFailure.message,
                     style = MaterialTheme.typography.bodyLarge,
                     fontWeight = FontWeight.Bold,
                     modifier = Modifier.padding(bottom = 16.dp),
                  )
                  Button(enabled = !imageBusy, onClick = {
                     viewModel.onIntent(
                        if (loadFailure is PersonLoadFailure.NotFound) PersonIntent.Cancel
                        else PersonIntent.RetryLoad
                     )
                  }) {
                     Text(text = stringResource(
                        if (loadFailure is PersonLoadFailure.NotFound) R.string.action_back
                        else R.string.action_retry
                     ))
                  }
               }
            }
            // Die folgende Verzweigung ist der bedienbare Formularzustand.
            else {
               // Der Adapter übergibt die Werte und übersetzt
               // Formulareingaben in Intents.
               PersonScreen(
                  isNew = personUiState.isNew,
                  isLoading = personUiState.isLoading,
                  isSaving = personUiState.isSaving,
                  isEditingImages = imageBusy,
                  firstName = person.firstName,
                  onFirstNameChange = { viewModel.onIntent(PersonIntent.FirstNameChange(it)) },
                  lastName = person.lastName,
                  onLastNameChange = { viewModel.onIntent(PersonIntent.LastNameChange(it)) },
                  email = person.email,
                  onEmailChange = { viewModel.onIntent(PersonIntent.EmailChange(it)) },
                  phone = person.phone,
                  onPhoneChange = { viewModel.onIntent(PersonIntent.PhoneChange(it)) },
                  // Die UI zeigt die aktuelle Bildauswahl.
                  // Die Editor-Session verwaltet die Dateien.
                  imagePath = person.imagePath,
                  // Die deaktivierten Buttons ergänzen
                  // die Guards des ViewModels.
                  imageActionsEnabled = !personUiState.isSaving && !imageBusy,
                  // Der Activity Result Handler öffnet den Galerie-Picker.
                  onSelectPhoto = galleryActions.selectFromGallery,
                  // Der Activity Result Handler startet die Kameraaufnahme.
                  onTakePhoto = cameraActions.takePhoto,
                  // Das Delegate verarbeitet die Abwahl eines Bildes
                  // über das ViewModel.
                  // Neu hinzugekommene Dateien können sofort bereinigt
                  // werden. Originale bleiben bis zum Commit erhalten.
                  onRemovePhoto = { viewModel.onIntent(PersonIntent.RemoveImage(null)) },
                  // Save und Cancel werden als Intents an
                  // das ViewModel gemeldet.
                  onSave = { viewModel.onIntent(PersonIntent.Save) },
                  onCancel = { viewModel.onIntent(PersonIntent.Cancel) },
                  modifier = Modifier
                     .fillMaxSize().padding(horizontal = 16.dp)
                     .verticalScroll(rememberScrollState())
               )
               // Die Fortschrittsanzeige blockiert Eingaben in das Formular.
               // Die Picker-Handler außerhalb dieses Inhalts
               // bleiben komponiert.
               if (personUiState.isSaving) {
                  Box(
                     modifier = Modifier
                        .matchParentSize()
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                        .clickable(
                           interactionSource = remember { MutableInteractionSource() },
                           indication = null,
                           onClick = {},
                        ),
                     contentAlignment = Alignment.TopCenter,
                  ) {
                     CircularProgressIndicator(
                        modifier = Modifier.padding(top = 24.dp).size(64.dp),
                     )
                  }
               }
            }
         }
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation besitzt SnackbarHostState, Controller und dessen
 * CoroutineScope. Der Adapter besitzt das Screen-Scaffold mit TopAppBar
 * und SnackbarHost. Nur der aktive Navigationseintrag komponiert einen Host
 * für den gemeinsamen Zustand. Material 3 koordiniert Systemleisten
 * und den an die Tastatur angepassten Scaffold-Bereich. innerPadding wird
 * einmal angewendet und konsumiert; manuelle Abstandsformeln entfallen.
 * imePadding liegt am Scaffold. Das Formular scrollt innerhalb seines
 * Content-Bereichs. SavingOverlay und Interaktionssperre bleiben erhalten.
 * Gallery- und Camera-Handler bleiben auch bei Loading, LoadFailure und Saving
 * außerhalb der Content-Zweige komponiert.

 * Effects übergeben Meldungen und Navigation an Host-Callbacks.
 * Der Screen rendert Zustand und meldet Aktionen zurück,
 * ohne Snackbar- oder Navigationsverwaltung. Ein Scaffold
 * ist ein Layout-Container und keine Architekturgrenze.
 */
~~~

## 9. Vollständiger CarAdapter-Vergleich

### Ist – A5_02 CarAdapter.kt

[CarAdapter](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/cars/input_detail/comp/CarAdapter.kt)

~~~kotlin
package de.rogallab.mobile.ui.cars.input_detail.comp

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.R as SharedR
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.shared.ui.images.CameraPickerHandler
import de.rogallab.mobile.shared.ui.images.GalleryPickerHandlerMultiple
import de.rogallab.mobile.shared.ui.images.GalleryPickerHandlerSingle
import de.rogallab.mobile.ui.cars.input_detail.CarEffect
import de.rogallab.mobile.ui.cars.input_detail.CarLoadFailure
import de.rogallab.mobile.ui.cars.input_detail.CarIntent
import de.rogallab.mobile.ui.cars.input_detail.CarValidator
import de.rogallab.mobile.ui.cars.input_detail.CarViewModel
import de.rogallab.mobile.ui.cars.input_detail.MAX_CAR_IMAGE_COUNT
import de.rogallab.mobile.ui.people.create_detail.BackReason
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarAdapter(
   viewModel: CarViewModel,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onNavigateBack: (BackReason) -> Unit,
   validator: CarValidator = koinInject(),
   imageFileStorage: IImageFileStorage = koinInject(),
) {
   val carUiState by viewModel.stateFlow.collectAsStateWithLifecycle()
   val loadFailure = carUiState.loadFailure
   val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()

   EffectHandler(viewModel.effects) { effect ->
      when (effect) {
         is CarEffect.ShowMessage -> onMessage(effect.message)
         is CarEffect.ShowError -> onError(effect.message)
         is CarEffect.NavigateBack -> onNavigateBack(effect.reason)
      }
   }

   val imageCount = carUiState.form.imagePaths.size
   val remainingSlots = (MAX_CAR_IMAGE_COUNT - imageCount).coerceAtLeast(1)
   val canAddMoreImages = imageCount < MAX_CAR_IMAGE_COUNT
   val imageSaveError = stringResource(SharedR.string.error_image_save)

   // Die Picker-Handler bleiben auch beim Speichern Teil der Composition.
   GalleryPickerHandlerSingle(
      onImageSelected = { viewModel.onIntent(CarIntent.GalleryImagesSelected(listOf(it)))
      },
   ) { singleGalleryActions ->
      GalleryPickerHandlerMultiple(
         maxSelectionCount = remainingSlots.coerceAtLeast(2),
         onImagesSelected = { viewModel.onIntent(CarIntent.GalleryImagesSelected(it))
         },
      ) { multipleGalleryActions ->
         CameraPickerHandler(
            imageFileStorage = imageFileStorage,
            onPhotoStored = { viewModel.onIntent(CarIntent.CameraImageTaken(it))
            },
            onError = { viewModel.onIntent(CarIntent.ImageFailed(imageSaveError))
            },
         ) { cameraActions ->
            val imageBusy = carUiState.isEditingImages || cameraActions.isBusy

            // Der Handler fängt System Back während laufender Arbeit ab,
            // damit NavDisplay keinen Pop ausführt.
            NavigationBackHandler(
               state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
               isBackEnabled = lifecycleState.isAtLeast(Lifecycle.State.RESUMED),
               onBackCompleted = {
                  if (!imageBusy) viewModel.onIntent(CarIntent.Cancel)
               },
            )

            // Das lokale Scaffold berücksichtigt Insets und zeigt im aktiven
            // Entry die Snackbar an.
            Scaffold(
               modifier = Modifier.fillMaxSize().imePadding(),
               containerColor = MaterialTheme.colorScheme.surface,
               topBar = {
                  TopAppBar(
                     title = {
                        Text(stringResource(
                              if (carUiState.isNew) R.string.car_create_title else R.string.car_edit_title
                        ))
                     },
                     navigationIcon = {
                        IconButton(
                           enabled = !carUiState.isLoading && !carUiState.isSaving && !imageBusy,
                           onClick = {
                              if (!imageBusy) {
                                 viewModel.onIntent(
                                    if (loadFailure == null) CarIntent.Save else CarIntent.Cancel
                                 )
                              }
                           },
                        ) {
                           Icon(
                              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                              contentDescription = stringResource(
                                 if (loadFailure == null) R.string.action_save else R.string.action_back
                              ),
                           )
                        }
                     },
                  )
               },
               snackbarHost = {
                  if (isActiveDestination) {
                     SnackbarHost(snackbarHostState, modifier = Modifier.testTag("snackbarHost"))
                  }
               },
            ) { innerPadding ->
               val contentModifier = Modifier.fillMaxSize()
                  .padding(innerPadding).consumeWindowInsets(innerPadding)
               if (carUiState.isLoading) {
                  Box(modifier = contentModifier, contentAlignment = Alignment.TopCenter) {
                     CircularProgressIndicator(modifier = Modifier.size(64.dp))
                  }
               } else if (loadFailure != null) {
                  Column(
                     modifier = contentModifier.padding(24.dp),
                     verticalArrangement = Arrangement.Center,
                     horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                     Text(text = loadFailure.message)
                     Button(
                        enabled = !imageBusy,
                        onClick = {
                           viewModel.onIntent(
                              if (loadFailure is CarLoadFailure.NotFound) CarIntent.Cancel
                              else CarIntent.RetryLoad
                           )
                        },
                     ) {
                        Text(stringResource(
                              if (loadFailure is CarLoadFailure.NotFound) R.string.action_back
                              else R.string.action_retry
                        ))
                     }
                  }
               } else {
                  CarScreen(
                     carUiState = carUiState,
                     validator = validator,
                     isCameraBusy = cameraActions.isBusy,
                     onSelectImages = {
                        if (!imageBusy && canAddMoreImages) {
                           if (remainingSlots == 1) singleGalleryActions.selectFromGallery()
                           else multipleGalleryActions.selectFromGallery()
                        }
                     },
                     onTakePhoto = {
                        if (!imageBusy && canAddMoreImages) cameraActions.takePhoto()
                     },
                     onIntent = viewModel::onIntent,
                     modifier = contentModifier
                        .padding(horizontal = 16.dp)
                        .verticalScroll(rememberScrollState()),
                  )
               }
            }
         }
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation hält Navigation, gemeinsamen Snackbar-State und
 * Controller-Scope. Dieser Adapter besitzt Scaffold, Standard-Insets, Toolbar
 * und aktiven Host. imePadding gilt für das gesamte Scaffold; Formular und
 * Snackbar bleiben oberhalb der Tastatur. innerPadding wird einmal angewendet
 * und konsumiert und direkt an den Screen gegeben. Boxen bleiben nur für
 * zentrierte Fortschrittsanzeigen erhalten. Fachliche Effects, Closing-Guards,
 * Picker und Bildsessions behalten ihre Aufgaben. Ein Hostwechsel startet
 * den Snackbar-Timeout erneut; Queue und Actions bleiben zentral.
 */
~~~

### Ziel – B2a, vollständige CarAdapter.kt

~~~kotlin
package de.rogallab.mobile.ui.cars.input_detail.comp

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.R as SharedR
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.shared.ui.images.ImagePickerHandlerMultiple
import de.rogallab.mobile.ui.cars.input_detail.CarEffect
import de.rogallab.mobile.ui.cars.input_detail.CarLoadFailure
import de.rogallab.mobile.ui.cars.input_detail.CarIntent
import de.rogallab.mobile.ui.cars.input_detail.CarValidator
import de.rogallab.mobile.ui.cars.input_detail.CarViewModel
import de.rogallab.mobile.ui.cars.input_detail.MAX_CAR_IMAGE_COUNT
import de.rogallab.mobile.ui.people.create_detail.BackReason
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarAdapter(
   viewModel: CarViewModel,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onNavigateBack: (BackReason) -> Unit,
   validator: CarValidator = koinInject(),
   imageFileStorage: IImageFileStorage = koinInject(),
) {
   val carUiState by viewModel.stateFlow.collectAsStateWithLifecycle()
   val loadFailure = carUiState.loadFailure
   val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()

   EffectHandler(viewModel.effects) { effect ->
      when (effect) {
         is CarEffect.ShowMessage -> onMessage(effect.message)
         is CarEffect.ShowError -> onError(effect.message)
         is CarEffect.NavigateBack -> onNavigateBack(effect.reason)
      }
   }

   val imageSaveError = stringResource(SharedR.string.error_image_save)

   // Die Picker-Handler bleiben auch beim Speichern Teil der Composition.
   ImagePickerHandlerMultiple(
      imageFileStorage = imageFileStorage,
      selectedImageCount = carUiState.form.imagePaths.size,
      maxImages = MAX_CAR_IMAGE_COUNT,
      onImagesSelected = { viewModel.onIntent(CarIntent.GalleryImagesSelected(it)) },
      onImageCaptured = { viewModel.onIntent(CarIntent.CameraImageTaken(it)) },
      onError = { viewModel.onIntent(CarIntent.ImageFailed(imageSaveError)) },
   ) { galleryActions, cameraActions ->
      val imageBusy = carUiState.isEditingImages || cameraActions.isBusy

      // Der Handler fängt System Back während laufender Arbeit ab,
      // damit NavDisplay keinen Pop ausführt.
      NavigationBackHandler(
         state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
         isBackEnabled = lifecycleState.isAtLeast(Lifecycle.State.RESUMED),
         onBackCompleted = {
            if (!imageBusy) viewModel.onIntent(CarIntent.Cancel)
         },
      )

      // Das lokale Scaffold berücksichtigt Insets und zeigt im aktiven
      // Entry die Snackbar an.
      Scaffold(
         modifier = Modifier.fillMaxSize().imePadding(),
         containerColor = MaterialTheme.colorScheme.surface,
         topBar = {
            TopAppBar(
               title = {
                  Text(stringResource(
                        if (carUiState.isNew) R.string.car_create_title else R.string.car_edit_title
                  ))
               },
               navigationIcon = {
                  IconButton(
                     enabled = !carUiState.isLoading && !carUiState.isSaving && !imageBusy,
                     onClick = {
                        if (!imageBusy) {
                           viewModel.onIntent(
                              if (loadFailure == null) CarIntent.Save else CarIntent.Cancel
                           )
                        }
                     },
                  ) {
                     Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(
                           if (loadFailure == null) R.string.action_save else R.string.action_back
                        ),
                     )
                  }
               },
            )
         },
         snackbarHost = {
            if (isActiveDestination) {
               SnackbarHost(snackbarHostState, modifier = Modifier.testTag("snackbarHost"))
            }
         },
      ) { innerPadding ->
         val contentModifier = Modifier.fillMaxSize()
            .padding(innerPadding).consumeWindowInsets(innerPadding)
         if (carUiState.isLoading) {
            Box(modifier = contentModifier, contentAlignment = Alignment.TopCenter) {
               CircularProgressIndicator(modifier = Modifier.size(64.dp))
            }
         } else if (loadFailure != null) {
            Column(
               modifier = contentModifier.padding(24.dp),
               verticalArrangement = Arrangement.Center,
               horizontalAlignment = Alignment.CenterHorizontally,
            ) {
               Text(text = loadFailure.message)
               Button(
                  enabled = !imageBusy,
                  onClick = {
                     viewModel.onIntent(
                        if (loadFailure is CarLoadFailure.NotFound) CarIntent.Cancel
                        else CarIntent.RetryLoad
                     )
                  },
               ) {
                  Text(stringResource(
                        if (loadFailure is CarLoadFailure.NotFound) R.string.action_back
                        else R.string.action_retry
                  ))
               }
            }
         } else {
            CarScreen(
               carUiState = carUiState,
               validator = validator,
               isCameraBusy = cameraActions.isBusy,
               onSelectImages = {
                  if (!imageBusy) galleryActions.selectFromGallery()
               },
               onTakePhoto = {
                  if (!imageBusy) cameraActions.takePhoto()
               },
               onIntent = viewModel::onIntent,
               modifier = contentModifier
                  .padding(horizontal = 16.dp)
                  .verticalScroll(rememberScrollState()),
            )
         }
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation hält Navigation, gemeinsamen Snackbar-State und
 * Controller-Scope. Dieser Adapter besitzt Scaffold, Standard-Insets, Toolbar
 * und aktiven Host. imePadding gilt für das gesamte Scaffold; Formular und
 * Snackbar bleiben oberhalb der Tastatur. innerPadding wird einmal angewendet
 * und konsumiert und direkt an den Screen gegeben. Boxen bleiben nur für
 * zentrierte Fortschrittsanzeigen erhalten. Fachliche Effects, Closing-Guards,
 * Picker und Bildsessions behalten ihre Aufgaben. Ein Hostwechsel startet
 * den Snackbar-Timeout erneut; Queue und Actions bleiben zentral.
 */
~~~



## 10. Quantitative Vorher-Nachher-Auswertung

`Phys` zählt alle physischen Zeilen einschließlich Kommentaren und Leerzeilen. `K` zählt Zeilen, die mindestens einen Kotlin-Token außerhalb von Kommentaren und Whitespace enthalten. Gezählt wurde mit dem lokalen KotlinLexer 2.5.0. Grundlage sind jeweils vollständige Dateien. Die Zielwerte sind Messungen der Markdown-Entwürfe einschließlich Imports und KDoc. Sie beziehen sich auf die gezeigten Fassungen und belegen keine erfolgreich kompilierte Integration. Die Zahlen ohne A5_13 erfassen die unmittelbar untersuchten Verbraucher und die Zahlen mit A5_13 zusätzlich dessen zwei tatsächlich vorhandene Editoren.

### A1 – Reject-Vertrag

| Komponente | Ist Phys/K | Ziel Phys/K | Differenz Ziel − Ist | Bewertung |
| --- | --- | --- | --- | --- |
| A4_01 PersonViewModel | 349/242 | 347/240 | -2/-2 | Nur Reject-Zweig |
| A5_01 PersonViewModel | 349/242 | 347/240 | -2/-2 | Nur Reject-Zweig |
| A5_02 PersonViewModel | 329/263 | 328/262 | -1/-1 | Nur Reject-Zweig |
| A5_02 CarViewModel | 365/285 | 364/284 | -1/-1 | Nur Reject-Zweig |
| A5_10 PersonViewModel | 331/243 | 329/241 | -2/-2 | Nur Reject-Zweig |
| A5_13 PersonViewModel | 325/269 | 324/268 | -1/-1 | Spätere Übertragung |
| A5_13 CarViewModel | 361/294 | 360/293 | -1/-1 | Spätere Übertragung |
| IImageEditDelegate | 31/10 | 32/10 | +1/0 | Shared |
| ImageEditDelegate | 138/107 | 144/113 | +6/+6 | Shared |

### A2 – Suspendierende Extension

| Komponente | Ist Phys/K | Ziel Phys/K | Differenz Ziel − Ist | Bewertung |
| --- | --- | --- | --- | --- |
| A4_01 PersonViewModel | 349/242 | 346/239 | -3/-3 | Operation und Aufrufe |
| A5_01 PersonViewModel | 349/242 | 346/239 | -3/-3 | Operation und Aufrufe |
| A5_02 PersonViewModel | 329/263 | 328/262 | -1/-1 | Operation und Aufrufe |
| A5_02 CarViewModel | 365/285 | 364/284 | -1/-1 | Operation und Aufrufe |
| A5_10 PersonViewModel | 331/243 | 326/240 | -5/-3 | Operation und Aufrufe |
| A5_13 PersonViewModel | 325/269 | 325/269 | 0/0 | Spätere Übertragung |
| A5_13 CarViewModel | 361/294 | 361/294 | 0/0 | Spätere Übertragung |
| runImageChange.kt | 0/0 | 21/14 | +21/+14 | Shared |

In A5_01 schrumpft `changeImages` isoliert von 26/26 auf 22/22. Bei A5_02 Car sind es 24/24 auf 22/22. Der neue Import und die Umstellung der Aufrufe gehören zur Bilanz der vollständigen Dateien. Die maximale Tiefe von `changeImages` bleibt in beiden Fällen bei fünf geschweiften Blöcken ab Funktionsrumpf.

### B1a und B2a – Picker-Integration

| Komponente | Ist Phys/K | Ziel Phys/K | Differenz Ziel − Ist | Bewertung |
| --- | --- | --- | --- | --- |
| A4_01 PersonAdapter | 288/210 | 284/206 | -4/-4 | 8 → 7 geschweifte Blöcke |
| A5_01 PersonAdapter | 288/210 | 284/206 | -4/-4 | 8 → 7 geschweifte Blöcke |
| A5_02 PersonAdapter | 262/235 | 255/228 | -7/-7 | 7 → 6 geschweifte Blöcke |
| A5_02 CarAdapter | 219/194 | 201/176 | -18/-18 | 8 → 6 geschweifte Blöcke |
| A5_10 PersonAdapter | 289/210 | 285/206 | -4/-4 | 8 → 7 geschweifte Blöcke |
| A5_13 PersonAdapter | 233/222 | 229/218 | -4/-4 | 7 → 6 geschweifte Blöcke |
| A5_13 CarAdapter | 199/177 | 185/163 | -14/-14 | 8 → 6 geschweifte Blöcke |
| ImagePickerHandlerSingle.kt | 0/0 | 30/24 | +30/+24 | Shared |
| ImagePickerHandlerMultiple.kt | 0/0 | 53/46 | +53/+46 | Shared |

Die Tiefe zählt lexikalisch geöffnete geschweifte Blöcke im vollständigen Kotlin-Quelltext. Zusätzlich sinkt die Launcher-Verschachtelung an der Aufrufstelle bei Person von zwei auf einen Content-Slot und bei Car von drei auf einen. In Shared erreicht B1a Tiefe drei und B2a Tiefe sechs einschließlich Action-Lambdas, `when` und Capacity-Guard. Bei A1 und A2 ändert sich die maximale Gesamttiefe der ViewModels nicht. A5_01 bleibt bei sechs, A5_02 Car bei sieben. Anzahl der benannten App-Funktionen bleibt in allen Entwürfen konstant. A5_01 PersonViewModel enthält 14, A5_02 CarViewModel 15, die beiden Referenzadapter jeweils eine. Von den Bildfunktionen bleiben `changeImagePath(s)`, `beginImageChange`, `changeImages`, `storeGalleryImage(s)`, `storeCameraImage` und `removeImage` jeweils als sechs benannte Funktionen sichtbar. Init, Save und Cancel liegen weiterhin im selben ViewModel.

| Variante | Neue öffentliche Shared-Funktionen | Neue Klassen / Kotlin-Interfaces | Parameter der betroffenen öffentlichen API | Zusätzliche fachliche Callbacks / entfallende App-Funktionen |
| --- | --- | --- | --- | --- |
| A1 | 0 | 0 / 0 | `rejectCamera` weiterhin 1 | 0 / 0 |
| A2 | 1 | 0 / 0 | 1 suspendierende Operation plus Extension-Receiver | 0 / 0 |
| B1a | 1 | 0 / 0 | 5 inkl. 3 Ergebnis-/Fehler-Callbacks und Slot mit 2 Actions | 0 / 0 |
| B2a | 1 | 0 / 0 | 7 inkl. 2 Kapazitätswerten, 3 Callbacks und Slot mit 2 Actions | 0 / 0 |

A2 übernimmt die bereits lokal übergebene Operation und führt keinen zweiten Ergebnis-Callback ein. B1a und B2a verwenden die vorhandenen Callback-Signaturen. B2a baut intern zwei Aufruf-Lambdas für die kapazitätsabhängigen Actions. Die App übergibt die Kapazitätsinformationen, die ihr bereits aus Formular und Limit vorliegen. B1b und B2b würden den Slot auf einen Wertparameter verkürzen und dafür einen neuen öffentlichen Werttyp mit zwei Properties einführen. Die Alternativen bleiben bei dieser API-Gegenüberstellung, da sie die Zahl der Launcher und fachlichen Callbacks gleich lassen.

### Netto über vorhandene Verbraucher

| Variante | Umfang | App-Dateien | App Δ Phys/K | Shared Δ Phys/K | Netto Δ Phys/K |
| --- | --- | --- | --- | --- | --- |
| A1 | Ohne A5_13 | 5 | -8/-8 | +7/+6 | -1/-2 |
| A1 | Mit A5_13 | 7 | -10/-10 | +7/+6 | -3/-4 |
| A2 | Ohne A5_13 | 5 | -13/-11 | +21/+14 | +8/+3 |
| A2 | Mit A5_13 | 7 | -13/-11 | +21/+14 | +8/+3 |
| B1a | Ohne A5_13 | 4 | -19/-19 | +30/+24 | +11/+5 |
| B1a | Mit A5_13 | 5 | -23/-23 | +30/+24 | +7/+1 |
| B2a | Ohne A5_13 | 1 | -18/-18 | +53/+46 | +35/+28 |
| B2a | Mit A5_13 | 2 | -32/-32 | +53/+46 | +21/+14 |

Die Varianten sind einzeln bilanziert. Bei A1 und A2 beziehen sich Einsparungen auf dieselben ViewModels. B1a und B2a wirken auf getrennte Adaptergruppen. Unter den hier empfohlenen Maßnahmen entstehen für B1a im unmittelbaren Umfang netto **11/5 zusätzliche Zeilen**. Der Nutzen ist der direktere Einstieg in die Adapter. Mit späterer Person-Übertragung auf A5_13 sind es netto **7/1 zusätzliche Zeilen**.

## 11. Didaktische Gegenüberstellung

| Variante | Lesefluss im vollständigen Code | Technischer Vertrag | Beurteilung |
| --- | --- | --- | --- |
| A1 | Die lokale Kamera-Funktion wird um ein bis zwei Zeilen kürzer. Die sichtbare Weiche zwischen Accept und Reject bleibt. | Ein aktiver Kontext nach Cleanup wird Teil des Delegate-Vertrags. Das betrifft auch bekannte oder leere Pfade und Test-Doubles. | Für die geringe Vereinfachung hat die geänderte Cancellation-Grenze zu viel Gewicht. |
| A2 | Dieselbe Tiefe. `onSuccess`, `onFailure`, Formularprojektion und Busy-`finally` bleiben im ViewModel. Beim Lesen eines Imports muss zusätzlich der Receiver-Typ der Lambda nachvollzogen werden. | Ein gemeinsamer technischer Check vor und nach Suspension wäre zentral prüfbar. Die Operation erhält weiterhin `ImageChange` einschließlich Teilerfolg. | Im Referenzcode war die Abfolge bereits direkt sichtbar. Die Extension spart über alle sieben Editoren weniger Zeilen, als sie selbst einführt. |
| B1a | Danach folgt auf die drei Result-Callbacks direkt der Adapterinhalt mit Busy, Back, Scaffold und Screen. | Der kombinierte Slot verwendet die beiden bestehenden Actions und deren bestehenden Callback-Pfad. | Für Single-Image ist die technische Grenze sofort erkennbar. Eine öffentliche Composable erklärt die zwei Launcher als zusammengehörige Infrastruktur. |
| B2a | Car gewinnt zwei Ebenen im Adapter, die Entscheidung für Einzel- oder Mehrfachauswahl ist anschließend in Shared zu lesen. | UI-Kapazität, Grenzwerte des Launchers und verbindliches Session-Limit müssen gemeinsam erklärt und getestet werden. | Der vollständige Entwurf zeigt den möglichen Gewinn. Für die heute zwei Car-Verbraucher ist der zusätzliche Vertrag zu groß. |
| B1b/B2b | Ein Wertparameter im Slot, anschließend Zugriff über zwei Properties. | Ein weiterer öffentlich benannter Typ für die bereits bekannten Actions. | Die vorhandenen Typen vermitteln die zwei Eingabewege direkt. |

`beginImageChange` ist token-identisch, setzt aber ein fachliches Invariant atomar im synchronen Intent-Pfad durch. Der Guard liest Loading, Saving, Image-Busy, Load-Failure und Closing zusammen und schreibt unmittelbar Image-Busy. Eine zustandslose Funktion mit fünf Boolean- oder nullable-Parametern würde eine Bedingung verschieben und die Reihenfolge zwischen Prüfung, State-Update und Start auseinanderziehen. Der Entwurf lässt auch den Kamera-Reject-Entscheid am Quell-Intent sichtbar. Bei Car unterscheidet der App-Code zusätzlich zwischen Bild- und Textbearbeitung. [PersonViewModel](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt) · [CarViewModel](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/cars/input_detail/CarViewModel.kt)

Single projiziert eine vorhandene Liste auf `firstOrNull()`. Multiple übernimmt ihre Reihenfolge und entfernt über den konkreten Pfad. `paths == null` bewahrt den bisherigen Formularwert. `emptyList()` leert die Auswahl. Teilerfolge übernehmen die nutzbaren Pfade, bevor die Fehlermeldung entsteht. A2 gibt diese Unterscheidungen unverändert in `Result<ImageChange>` weiter. CANCEL räumt über dieselbe Session auf, SAVE bleibt am lokalen Use Case und an der vom Editor verwendeten Session. Das erklärt den MVI-Ablauf in der App, während die Picker selbst auf technische Ereignisse beschränkt bleiben. [ImageChange](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/ImageChange.kt)

## 12. Übertragbarkeit auf weitere Apps

| Verbraucher | Aufruf und fachliche Abweichung |
| --- | --- |
| A4_01 Person | A5_01 und A4_01 haben hier byte-identische Ist-Dateien für ViewModel und Adapter. Die B1a-Aufrufstelle aus Abschnitt 8 passt vollständig. A1 und A2 nutzen die jeweils identische Person-Fassung. Shared Room und lokale fachliche Datenverarbeitung bleiben Teil der App. |
| A5_02 Person | Dieselben drei Picker-Callbacks wie A5_01. Die bestehende Detail-UI, Back-Behandlung und Snackbar-Integration stehen im lokalen Slot. A2 nutzt dieselbe Single-Projektion. Bei A1 entfällt nur die lokale Result-Cancellation-Prüfung im Reject-Fehlerzweig. |
| A5_10 Person | B1a nimmt denselben technischen Aufruf auf. Das ViewModel schützt bereits persistierte Remote-Referenzen über seinen Ladepfad. Upload, URL-/Datei-Zuordnung, Save und REST-Fehlergrenzen bleiben bei den vorhandenen Komponenten. A2 greift erst nach der Erzeugung der lokalen Session. |
| A5_13 Person | Der Signaturabgleich ergibt dieselbe B1a-Verwendung. Lokale Screen- und Snackbar-Struktur bleiben im Slot. A1 und A2 sind technisch übertragbar, mit eigenen Prüfungen an der lokalen Navigation und am REST-Editor. |
| A5_13 Car | B2a kann dieselben vorhandenen Gallery-/Camera-Ereignisse und dieselbe Car-Grenze verwenden. Die lokale Mehrbild-Liste wird unverändert an die App weitergereicht. Die REST-Aufrufe und die NavHost-Struktur sind kein Teil des Entwurfs. |

[A4_01 PersonAdapter](../../A4_01_ImagePicker/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt) · [A5_02 PersonAdapter](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt) · [A5_10 PersonAdapter](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt) · [A5_13 PersonAdapter](../../A5_13_UsedCarsRetrofit/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt) · [A5_13 CarAdapter](../../A5_13_UsedCarsRetrofit/src/main/java/de/rogallab/mobile/ui/cars/input_detail/comp/CarAdapter.kt)

Diese Ausschnitte zeigen die Callback-Argumente an den vorgesehenen Aufrufstellen. Der jeweilige Content-Slot in der App verarbeitet weiterhin `galleryActions` und `cameraActions`. Für A4_01, A5_02 Person, A5_10 und A5_13 Person übernimmt der Aufruf dieselben Argumente wie Abschnitt 8.

~~~kotlin
ImagePickerHandlerSingle(
   imageFileStorage = imageFileStorage,
   onImageSelected = { viewModel.onIntent(PersonIntent.GalleryImageSelected(it)) },
   onImageCaptured = { viewModel.onIntent(PersonIntent.CameraImageTaken(it)) },
   onError = { viewModel.onIntent(PersonIntent.ImageFailed(imageSaveError)) },
   content = content,
)
~~~

`content` steht hier für den jeweiligen vorhandenen Adapterinhalt mit der Signatur `@Composable (GalleryPickerActions, CameraPickerActions) -> Unit`. Für A5_13 Car vergleicht der Entwurf die folgende Argumentliste mit dem vollständigen A5_02-Car-Adapter in Abschnitt 9.

~~~kotlin
ImagePickerHandlerMultiple(
   imageFileStorage = imageFileStorage,
   selectedImageCount = carUiState.form.imagePaths.size,
   maxImages = MAX_CAR_IMAGE_COUNT,
   onImagesSelected = { viewModel.onIntent(CarIntent.GalleryImagesSelected(it)) },
   onImageCaptured = { viewModel.onIntent(CarIntent.CameraImageTaken(it)) },
   onError = { viewModel.onIntent(CarIntent.ImageFailed(imageSaveError)) },
   content = content,
)
~~~

Bei A2 wechseln die Person-Aufrufe aller fünf Editoren zu `changeImages { importGallery(listOf(uri)) }`, `changeImages { acceptCamera(path) }` und `changeImages { remove(path) }`. Der Car-Aufruf reicht die bereits vorhandene Liste als `changeImages { importGallery(uris) }` weiter. A1 betrifft bei beiden Car-Implementierungen lediglich den Reject-Zweig. Der vorher dort fehlende Active-Check nach Cleanup würde dann am Shared-Delegate wirksam. In keiner Variante ändert sich das Koin-Wiring. Die gemeinsame Session innerhalb eines Editors und ihre Trennung zwischen Visits folgen weiter aus der vorhandenen Erzeugung pro Entry. [A5_02 PersonViewModel](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt) · [A5_10 PersonViewModel](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt) · [A5_13 CarViewModel](../../A5_13_UsedCarsRetrofit/src/main/java/de/rogallab/mobile/ui/cars/input_detail/CarViewModel.kt)

## 13. Erforderliche Tests und Plausibilitätsprüfung

| Variante | Bereits vorhandene Prüfanker | Nachweis bei einer späteren Umsetzung |
| --- | --- | --- |
| B1a / Shared | `PickerHandlersInstrumentedTest` prüft Actions und Camera-Fehler mit Busy-Reset. `PickerResultsInstrumentedTest` prüft Erfolg, Abbruch und Cleanup an konkreten Handlern. | Kombinierten Slot in einer Compose-Test-Activity mit kontrollierter ActivityResultRegistry prüfen. Beide Launcher ansprechen, Callback während eines laufenden Requests ersetzen, Recomposition zwischen Launch und Zustellung auslösen und einmalige Weitergabe belegen. Camera-Action während Vorbereitung und Verarbeitung beobachten. Pending-Pfad bei Activity-Neuerstellung und anschließender Ergebniszustellung prüfen. Ein Camera-Fehler muss im aktuellen `onError` ankommen. |
| B1a / App | `GalleryImageIntegrationTest` in A5_01 und A4_01 prüft Übernahme einer echten URI in eine lesbare private Datei. `PersonViewModelCoordinationTest`, `PersonBackEffectTest` und `PersonDependencyInjectionTest` prüfen verschiedene Ebenen. | Die aktive App-Integration muss über den neuen Slot dieselben Intents liefern. Unter Lade-/Fehler-/Formularwechsel bereits registrierte Launcher und verspätete Camera-Ergebnisse abdecken. Vorhandene Save-/Cancel-, Back- und Session-Tests behalten. Ein echter Gesture-Test muss abgebrochenes von abgeschlossenem Predictive Back unterscheiden. Der Picker allein kann diesen Nachweis nicht erbringen. |
| A1, falls später verfolgt | Lokale Coordination- und Image-Tests decken angenommenes und verspätetes Ergebnis ab. | Shared mit kontrolliertem Lösch-Gate prüfen. Frischer abgelehnter Pfad höchstens einmal löschen, bereits übernommener Pfad bleibt geschützt, auch bei gleicher Callback-Identität. Geworfene und in `Result` transportierte Cancellation weitergeben. Bei Abbruch während Cleanup den Löschversuch abschließen und keinen fachlichen Fehler emittieren. App-Tests auf passende Fakes und Fehler nach Closing prüfen. |
| A2, falls später verfolgt | `PersonViewModelImageTest` prüft Import/Fehler/Cancel. `CarViewModelImageTest` prüft Busy, konkurrierende Operationen, Teilimporte, Closing und Save-Reihenfolge. | Shared mit kontrolliertem Suspend-Punkt prüfen. Cancellation vor Start, nach Suspension, geworfen sowie in `Result` transportiert. `null`, `emptyList()`, geordnete Liste und `failedImports` müssen unverändert passieren. App-Tests behalten synchrones Flag, `finally`, UI-Projektion, Save/Cancel und Effects. |
| B2a, falls später verfolgt | `PickerHandlersInstrumentedTest` prüft den bestehenden konfigurierten Multiple-Launcher. | Bei 0, 1, 2 und voller anfänglicher Kapazität Routing und Camera-Action prüfen. Nach Launch Kapazität ändern, Result an den weiterhin stabil registrierten Launcher liefern und Reihenfolge der URIs erhalten. Delegate-Tests bleiben für das tatsächliche Limit zuständig. |

[Shared Picker-Handler-Tests](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/images/PickerHandlersInstrumentedTest.kt) · [Shared Picker-Ergebnistests](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/images/PickerResultsInstrumentedTest.kt) · [A5_01 Gallery-Integration](../../A5_01_PeopleRoom3/src/androidTest/java/de/rogallab/mobile/ui/people/create_detail/GalleryImageIntegrationTest.kt) · [A5_01 Session-DI](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonDependencyInjectionTest.kt) · [A5_02 Car-Bildtests](../../A5_02_UsedCarsRoom3/src/test/java/de/rogallab/mobile/ui/cars/input_detail/CarViewModelImageTest.kt)

Die Entwürfe wurden statisch gegen die vorhandenen APIs geprüft. `IImageEditDelegate` liefert `Result<ImageChange>` für Import, Accept und Remove und `Result<Unit>` für Reject. Die suspendierende Receiver-Lambda kann auf dem übergebenen Delegate aufgerufen werden. Der A2-Car-Ausschnitt benötigt denselben `runImageChange`-Import wie der vollständige PersonViewModel. Die Compose-Handler verwenden dieselbe `IImageFileStorage`-Instanz und liefern die vorhandenen Action-Typen. `CameraPickerActions` ist eine Data Class, deren `copy` das Busy-Flag im Mehrbild-Entwurf erhält. Die Lexer-Prüfung ergab für die vollständigen Dateien ausgewogene Klammern und keine ungültigen Tokens. Build, Compilerlauf und Tests fanden in AP 10.2h.1 nicht statt.

## 14. Empfehlungen für AP 10.2i

**ViewModels. A1 und A2 zurückstellen.** A1 verschiebt eine Cancellation-Grenze und setzt dadurch einen stärkeren Vertrag für alle Delegate-Implementierungen und Fakes voraus. A2 hat einen testbaren technischen Kern, führt für die geringe Einsparung aber einen weiteren suspendierenden Aufrufpfad ein. Die vollständigen Referenz-ViewModels zeigen verständlich, wo die App den Busy-Guard setzt, ein Bildresult auswertet und den Editor abschließt. Das akzeptierte `deleteImageBestEffort()` bleibt eine eigenständige Maßnahme.

**Picker. B1a für Single-Image empfehlen.** Zuerst den kombinierten Slot in Shared und seine Ergebnis- und Recomposition-Prüfungen ergänzen. Danach A5_01 und A4_01 gemeinsam auf dieselbe Fassung bringen. Für A5_02 Person und A5_10 folgt die Übernahme nach dem Nachweis von Busy, Ergebniszustellung und unveränderter Back-Koordination. B2a sowie der neue gebündelte Action-Typ bleiben zurückgestellt. A5_13 bleibt ein späterer Verbraucher. Sein REST- und Navigationsstand wird dafür in diesem Arbeitspaket nicht modernisiert.

## 15. Git-Abschlusskontrolle

Branch und HEAD stimmen mit der Erfassung vor Beginn überein (`develop/navigation3`, `a9162bdc3f961960bda99b9ded592b5273903988`). `git status --short`, `git diff --stat`, `git diff --check` und `git log -3 --oneline` wurden ausgeführt. `git diff --check` endete ohne Befund. Der vorbestehende Diffstat für versionierte Dateien beträgt unverändert 59 Dateien, 1.454 Einfügungen und 1.913 Löschungen. Die letzten drei Commits sind `a9162bdc`, `6d9ec505` und `4cfb9ffc`.

Der Abgleich der Git-Diffs, Statusdaten und Dateiinhalte ergibt bei allen 76 vorbestehenden Pfaden dieselben Werte. Shared, sämtliche Apps, sämtliche Tests, AGENTS.md und die Berichte AP 10.1, AP 10.2 und AP 10.2h sind gegenüber dem Beginn dieses Arbeitspakets unverändert. `PPT_Folien/` blieb unangetastet und weiterhin vorhanden. Ausschließlich dieser unversionierte Entwurfsbericht wurde erstellt. Es gab keinen Commit, Push, Merge, Tag oder Branchwechsel.
