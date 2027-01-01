# A4_02_CameraXPermissions

[English](readme402.md) | Deutsch

## Ziel und Voraussetzungen

Das Projekt baut eine eigene Kamera mit CameraX. Es nimmt Fotos und Videos auf und legt sie in der Galerie ab. Ein Viewer spielt Videos ab. Im Unterschied zu [A4_01_ImagePicker](../A4_01_ImagePicker/readme401_ger.md) steuert die App die Kamera selbst. Sie braucht deshalb Berechtigungen zur Laufzeit.

A4_02 ist ein Sonderfall im Kurs. Es gibt keine Personen und keine Datenbank. Im Mittelpunkt stehen CameraX, Berechtigungen und der MediaStore.

Shared stellt fertige Infrastruktur bereit: privaten Bildspeicher, MediaStore für Fotos und Videos, Video-Picker, Video-Player, Effect-Versand und Navigation.

Vorausgesetzt werden A4_01, MVI mit UiState und Effects sowie Coroutines.

## Lernziele

- Sie können Berechtigungen zur Laufzeit anfragen und alle Antworten behandeln.
- Sie können CameraX an den Lifecycle binden und die Kamera wieder freigeben.
- Sie können Fotos und Videos zweistufig und sicher in der Galerie speichern.
- Sie können Scopes nach ihrer Aufgabe wählen.

## Komponenten

| Komponente | Aufgabe |
| --- | --- |
| `CameraAndAudioPermissionsHandler` | Fragt Kamera und Mikrofon an und zeigt den Inhalt erst mit Kamerarecht |
| `CameraAdapter` | Verbindet ViewModel, Lifecycle und Berechtigungen mit dem Screen |
| `CameraScreen` | Zeigt Sucher und Bedienknöpfe |
| `CameraViewModel` | Bindet CameraX, nimmt Fotos und Videos auf |
| `PhotoUcSave` | Prüft das private Foto, exportiert es und löscht die private Kopie |
| `VideoUcFinish` | Veröffentlicht ein Video oder verwirft eine unbrauchbare Aufnahme |
| `VideoViewerAdapter`, `VideoViewerViewModel` | Verbinden Picker, Zustand und Screen des Viewers |
| `VideoViewerScreen` | Zeigt die Auswahl oder den Player |
| `IImageFileStorage` (Shared) | Legt die private Datei für das Foto an |
| `IImageMediaStore`, `IVideoMediaStore` (Shared) | Schreiben Fotos und Videos in die Galerie |
| `VideoPickerHandlerSingle`, `VideoPlayer` (Shared) | Video-Auswahl und Wiedergabe mit ExoPlayer |
| `AppNavigation` | Single Navigation aus Shared mit Kamera und Viewer |

## Berechtigungen

Die App fragt `CAMERA` und `RECORD_AUDIO` beim ersten Start an. Ohne Kamerarecht zeigt sie einen Hinweis mit Button. Das Mikrofon ist optional. Ohne Mikrofon entsteht ein Video ohne Ton.

| Fall | Anzeige |
| --- | --- |
| Kamera erlaubt | Sucher und Bedienknöpfe |
| Kamera abgelehnt | Hinweis und „Zugriff erlauben“ |
| Kamera dauerhaft abgelehnt | Hinweis und „Einstellungen öffnen“ |

Nach der Rückkehr aus den Einstellungen prüft die App die Rechte erneut. Nach einer Drehung erscheint kein zweiter Dialog. Das merkt sich `rememberSaveable`.

Für den MediaStore braucht die App ab Android 10 keine Schreibrechte. Ohne Kamera lässt sich die App installieren. Sie meldet dann „Die Kamera ist nicht verfügbar.“

## Kamera binden

`CameraAdapter` startet `bindToCamera` in einem `LaunchedEffect`. Die Funktion bindet Preview, ImageCapture und VideoCapture an den Lifecycle. Danach wartet sie mit `awaitCancellation()`. Verlässt der Nutzer den Screen, bricht Compose den Effect ab. `finally` gibt die Kamera frei.

`bindToCamera` ist keine Nutzeraktion. Es ist deshalb kein Intent.

## Foto speichern

1. Das ViewModel legt eine leere private JPEG-Datei an.
2. CameraX schreibt das Foto in diese Datei.
3. `PhotoUcSave` prüft die Datei und exportiert sie in das Album `A4_02_CameraX`.
4. Die private Datei wird immer gelöscht, auch bei einem Fehler.

So erscheint nie ein halbes Bild in der Galerie.

## Video speichern

