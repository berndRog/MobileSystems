# A4_01_ImagePicker

A4_01 baut in der didaktischen Reihenfolge auf A3_04_SwipeGestures auf. Die Liste bietet Swipe-to-Detail und bestätigtes Löschen. Im Editor lassen sich Personenbilder aus der Galerie importieren, mit der Kamera aufnehmen, ersetzen und aus der Auswahl entfernen. A3_05 vertieft das Rückgängigmachen von Löschungen als eigenes Lernprojekt.

## Lernziele

- Den Photo Picker und die externe Kamera über Activity-Result-Handler anbinden.
- Galerie-Content-URI, FileProvider-URI und privaten Bildpfad unterscheiden.
- Textfelder in `PersonForm` bearbeiten und den validierten Snapshot als `Person` speichern.
- Reaktive Listenprojektion und einzelne Schreiboperationen den richtigen Verträgen zuordnen.
- Erklären, wann eine Editor-Session Originale und ungespeicherte Ersatzbilder bereinigt.
- Navigationseffekte, Sichtbarkeit der Snackbar und die Lebensdauer eines Editor-Visits nachvollziehen.

## Galerie, Kamera und Editor-Session

| Quelle | Shared-Handler | Übergabe an das ViewModel |
| --- | --- | --- |
| Galerie | `GalleryPickerHandlerSingle` startet `PickVisualMedia` für ein Bild | `GalleryImageSelected` übergibt die Content-URI. `ImageEditDelegate` importiert sie in den privaten Speicher. |
| Kamera | `CameraPickerHandler` bereitet eine Datei vor, startet `TakePicture` mit der FileProvider-URI und bestätigt die Aufnahme | `CameraImageTaken` übergibt den privaten Pfad. Bei Abbruch versucht der Handler, die vorläufige Datei zu löschen. |

`PersonAdapter` verbindet beide Handler mit den Intents. `PersonScreen` rendert Werte und gibt Aktionen über Callbacks nach oben. Der `ImageEditDelegate` liefert die neue Auswahl an das ViewModel. Der aktuelle Pfad liegt in `PersonUiState.form.imagePath`. `ImageRenderer` zeigt das Bild oder ein Platzhalter-Icon.

Pro Editor-Visit erzeugt Koin eine `IImageEdit`-Instanz für den Delegate und die beiden Save-Use-Cases. Die Session verwendet `ImageSelectionMode.REPLACE` und höchstens ein Bild. Beim Ersetzen oder Entfernen können überholte Dateien aus derselben Bearbeitung sofort bereinigt werden. Originale bleiben bis zum erfolgreichen Schreiben erhalten. Cancel verwirft neu hinzugekommene Dateien und fordert anschließend den Rücksprung an. Busy- und Closing-Guards schützen laufende Operationen. Abgewiesene Kameraergebnisse werden dem Delegate zur Bereinigung übergeben.

## Formular, Liste und Anwendungsoperationen

`PersonForm` hält Eingabewerte für Compose. Beim Speichern normalisiert das ViewModel die Texte und validiert das Formular. `toPerson()` bildet den geprüften Snapshot auf die Domain ab. Optionale leere Kontaktwerte werden zu `null`. Bildpfade bleiben bei der Textnormalisierung unverändert.

`IPersonReadModel.observeListItems()` liefert `Flow<Result<List<PersonListItem>>>`. Das ReadModel bildet die Zeilen des Shared-DAO direkt auf die Listenprojektion ab. Nach einem Ladefehler beendet sich die Beobachtung. Retry wartet auf den Abschluss der bisherigen Collection. Das Repository stellt den Einzelabruf sowie Anlegen, Ändern und Löschen bereit. Beide Verträge verwenden dieselbe injizierte DAO-Instanz.

