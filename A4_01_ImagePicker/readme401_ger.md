# A4_01_ImagePicker

[English](readme401.md) | Deutsch

## Ziel und Voraussetzungen

Das Projekt ergänzt Personen um ein Bild. Das Bild kommt aus der Galerie oder von der Kamera. Es baut auf [A3_04_SwipeGestures](../A3_04_SwipeGestures/readme304_ger.md) auf.

Shared stellt fertige Infrastruktur bereit: Bildspeicher, Picker, Effect-Versand, `resultOf` und Navigation.

PeopleData liefert die Room-Datenbank mit DAO und die Beispieldaten.

Vorausgesetzt werden A3_04, MVI mit UiState und Effects sowie Coroutines und Flow.

## Lernziele

- Sie können Galerie und Kamera über Shared einbinden.
- Sie können Content-URI, FileProvider-URI und privaten Bildpfad unterscheiden.
- Sie können begründen, warum die App ein Galeriebild kopiert.
- Sie können ein Ergebnis aus einer anderen App als Intent verarbeiten.
- Sie können aus einem `EditorMode` ableiten, welche Aktionen erlaubt sind.
- Sie können den gespeicherten Bildpfad vom Lebenslauf der Datei trennen.

## Komponenten

| Komponente | Aufgabe |
| --- | --- |
| `GalleryPickerHandlerSingle` (Shared) | Öffnet die Galerie und liefert die Content-URI eines Bildes |
| `CameraPickerHandler` (Shared) | Bereitet eine Datei vor, startet die Kamera und prüft das Ergebnis |
| `IImageFileStorage` (Shared) | Kopiert, prüft und löscht Bilddateien im privaten Verzeichnis |
| `ImageRenderer` (Shared) | Zeigt ein Bild oder einen Platzhalter |
| `PersonAdapter` | Verbindet Picker, ViewModel und Screen |
| `PersonViewModel` | Steuert Laden, Eingabe, Bildimport, Save und Cancel |
| `PersonForm` | Hält Eingaben und den aktuellen Bildpfad |
| `PeopleViewModel` | Beobachtet die Liste und löscht nach einer Bestätigung |
| `PersonRepository` | Beobachtet die Liste und schreibt einzelne Personen |
| `SeedDatabase`, `Seed` (PeopleData) | Füllen eine leere Datenbank beim Start |
| `AppNavigation` | Verbindet Navigation, ViewModels und Snackbar |

Das ViewModel verwendet Repository und Bildspeicher direkt. Use Cases gibt es hier nicht, denn Speichern besteht aus einem Write.

## Drei Adressen für ein Bild

| Adresse | Beispiel | Wer verwendet sie? |
| --- | --- | --- |
| Content-URI der Galerie | `content://media/…` | Die App liest damit das gewählte Bild. Der Zugriff gilt nur vorübergehend. |
| FileProvider-URI | `content://….fileprovider/…` | Die Kamera-App schreibt damit in eine private Datei dieser App. |
| Privater Bildpfad | `/data/user/0/…/people41/….jpg` | Formular, Datenbank und Anzeige dieser App |

In der Datenbank steht immer nur der private Bildpfad.

## Bild aus der Galerie

1. Der Nutzer wählt ein Bild im Photo Picker.
2. Der Adapter sendet `GalleryImageSelected` mit der Content-URI.
3. Das ViewModel wechselt in den Modus `ImportingImage`.
4. `copyImageToAppStorage()` kopiert das Bild in das private Verzeichnis.
5. Das Formular erhält den Pfad der Kopie, und der Editor ist wieder `Ready`.

Die Kopie ist nötig, weil die App später vielleicht nicht mehr auf das Original zugreifen darf. Außerdem kann der Nutzer das Original löschen. Wählt er kein Bild, sendet der Adapter keinen Intent.

## Bild von der Kamera

1. Der Handler legt zuerst eine leere private Datei an.
2. Die Kamera-App erhält die FileProvider-URI dieser Datei und schreibt das Foto hinein.
3. Android meldet nur, ob die Aufnahme geklappt hat.
4. Der Handler prüft, ob die Datei existiert und nicht leer ist.
5. Der Adapter sendet `CameraImageTaken` mit dem privaten Pfad. Eine Kopie ist nicht nötig.

Bei einem Abbruch löscht der Handler die vorbereitete Datei. Für beide Wege braucht die App keine Berechtigung im Manifest. Die Aufnahme macht eine andere App. Eine Kamera in der eigenen App zeigt [A4_02_CameraXPermissions](../A4_02_CameraXPermissions/readme402_ger.md).

## Editor

| Modus | Bedeutung | Erlaubte Aktionen |
| --- | --- | --- |
| `Loading` | Die Person wird geladen | Cancel |
| `LoadFailed` | Die Person fehlt oder das Laden ist gescheitert | Cancel, bei `Failed` auch Retry |
| `Ready` | Das Formular ist bereit | Alle außer Retry |
| `ImportingImage` | Ein Galeriebild wird kopiert | Texteingabe, Cancel |
| `Saving` | Room speichert die Person | Keine |

