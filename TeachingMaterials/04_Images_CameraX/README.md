# Bilder, Kamera und Berechtigungen

Referenz: [A4_01_ImagePicker](../../A4_01_ImagePicker/readme401_ger.md) und [A4_02_CameraXPermissions](../../A4_02_CameraXPermissions/readme402_ger.md).

Kapitel 4 zeigt zwei Wege zu einem Bild. A4_01 leiht sich Galerie und Kamera-App des Systems. A4_02 baut eine eigene Kamera mit CameraX. Dafür braucht die App Berechtigungen zur Laufzeit.

> **Kernaussage:** Die Datenbank speichert nur einen Pfad. Die Datei selbst hat einen eigenen Lebenslauf.

## Zwei Wege im Vergleich

| Thema | A4_01 Picker | A4_02 CameraX |
|---|---|---|
| Wer nimmt auf? | Photo Picker und Kamera-App des Systems | Die eigene App |
| Berechtigungen | Keine | `CAMERA`, optional `RECORD_AUDIO` |
| Ziel der Datei | Privates Verzeichnis der App | Galerie über den MediaStore |
| Fachdaten | Person mit Bildpfad in Room | Keine |
| Shared | Picker, Bildspeicher, `ImageRenderer` | Bildspeicher, MediaStore, Video-Picker und Player |

## Drei Adressen für ein Bild

| Adresse | Beispiel | Verwendung |
|---|---|---|
| Content-URI der Galerie | `content://media/…` | Lesen des gewählten Bildes, nur vorübergehend erlaubt |
| FileProvider-URI | `content://….fileprovider/…` | Die Kamera-App schreibt in eine Datei dieser App |
| Privater Bildpfad | `/data/user/0/…/people41/….jpg` | Formular, Datenbank und Anzeige |

In der Datenbank steht immer nur der private Pfad.

## A4_01: Picker aus Shared

Der Adapter umschließt den Screen mit den beiden Picker-Handlern. So bleiben deren Launcher registriert. Die Ergebnisse gehen als Intent an das ViewModel.

```kotlin
// Picker außerhalb des Screens: Launcher bleiben registriert
GalleryPickerHandlerSingle(
   onImageSelected = { viewModel.onIntent(PersonIntent.GalleryImageSelected(it)) },
) { gallery ->
   CameraPickerHandler(
      imageFileStorage = imageFileStorage,
      onPhotoStored = { viewModel.onIntent(PersonIntent.CameraImageTaken(it)) },
      onError = { viewModel.onIntent(PersonIntent.ImageFailed(pickerError)) },
   ) { camera ->
      ...
   }
}
```

```mermaid
sequenceDiagram
   participant U as Nutzer
   participant A as PersonAdapter
   participant V as PersonViewModel
   participant S as IImageFileStorage
   U->>A: Bild in der Galerie wählen
   A->>V: GalleryImageSelected(uri)
   V->>V: Modus ImportingImage
   V->>S: copyImageToAppStorage(uri)
   S-->>V: Result mit privatem Pfad
   V->>V: Formular mit neuem Pfad, Modus Ready
```

Das Galeriebild wird kopiert. Der Zugriff auf das Original gilt nur vorübergehend, und der Nutzer kann das Original löschen.

Das Kamerabild wird nicht kopiert. Der `CameraPickerHandler` legt vorher eine leere private Datei an. Die Kamera-App schreibt über die FileProvider-URI hinein. Danach prüft der Handler, ob die Datei existiert und nicht leer ist.

```kotlin
private fun importImage(uri: Uri) {
   setMode(EditorMode.ImportingImage) // vor launch: zweiter Intent sieht den Modus sofort
   viewModelScope.launch {
      _storage.copyImageToAppStorage(uri)
         .onSuccess { path -> updateForm { it.copy(imagePath = path) } }
         .onFailure {
            // nach Cancel: kein Fehler mehr auf der Liste
            if (!_isFinished) _effects.showError(SharedR.string.error_image_save, it)
         }
      setMode(EditorMode.Ready) // auch nach Fehler: Formular bleibt bedienbar
   }
}
```

Während `ImportingImage` ist Save gesperrt. So kann keine Person mit halbem Import gespeichert werden.

### Was passiert mit den Dateien?

| Aktion | Formular | Dateien |
|---|---|---|
| Galerie | Neuer Pfad nach dem Kopieren | Eine neue Datei entsteht |
| Kamera | Neuer Pfad nach der Aufnahme | Der Picker hat die Datei schon angelegt |
| Bild entfernen | Pfad wird `null` | Die Datei bleibt liegen |
| Save | Room übernimmt den Pfad | Keine Änderung |
| Cancel | Room behält den alten Pfad | Keine Änderung |

Verwaiste Dateien räumt das Lehrbeispiel bewusst nicht auf. In einer echten App müssen Fotos gelöschter Personen entfernt werden.

### Mehrere Bilder

A5_02 verwendet `GalleryPickerHandlerMultiple` für bis zu acht Bilder je Auto. Der Import kopiert die Bilder nacheinander. Scheitert eines, bleiben die übrigen erhalten.

## A4_02: eigene Kamera mit CameraX

### Berechtigungen zur Laufzeit