| Use Case | Reihenfolge |
| --- | --- |
| `PersonUcCreate` | Person anlegen, danach Bildauswahl übernehmen. |
| `PersonUcUpdate` | Person ändern, danach Bildauswahl übernehmen. |
| `PersonUcDelete` | Person anhand der ID erneut laden, Löschaufruf ausführen, anschließend den aktuellen Bildpfad bereinigen. |

Ein fehlgeschlagener Schreibaufruf lässt die Bildauswahl für Retry oder Cancel verfügbar. Beim Löschen bleiben gewöhnliche Fehler der nachgelagerten Dateibereinigung im Log. `CancellationException` wird weitergegeben. Der `EffectDispatcher` gibt Meldungen und Navigationsanforderungen aus. Der Ladefehler bleibt als Zustand sichtbar. Bei Save wird die Erfolgsmeldung vor dem Rücksprung gesendet.

## Navigation und Snackbar

`AppNavigation` verbindet `rememberSingleNavigationState`, `SingleNavigator` und `SingleNavDisplay` mit den lokalen App-Keys. `PeopleKey` ist der Root Entry. `PersonKey.personId` bestimmt die zu ladende Person. Für Create ist sie `null`. Die serialisierte `entryId` unterscheidet mehrere Besuche derselben Person. Der Navigator prüft den vollständigen Quell-Key. Wertgleiche wiederhergestellte Keys bezeichnen denselben Visit.

Das Listen-ViewModel und der gemeinsame Snackbar-Zustand werden oberhalb von `SingleNavDisplay` bezogen. Der jeweilige Entry besitzt seinen Editor-ViewModelStore. Lokale Scaffolds ordnen Toolbar, FAB und Snackbar an. Nur der aktive Entry zeigt den SnackbarHost. Ein Hostwechsel kann den Timeout der bereits sichtbaren Meldung erneut starten. Die Löschaktion wird ausschließlich nach Bestätigung der Snackbar ausgeführt.

Der Toolbar-Pfeil sendet bei geladenem Formular Save und bei Ladefehler Cancel. System Back im Editor verarbeitet Cancel einschließlich Discard. Der Abbruch einer Predictive-Back-Geste lässt den Editor geöffnet. Der fachliche Abschluss liefert `PopReason.SAVE` oder `PopReason.CANCEL`. Die Restoration-Tests prüfen die serialisierten App-Keys und deren Visit-Identität.

## Übergang zu A5_01_PeopleRoom3

Navigation, MVI, Formular, Liste und Bildverarbeitung folgen derselben Architektur. A4_01 verwendet `AppDatabasePerson`, `IPersonDao`, `PersonDto` und `databaseModulePerson` aus Shared. Person, Mapping, Repository, ReadModel und Seeding liegen in der App. Die Datei `people41.db` und das private Bildverzeichnis `people41` gehören zu A4_01.

Die Listenreihenfolge stammt von der Shared-Abfrage nach Vornamen. Die Shared-DAO-Schreibmethoden liefern `Unit`. Ein erfolgreiches Result bestätigt den Abschluss des DAO-Aufrufs. A5_01 konfiguriert Room selbst und kann die Zahl betroffener Zeilen prüfen. Das lokale A4-Seeding füllt eine leere Shared-Datenbank beim App-Start.

## Übungen

1. Zwei Fotos nacheinander importieren, abbrechen und erklären, welche Dateien übrig bleiben.
2. Dieselbe Person erneut öffnen und ihre `personId` mit der `entryId` beider Besuche vergleichen.
3. Löschbestätigung einmal schließen und einmal bestätigen. Die Änderungen in der Listenprojektion vergleichen.
4. In den Use-Case- und Android-Tests den Galerieimport, die Bildbereinigung bei System Back und die Restoration der App-Keys nachvollziehen.

[AppNavigation](src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt) · [PersonViewModel](src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt) · [PersonReadModel](src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt) · [AP 10.2](../TeachingMaterials/03_Navigation3/SharedNavigationMigration10_2_ger.md)