`EditorMode` ist ein `sealed interface`. `LoadFailed` trägt den Ladefehler selbst, ein eigenes Fehlerfeld im UiState gibt es nicht. `allows()` prüft die Regeln der Tabelle an einer Stelle. Der Modus wechselt vor dem Start der Coroutine. Ein zweiter Klick auf Save bleibt deshalb ohne Wirkung.

**Save:** Formular aufbereiten → prüfen → Person bilden → Repository → DAO. Nach einem Erfolg sendet das ViewModel `Saved`. Bei einem Fehler bleibt das Formular erhalten.

**Cancel:** Das ViewModel sendet `Cancelled`. Room bleibt unverändert. System Back übernimmt NavDisplay mit Vorschau und `PopReason.CANCEL`. Nur während `Saving` fängt der Adapter Back ab und verwirft es.

Der Pfeil in der TopAppBar speichert. Nach einem Ladefehler bricht er ab.

## Was passiert mit den Dateien?

| Aktion | Folge im Formular | Folge für Dateien |
| --- | --- | --- |
| Galerie | Neuer Pfad nach dem Kopieren | Eine neue Datei entsteht |
| Kamera | Neuer Pfad nach der Aufnahme | Der Picker hat die Datei schon angelegt |
| Bild entfernen | Pfad wird `null` | Die Datei bleibt liegen |
| Save | Room übernimmt den aktuellen Pfad | Keine Änderung |
| Cancel | Room behält den alten Pfad | Keine Änderung |

## Liste, Effects und Navigation

Das Repository beobachtet die Datenbank als Flow. Nach jedem Write zeigt die Liste die Änderung ohne weiteren Aufruf. Bei einem Lesefehler endet der Flow. Retry startet eine neue Beobachtung.

**Löschen:** Wischen → `RequestRemove` → Snackbar mit Aktion → `ConfirmRemove` → `_repository.remove(id)`. Verschwindet die Snackbar ohne Aktion, bleibt die Person erhalten.

| Effect des Editors | `AppNavigation` |
| --- | --- |
| `Saved(fullName)` | `navigateBack(…, PopReason.SAVE)`, danach Snackbar |
| `Cancelled` | `navigateBack(…, PopReason.CANCEL)` |
| `ShowError(message)` | Snackbar, solange der Visit aktiv ist |

Weitere Erklärungen stehen in den [Lehrmaterialien zur Navigation](../TeachingMaterials/03_Navigation3/README.md).

## Bewusst akzeptierte Einschränkungen

- **Bilddateien bleiben liegen.** Das gilt nach Cancel, nach dem Ersetzen oder Entfernen eines Bildes und nach dem Löschen einer Person. In einer echten App müssen Fotos gelöschter Personen entfernt werden.
- **Ein Kameraergebnis kann verloren gehen.** Beendet Android die App während der Aufnahme, lädt der Editor die Person danach neu. Ein Ergebnis während `Loading` verwirft er ohne Meldung.
- **Ungespeicherte Eingaben gehen verloren,** wenn Android den Prozess beendet.
- **Ein Update ohne Treffer fällt nicht auf.** Das DAO aus PeopleData meldet nicht, wie viele Zeilen es geändert hat.
- **Beispieldaten kommen wieder.** Löschen Sie alle Personen, füllt der nächste Start die Datenbank neu.
- **Künstliche Wartezeiten** machen Laden und Speichern sichtbar. `AppTiming` legt sie fest, Unit-Tests setzen sie auf null.

## Tests

| Bereich | Inhalt |
| --- | --- |
| Kurstests | Formular, Editor, Compose, Bildimport aus der Galerie und Navigation |
| `validation`-Pakete | Repository mit Beobachtung der Liste, doppeltes Save, gescheiterter Import, Löschbestätigung, System Back und State Restoration |
| `KoinSetupTest` | Startet Koin mit den Modulen aus `MainApplication` und löst jedes ViewModel auf; fehlt eine Definition, schlägt der Test fehl |

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Lehrmaterialien

Die Lehrmaterialien erklären das Thema über mehrere Projekte hinweg: [Bilder, Kamera und Berechtigungen](../TeachingMaterials/04_Images_CameraX/README.md), [Koin](../TeachingMaterials/00_Grundlagen/Koin_ger.md) und [Testen](../TeachingMaterials/00_Grundlagen/Testing_ger.md).

## Lernpfad

1. Verfolgen Sie ein Galeriebild vom Picker bis zum Pfad im Formular.
2. Verfolgen Sie ein Kamerabild. An welcher Stelle entsteht die Datei?
3. Erklären Sie, warum nur das Galeriebild kopiert wird.
4. Drücken Sie Save, während ein Bild kopiert wird. Was verhindert das Speichern?
5. Wechseln Sie ein Bild und brechen Sie ab. Prüfen Sie Liste und Bildverzeichnis `people41`.
6. Brechen Sie eine Aufnahme in der Kamera-App ab. Welche Datei verschwindet?
7. Verfolgen Sie das Löschen vom Wischen bis zur neuen Liste.

## Weiter mit A5_01

[A5_01_PeopleRoom3](../A5_01_PeopleRoom3/readme501_ger.md) verwendet denselben Editor und dieselbe Navigation. Neu ist dort die Persistenz: Entity, DAO und Datenbank gehören zum Projekt.