1. `IVideoMediaStore` legt einen unsichtbaren Eintrag an (`IS_PENDING`).
2. Der Recorder schreibt direkt in dessen Descriptor. Eine private Kopie würde bei großen Videos den Speicher doppelt belegen.
3. Erst `VideoRecordEvent.Finalize` meldet das Ende der Aufnahme.
4. `VideoUcFinish` veröffentlicht das Video oder löscht den Eintrag.

Dreht der Nutzer das Gerät oder verlässt er die App, gibt die App die Kamera frei. CameraX beendet die Aufnahme mit `ERROR_SOURCE_INACTIVE`. Das Video bis dahin ist trotzdem brauchbar und wird gespeichert. Ist die Datei leer, etwa nach sofortigem Drehen, verwirft die App sie und meldet einen Fehler.

## Zwei Scopes

| Scope | Aufgabe |
| --- | --- |
| `viewModelScope` | Vorbereitung. Endet mit dem ViewModel. |
| `_finishScope` | Abschluss von Foto und Video. Läuft auch nach `onCleared()` weiter. |

Ohne `_finishScope` könnte ein verstecktes Video oder eine private Datei zurückbleiben. Die Meldungen sendet der `EffectDispatcher` in der Coroutine des `_finishScope`.

## Navigation und Viewer

A4_02 verwendet die Single Navigation aus Shared wie [A4_01](../A4_01_ImagePicker/readme401_ger.md). Der Navigator prüft mit `from`, ob der Visit noch oben liegt. Ein doppelter Klick auf „Zurück zur Kamera“ bleibt deshalb ohne Wirkung.

Der Viewer startet mit der letzten Aufnahme oder mit der Auswahl. System Back schließt zuerst das Video und danach den Viewer.

Wie in A3_04 hält `AppNavigation` den `SnackbarHostState`. Jeder Adapter hat ein eigenes `Scaffold`. Nur der aktive Visit zeigt den Host. Eine Meldung der Kamera bleibt so auch im Viewer sichtbar. In der Kamera liegt die Snackbar über der Buttonleiste. Die Animationsdauer kommt über `AppTiming` aus Koin.

## Bewusst akzeptierte Einschränkungen

- **Eine Aufnahme endet beim Drehen.** Die App sperrt die Drehung nicht und setzt die Aufnahme nicht fort.
- **AndroidViewModel** ist eine Vereinfachung. CameraX braucht den Context der Application. Sauberer wäre ein eigenes Interface für die Kamera.
- **Nur die Rückkamera** wird verwendet.

## Tests

| Bereich | Inhalt |
| --- | --- |
| Unit-Tests | Foto speichern und alle Fehlerwege, Kamera nicht verfügbar, brauchbare Aufnahmen, `VideoUcFinish`, Viewer |
| Android-Tests | Berechtigungsablauf ohne Systemdialog, Bedienknöpfe, doppelter Klick auf „Zurück zur Kamera“ |
| `KoinSetupTest` | Startet Koin mit den Modulen aus `MainApplication` und löst jedes ViewModel auf; fehlt eine Definition, schlägt der Test fehl |

Die Unit-Tests brauchen keine Kamera. Nur die Grenze zur Hardware ist ersetzt.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Test von Hand

1. Video starten, nach 5 Sekunden drehen. Das Video liegt abspielbar in der Galerie.
2. Video starten, Home-Taste, App wieder öffnen. Ergebnis wie bei 1.
3. Kamera ablehnen, Gerät drehen. Kein zweiter Dialog.
4. Dauerhaft ablehnen, in den Einstellungen erlauben, zurück. Der Sucher erscheint.
5. Mikrofon ablehnen, Video aufnehmen. Video ohne Ton.

## Lehrmaterialien

Die Lehrmaterialien erklären das Thema über mehrere Projekte hinweg: [Bilder, Kamera und Berechtigungen](../TeachingMaterials/04_Images_CameraX/README.md), [Koin](../TeachingMaterials/00_Grundlagen/Koin_ger.md) und [Testen](../TeachingMaterials/00_Grundlagen/Testing_ger.md).

## Lernpfad

1. Verfolgen Sie den Ablauf der Berechtigungen beim ersten Start.
2. Verfolgen Sie ein Foto von der privaten Datei bis zur Galerie.
3. Verfolgen Sie ein Video vom versteckten Eintrag bis zur Veröffentlichung.
4. Erklären Sie, warum der Abschluss in `_finishScope` läuft.
5. Drehen Sie das Gerät während einer Aufnahme. Welcher Fehlercode kommt, und was passiert mit dem Video?