`CameraAndAudioPermissionsHandler` fragt Kamera und Mikrofon mit `RequestMultiplePermissions` an. Den Inhalt zeigt er erst mit Kamerarecht.

| Fall | Anzeige |
|---|---|
| Kamera erlaubt | Sucher und Bedienknöpfe |
| Kamera abgelehnt | Hinweis und „Zugriff erlauben“ |
| Kamera dauerhaft abgelehnt | Hinweis und „Einstellungen öffnen“ |

- `shouldShowRequestPermissionRationale` unterscheidet „abgelehnt“ von „dauerhaft abgelehnt“.
- `rememberSaveable` merkt sich die Anfrage. Nach einer Drehung erscheint kein zweiter Dialog.
- `ON_RESUME` prüft die Rechte nach der Rückkehr aus den Einstellungen neu.
- Ohne Mikrofon entsteht ein Video ohne Ton.

### Kamera an den Lifecycle binden

```kotlin
suspend fun bindToCamera(lifecycleOwner: LifecycleOwner) {
   try {
      val provider = ProcessCameraProvider.awaitInstance(getApplication())
      try {
         provider.unbindAll()
         provider.bindToLifecycle(
            lifecycleOwner,
            CameraSelector.DEFAULT_BACK_CAMERA,
            _preview,
            _imageCapture,
            _videoCapture,
         )
         awaitCancellation()
      }
      finally {
         provider.unbindAll() // auch bei Bindefehler freigeben
      }
   }
   catch (cancelled: CancellationException) { throw cancelled }
   // Gerät ohne passende Kamera: Fehler melden statt Absturz
   catch (exception: Exception) {
      _effects.showError(R.string.camera_unavailable, exception)
   }
}
```

Der `CameraAdapter` startet die Funktion in einem `LaunchedEffect`. Verlässt der Nutzer den Screen, bricht Compose den Effect ab. `finally` gibt die Kamera frei. `bindToCamera` ist keine Nutzeraktion und deshalb kein Intent.

### Foto und Video in die Galerie

| Schritt | Foto | Video |
|---|---|---|
| 1 | Private JPEG-Datei anlegen | Unsichtbaren Eintrag im MediaStore anlegen (`IS_PENDING`) |
| 2 | CameraX schreibt das Foto | Der Recorder schreibt direkt in den Eintrag |
| 3 | `PhotoUcSave` prüft und exportiert | `VideoRecordEvent.Finalize` meldet das Ende |
| 4 | Private Datei immer löschen | `VideoUcFinish` veröffentlicht oder löscht |

So erscheint nie ein halbes Bild oder Video in der Galerie.

```kotlin
suspend operator fun invoke(
   imagePath: String,
   groupName: String,
   fileName: String,
): Result<Uri> {
   try {
      // Eine gescheiterte Aufnahme kann eine leere Datei hinterlassen.
      val confirmedPath =
         _imageFileStorage.confirmCameraImageFile(imagePath)
            .getOrElse { return Result.failure(it) }
      return _imageMediaStore.exportImageToMediaStore(
         imagePath = confirmedPath,
         groupName = groupName,
         fileName = fileName,
      )
   }
   finally {
      // Die private Datei wird danach nicht mehr gebraucht.
      _imageFileStorage.deleteImageFromAppStorage(imagePath)
         .onFailure { Alog.e(TAG, "delete private image failed: ${it.message}") }
   }
}
```

Der Abschluss läuft in einem eigenen `_finishScope`. Er läuft auch nach `onCleared()` weiter. Sonst könnte ein verstecktes Video oder eine private Datei zurückbleiben.

## Tests

| Test | Projekt | Prüft |
|---|---|---|
| `GalleryImageIntegrationTest` | A4_01, A5_01 | Galeriebild bis zum Pfad im Formular |
| `PersonEditorCourseTest` | A4_01, A5_01 | Kamerapfad ohne Kopie, importierter Pfad beim Save |
| `CameraViewModelTest`, `VideoUcFinishTest`, `UsableRecordingTest` | A4_02 | Foto, Video und alle Fehlerwege, ohne Kamera |
| `CameraAndAudioPermissionsHandlerInstrumentedTest` | A4_02 | Berechtigungsablauf ohne Systemdialog |

Die Unit-Tests ersetzen nur die Grenze zur Hardware. Bildspeicher und MediaStore sind Fakes.

## Lernpfad

1. Verfolgen Sie ein Galeriebild vom Picker bis zum Pfad im Formular.
2. Verfolgen Sie ein Kamerabild. An welcher Stelle entsteht die Datei?
3. Erklären Sie, warum nur das Galeriebild kopiert wird.
4. Drücken Sie Save, während ein Bild kopiert wird. Was verhindert das Speichern?
5. Lehnen Sie in A4_02 die Kamera dauerhaft ab und erlauben Sie sie in den Einstellungen.
6. Verfolgen Sie ein Foto von der privaten Datei bis zur Galerie.
7. Drehen Sie das Gerät während einer Videoaufnahme. Was passiert mit dem Video?

Weiter: [Room 3](../05_Room3/README.md). A5_01 übernimmt Editor und Bildimport aus A4_01.
