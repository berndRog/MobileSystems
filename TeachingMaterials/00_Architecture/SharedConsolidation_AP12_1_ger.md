# AP 12.1 – Bestandsanalyse und Konsolidierungsentwurf für Shared

> **Nachtrag PD01 (20.12.2026):** Dieses Dokument beschreibt den Stand vor dem Umbau. Seit `e2fa7dc7` liegen `AppDatabasePerson`, `IPersonDao`, `PersonDto`, `databaseModulePerson` sowie `Seed`, `SeedDatabase` und die 26 Beispielbilder im Modul [PeopleData](../../PeopleData/readme_ger.md). Shared behält die Converter, `checkDataRows.kt` und das generische `databaseModule`. Die Tabellen unten zeigen weiterhin den alten Stand.
>
> **Nachtrag PD03 (23.12.2026):** Seit `fbdfd65f` registriert `databaseModulePerson` auch `Seed` und `SeedDatabase`. Die People-Apps A2_04, A3_01–A3_05 und A4_01 binden beide nicht mehr selbst. `Seed` erhält den Bildspeicher über `getOrNull`, A2_04 kommt ohne ihn aus.
>
> **Nachtrag CL01 (25.12.2026):** Das generische `databaseModule<TDatabase>` (C3) ist aus Shared entfernt, ebenso die Abhängigkeit `sqlite-bundled` in Shared. Die Verweise unten beschreiben den alten Stand.

## Entscheidungsvorlage

- **Bildsession entfernen.** In den 17 Apps gibt es keinen produktiven Session-Aufruf. A4_02 hat einen ungenutzten Import. A5_13 hat Test-Restimporte und instanziiert einen Fake, den der Testaufbau anschließend nicht verwendet. Die Session umfasst sechs Dateien und mit ihrer Koin-Factory rund 193 produktive Shared-Codezeilen.
- **A4_02-exklusive Infrastruktur nach A4_02 verlagern.** Fotoexport in den MediaStore, Videoaufnahme im MediaStore, Video-Picker und Player haben dort ihren einzigen produktiven Verbraucher. Diese Verlagerung ist ein eigenes Änderungspaket mit Architekturfreigabe. Die App behält Aufnahme, Export und Wiedergabe. Der private Bildspeicher und die wiederverwendbaren Bild-Picker bleiben in Shared.
- **Effects, Snackbar und Navigation gezielt konsolidieren.** Reihenfolge der Effects, Action-Callbacks, Visit-Identität, Entry-Lebensdauer und State Restoration sind funktionale Verträge. Die Prüfung ergibt kleine interne Vereinfachungen und keine Grundlage für einen Umbau der Architektur.
- **Dateizugriffe getrennt prüfen.** Galerie- und Kameradateien werden exklusiv angelegt. Beim Speichern eines Drawable mit festem Seed-Namen kann der aktuelle Code eine bestehende Datei überschreiben. Diese Stelle verdient eine eigene Entscheidung samt Test.
- **Umfang.** Shared enthält 81 produktive Kotlin-Dateien mit 3.450 Codezeilen. Die Referenz hat denselben produktiven Umfang. Der vorgeschlagene Shared-Zielumfang liegt bei rund 2.315 Codezeilen, falls Bernd die Verlagerung nach A4_02 freigibt. Rund 694 Zeilen davon verlassen Shared durch Verlagerung.

## Git-Stand und Methode

| Merkmal | Befund |
| --- | --- |
| Repository | `berndRog/MobileSystems`, Remote `origin` |
| Branch | `develop/simplified`, lokal ein Commit vor dem lokalen Tracking-Ref `origin/develop/simplified` |
| HEAD | `4d688fd0c75fdd68997a860c3149eb4a0da735fe` |
| V1 | `reference/advanced-architecture` und `3382816200ddcbcf5b226d9bb380660681a826a0` zeigen auf denselben Commit |
| Arbeitsbaum | Bei Beginn Änderungen in zehn Apps. Betroffen sind Validatoren in A3_01–A3_05, A4_01, A5_01, A5_02, A5_10 und A5_13. Hinzu kommen A4_01-Test, A5_02-Seed und weitere A5_13-Dateien. Der Shared-Baum war sauber. Git meldete einen Worktree. Die Urheberschaft der lokalen Änderungen ist aus Git nicht ersichtlich. |
| Abgrenzung | Die App-Verwendungen beziehen den lokalen Arbeitsbaum ein. Die V1-Messung liest Git-Blobs direkt. Die Anfangsbefunde verwenden den lokalen Remote-Stand. |

Die Bestandsaufnahme umfasst Kotlin in `src/main`, `src/test` und `src/androidTest`, beide Manifeste, Ressourcen, Keep-Regeln, Gradle und Koin. Für die Verbraucherprüfung wurden Imports nach Source Set, konkrete Aufrufe, Implementierungen, Test-Fakes, Koin-Auflösungen, Compose-Callbacks, Ressourcen und Serializer gegengeprüft. Historische Codeblöcke in Kommentaren dienen als Kontext. Dazu gehören ältere Fassungen im CameraX-ViewModel.

Die Messung verwendet den lokal vorhandenen **KotlinLexer 2.5.0** und die AP-11.x-Definition. Eine physische Zeile zählt bei einem Kotlin-Token außerhalb von Kommentaren und Whitespace. Package, Imports und Klammern zählen. Die Messung beider Stände verwendet denselben Umfang. Benannte Klassen einschließlich Daten-, Enum-, Annotation- und verschachtelter Klassen werden gezählt. Benannte Kotlin-`object`-Deklarationen stehen separat. Tests sind deklarierte `@Test`-Methoden. Fixtures und zusätzliche Ausführungen derselben Methode zählen separat von der Testzahl.

## Packages und Komponenten

Die vollständigen Package-Namen beginnen mit `de.rogallab.mobile.shared`. **K/I/O** bezeichnet Klassen, Interfaces und benannte Objects im Produktivcode. Die Testspalten geben **Dateien · Codezeilen · K/I/O · Tests** an. App-Kürzel lösen sich in der folgenden Projekttabelle auf. Bereiche mit mehreren Maßnahmen erhalten mehrere Bewertungen.

| Package | Verantwortung | Kotlin-Dateien | Kotlin-Codezeilen | K/I/O | Verbraucher | Unit | Android | Prüfziele | Bewertung |
| --- | --- | ---: | ---: | --- | --- | --- | --- | --- | --- |
| `de.rogallab.mobile.shared.data` | Nur Android-Fixture zur Shared-Personen-DB | 0 | 0 | 0/0/0 | Shared-Testhost | – | 1 · 104 · 1/0/0 · 6 | DAO CRUD und reaktive Reihenfolge | A |
| `de.rogallab.mobile.shared.data.local` | DAO und Zeilenergebnisse | 2 | 31 | 0/1/0 | A2_04, A3_01–05, A4_01; Zeilenchecks A5_01/02/11/12 | 1 · 25 · 1/0/0 · 2 | – | CRUD/Flow, Write-Zeilen | A |
| `de.rogallab.mobile.shared.data.local.database` | Personen-DB, ISO-/Epoch-Instant | 2 | 38 | 1/0/2 | A2_04, A3_01–05, A4_01; Epoch A5_02 | 1 · 38 · 1/0/0 · 4 | – | Koin/Room-DB, ISO-Roundtrip | A |
| `de.rogallab.mobile.shared.data.local.dtos` | Persistiertes PersonDto | 1 | 16 | 1/0/0 | A2_04, A3_01–05, A4_01 | 1 · 39 · 1/0/0 · 3 | – | UUID/Defaults, DAO-Roundtrip | A |
| `de.rogallab.mobile.shared.data.local.io` | Privater Speicher, MediaStore, Result-Wrapper | 4 | 788 | 3/0/0 | Picker-Apps, A3/A5-Seeds; MediaStore A4_02 | 3 · 236 · 3/0/0 · 15 | 2 · 289 · 2/0/0 · 12 | Dateipfade, URI, I/O-Fehler, MediaStore | A/B/D |
| `de.rogallab.mobile.shared.data.network` | HTTP-Interceptors, Policy, Fehlerklassifikation | 7 | 179 | 14/0/0 | A5_10–13; API-Key A5_11/12 | 1 · 136 · 1/0/0 · 10 | – | Timeout, HTTP/Cause, Auth-Header, Policy-Integration | A/C |
| `de.rogallab.mobile.shared.di` | Koin für DB, Storage, Netz und Ressourcen | 5 | 210 | 0/0/0 | A2_04, A3_01–05, A4_01/02, A5_01/02/10–13 | 2 · 215 · 3/1/0 · 9 | 1 · 40 · 1/0/0 · 1 | Bindings, Client/Json, obsolet Session-Factory | A/B/C/D |
| `de.rogallab.mobile.shared.domain` | Verträge EffectSource, StringProvider, Sichtbarkeit | 3 | 23 | 0/3/0 | A3/A4/A5; Sichtbarkeit A3_05 | – | – | Delegate, Strings, Visibility-Verträge | A |
| `de.rogallab.mobile.shared.domain.images` | Verträge, Datei-/MediaStore-Typen und Session | 9 | 85 | 5/5/0 | Picker-Apps, Seeds, A4_02; Session-Reste A4_02/A5_13 (Tests) | 1 · 31 · 1/0/0 · 2 | – | Bildtypen, Storage und Session durch Implementierung | A/C/D |
| `de.rogallab.mobile.shared.domain.utilities` | Logging, Strings, Result, UUID, Sanitizing, alte Helfer | 8 | 221 | 2/0/1 | Logging alle 17; A3/A4/A5 für übrige Dienste | 7 · 372 · 7/0/0 · 36 | – | Result/Cancellation, Locale, UUID, Input, Modell | A/B/C/E |
| `de.rogallab.mobile.shared.ui` | Basis-Activity | 1 | 51 | 1/0/0 | A2_01–04, A3_01–05, A4_01/02, A5_01/10/13 | 1 · 59 · 2/0/0 · 1 | 1 · 302 · 1/0/0 · 11 | Lifecycle/Logging, Compose-Klassen direkt im UI-Test | A |
| `de.rogallab.mobile.shared.ui.common` | Rendering-Modell aus URI, Pfad oder URL | 1 | 11 | 0/0/0 | A5_02/13; intern ImageRenderer | – | – | URI/Path in ToImageModelTest | A |
| `de.rogallab.mobile.shared.ui.components` | Eingabefeld und Swipe-Gesten | 2 | 212 | 0/0/0 | A3_01–05, A4_01, A5_01/02/10–13 | – | 1 · 118 · 1/0/0 · 3 | Eingabe/Fehler, Swipe und Restore | A/E |
| `de.rogallab.mobile.shared.ui.effects` | Versand, Collection und Snackbar-Host-Steuerung | 4 | 163 | 3/0/0 | A3_02–05, A4_01/02, A5_01/02/10–13 | 3 · 455 · 9/1/0 · 25 | – | Flow/Scope, Reihenfolge, Jobs, Snackbar-Actions | A/B/E |
| `de.rogallab.mobile.shared.ui.images` | Picker, Renderer, Auswahl, Session und Video | 13 | 638 | 5/0/0 | Bild-Apps und A4_02 für Video | 3 · 434 · 5/0/0 · 31 | 2 · 264 · 5/0/0 · 8 | Launcher/Ergebnis, Image-UI, Session | A/C/D/E |
| `de.rogallab.mobile.shared.ui.lists` | Gezieltes Scrollen über stabile Keys | 1 | 28 | 0/0/0 | A3_05 | – | – | App-Undo-Integration; kein direkter Shared-Test | A |
| `de.rogallab.mobile.shared.ui.navigation` | Backstack-Mutation, Animation, PopReason | 3 | 118 | 2/0/0 | Single und Multi, indirekt alle Navigations-Apps | 1 · 148 · 2/0/3 · 6 | – | Root, Visits, Logs, Serialisierung | A/E |
| `de.rogallab.mobile.shared.ui.navigation.multiple` | Tab-Stacks, Decorators, Serializer und Bottom Bar | 7 | 263 | 3/1/0 | A5_02/11/12/13 | 5 · 513 · 7/0/3 · 41 | 5 · 522 · 7/0/3 · 12 | Owner, Restoration, Tab-Wechsel, Entry-Stores und Back | A/B/E |
| `de.rogallab.mobile.shared.ui.navigation.single` | Ein Stack, Display, State und Navigator | 3 | 118 | 2/0/0 | A3_03–05, A4_01, A5_01/10 | 3 · 185 · 3/0/1 · 13 | 3 · 306 · 5/0/1 · 6 | Stale Visit, Restoration, Root und Entry-Lebensdauer | A/E |
| `de.rogallab.mobile.shared.ui.network` | Lokalisierte Netzwerk- und HTTP-Meldungen | 1 | 42 | 0/0/0 | A5_10–13 | 3 · 247 · 4/0/0 · 11 | – | Fehlertyp, Locale und Formatargument, Cancellation | A |
| `de.rogallab.mobile.shared.ui.permissions` | Alte Berechtigungs-UI und Report | 3 | 171 | 1/0/0 | Keine | – | – | Keine | C |
| `de.rogallab.mobile.shared.ui.removal` | Optionales Ausblenden bis zur Bestätigung | 1 | 44 | 1/0/0 | A3_05 | 1 · 71 · 2/0/0 · 6 | – | Commit, Restore und beide Flow-Reihenfolgen | A; D optional |

## Verbraucher in allen 17 Lehrprojekten

Alle 17 Builds binden `:Shared` in den Settings und App-Dependencies ein. Das Bibliotheksmanifest wird auch in Apps ohne eigene Netzwerk- oder Kameraaufrufe zusammengeführt. Ein Import kann ein Rest sein. Ein Koin-Singleton oder eine referenzierte Ressource kann ohne Import des konkreten Implementierungstyps genutzt werden.

| Projekt | Verwendete Shared-Infrastruktur und relevante Tests |
| --- | --- |
| A2_01_Count | `BaseActivity`, `Alog`. Unit-Test nutzt Logging. |
| A2_02_Layout | `BaseActivity`, `Alog`. Keine exklusive Shared-Komponente gefunden. |
| A2_03_TextField | `BaseActivity`, `Alog`. Die Textfeldübung nutzt eigene UI, das Shared-Eingabefeld beginnt in A3. |
| A2_04_LazyColumn | `BaseActivity`, `Alog`, UUID, bereitgestellte Personen-DB mit DAO, DTO und Koin. |
| A3_01_Material | Personen-DB, `BaseActivity`, `Alog`, StringProvider via Koin, Seed über privaten Bildspeicher, `ImageRenderer`, `InputValueString`, Sanitizing, `resultOf`, UUID. Tests verwenden DAO-/StringProvider-Fakes. |
| A3_02_EffectHandling | Wie A3_01, ergänzt um `IEffectSource`, Delegate, Dispatcher, Handler und Snackbar. Der Editor bleibt nach Save geöffnet. App-Test prüft Snackbar und Bedienung beim Speichern. |
| A3_03_Navigation | Services von A3_02 und Single Navigation. App-Keys, EntryProvider sowie Pop-Callbacks liegen in der App. Android-Tests nutzen den echten App-Graphen. |
| A3_04_SwipeGestures | Infrastruktur von A3_03 plus `SwipeCard` und Action-Snackbar für Bestätigung. Der Callback löst den Write aus. |
| A3_05_SwipeDeleteUndo | Infrastruktur von A3_04 plus `VisualRemovalDelegate` und `ScrollToItemIfNotVisible`. App-Tests prüfen Undo, abgelaufene Aktion und Wiederanzeige bei Fehler. |
| A4_01_ImagePicker | Single Navigation, früher Shared-DAO, Bildspeicher, Einzelgalerie, externer Kamera-Picker und Bildauswahl. Shared-Fehlertext. Unit-Fake des Storage, Android-Tests mit realem Storage und Picker-Integration. |
| A4_02_CameraXPermissions | `BaseActivity`, `Alog`, StringProvider, EffectSource/Delegate/Handler, Snackbar, privater Bildspeicher, Foto- und Video-MediaStore, Video-Picker und Player. App-eigene Navigation, CameraX-Bindung und Kamera-/Audioberechtigung. `IImageEdit` steht allein im Import. |
| A5_01_PeopleRoom3 | App-eigene Room-Datenbank, Shared-Zeilenprüfungen, Single Navigation, Effects/Snackbar, Swipe, Formular/Sanitizing, Bildspeicher, Einzel-Picker, Kamera, Rendering, Seed und Shared-Fehlertext. Tests ersetzen Storage oder verwenden ihn auf Android. |
| A5_02_UsedCarsRoom3 | App-eigene Room-Datenbank, Shared-Epoch-Konverter und Zeilenprüfungen. Multi Navigation und Bottom Bar. Personen nutzen Einzelgalerie, Autos Mehrfachgalerie. Kamera, Rendering, StringProvider, Effects und Snackbar. App-Tests prüfen verschachtelte Navigation und Restoration. |
| A5_10_PeopleRetrofit | Single Navigation, REST-Modul, Mapper, lokalisierte Netzwerkfehler, `resultOf`, Effects/Snackbar, Seed, privater Bildspeicher, Einzelgalerie, Kamera, Swipe, Formular und Rendering. Shared-Fehlerressourcen und MockWebServer in Tests. |
| A5_11_NewsApiRetrofit | Multi Navigation, Bottom Bar, REST-Modul mit ApiKey-Interceptor, Mapper und Meldungen, StringProvider, Effects/Snackbar, Swipe, `resultOf` und lokale Zeilenprüfungen. Tests verwenden Connection Policy, StringProvider und teilweise den realen Interceptor. |
| A5_12_NewsApiPagingRetrofit | Gleiche Shared-Grenzen wie A5_11. `NewsPagingSource` verarbeitet den Mapper im Load-Pfad. App-Tests prüfen Paging, Integration und Restore. |
| A5_13_UsedCarsRetrofit | Multi Navigation, REST-Modul, Mapper und Meldungen. Formulare, Swipe, Einzel-/Mehrfach-Picker, Kamera, Storage, Seed und Rendering. Tests verwenden echte Storage-Varianten und Fakes. `FormInputContractsTest` erzeugt einen unverbundenen `FakeImageEdit`. |

### Art der Nutzung

| Status | Beispiele und Nachweis |
| --- | --- |
| Produktiv erforderlich | App-Imports und Aufrufe von `SwipeCard`, `ImageSelection`, `resultOf`, Sanitizing und Navigation. Koin liefert Storage, DAO, StringProvider, Retrofit und Mapper. `NetworkException` und Untertypen verbinden Datenfehler und UI-Ressourcen. |
| Ausschließlich in Tests | UUID-Helfer `emptyUuid`, `as8`, `createUuid` sowie die Domain-Variante von `toImageModel`. Der A5_13-Session-Fake wird erzeugt, aber keinem ViewModel übergeben. `Alog.reset` hält Tests voneinander unabhängig. |
| Intern benötigt | Dateinamen, Endungen, Canonical-Pfadprüfung, `storageResult`, Backstack-Helfer, Animationen, Decorators, Serializer und der Connection-Interceptor. `rememberNavKey` ist Teil der Multi-Factory und wird zusätzlich in Android-Testhosts aufgerufen. |
| Ohne erforderlichen Pfad | Session-API, allgemeines `databaseModule<TDatabase>`, `BearerTokenInterceptor`, leere Klasse `checkRows`, Shared-Permissions und unreferenzierte Strings. Das alte Kamera-Permissions-UI wird in A4_02 durch den eigenen Kamera-/Audio-Handler abgedeckt. |
| Bewusst bereitgestellt | Frühe Room-Personen-DB, externe Kamera- und Galerie-Picker, Activity-Basis, Ressourcenzugriff, Logging, Anwendungsfälle unabhängiger Navigation und technische I/O-Verträge. MediaStore und Video bleiben bereitgestellt und bekommen bei Freigabe den Standort A4_02. |

`Person`, `PersonForm`, Input-Mapping, Validatoren, EditorMode, fachliche Intents, Effects, ViewModels, UiStates, Adapter, Screens, Repository-Interfaces und Use Cases gehören zu ihren Lehrprojekten. Das schließt identische Kursbeispiele ein. `PersonDto` ist Teil der bereitgestellten Datenbank für die frühen Kapitel.

## Bildsession, privater Speicher und A4_02

### Session vollständig ausbauen (C)

`IImageEdit` und `ImageEdit` verwalten Originale, Auswahl, neu erzeugte Dateien und deren Commit/Discard. `IImageEditDelegate` und `ImageEditDelegate` koordinieren Übernahmen, Teilfehler und Bereinigung. `ImageChange` transportiert neue Pfade und Fehlerzahl. `ImageSelectionMode` unterscheidet Append und Replace. Die Factory in `imageStorageModule.kt` instanziiert `ImageEdit` auf Anfrage. Der Modulaufruf in elf Apps registriert die Factory. Eine produktive Auflösung wurde in keiner App gefunden.

Die Löschung umfasst auch `applyImages`, `claimCamera`, die Session-Normalisierung, die Listen für temporäre Dateien, die NonCancellable-Cleanup-Pfade und ihre sessionbezogenen Hilfsmethoden. `ImageEditDelegateTest` führt trotz Dateiname primär Operationen an der Session aus. `ImageEditProcessingTest` prüft den koordinierenden Delegate. Beide entfallen bei der Umsetzung zusammen mit dem Factory-Test. A4_02 entfernt den Restimport in `di/appModules.kt`. A5_13 entfernt `testing/FakeImageEdit.kt`, die tote lokale Instanz und die Restimporte `ImageEditDelegate` und `ImageSelectionMode` in `FormInputContractsTest`. `CarViewModelNetworkErrorTest` entfernt den ungenutzten Import `ImageEdit`. `IImageEditDelegate` und `ImageChange` haben keine externen Verbraucher. Dessen Gate und Assertions für normalisierte Eingabe und den gespeicherten Bildpfad bleiben bestehen. Die Picker-Tests und die Persistenztests der Apps sichern die weiterhin produktiven Abläufe.

### Private Bilddateien bleiben in Shared (A/B/D)

| Operation | Verbraucher und Schutz |
| --- | --- |
| `copyImageToAppStorage` | Formularimporte in A4_01, A5_01, A5_02, A5_10 und A5_13. Die URI wird gelesen und in eine neue UUID-Datei kopiert. MIME-/Endungswahl, leere Kopie als Fehler, Schließen der Streams und bestmögliches Entfernen einer Teildatei bleiben bestehen. |
| `createCameraImageFile` | Der externe Kamera-Picker nutzt UUID-Datei und FileProvider-URI. Die Datei entsteht vor dem Launcher-Aufruf. Die URI-Erzeugung entfernt bei einem Fehler die vorbereitete Datei, sofern das Löschen gelingt. |
| `createPrivateImageFile` | A4_02 erstellt die JPEG-Zieldatei für CameraX ohne FileProvider. Die app-eigenen Fakes bilden den Vertrag nach. |
| `confirmCameraImageFile` | Der externe Picker und `PhotoUcSave` aus A4_02 prüfen kanonische Verzeichnisgrenze, reguläre Datei und nicht leeren Inhalt. Der bestätigte absolute Pfad geht an den Aufrufer. |
| `saveDrawableToAppStorage` | Seeds ab A3_01 sowie in A4_01, A5_01, A5_02, A5_10 und A5_13. Der Formatwechsel, die Qualitätsprüfung und die Ablehnung von Pfadbestandteilen bleiben relevant. Feste Zielnamen können bei erneutem Seed überschrieben werden. |
| `deleteImageFromAppStorage` | Aufrufer löschen explizit eigene Dateien, darunter Picker-Abbruch und CameraX-Export. Null, leer und fehlend gelten als erledigt. Der Aufrufer ist aktuell für die Herkunft des Pfads zuständig. |

Keine dieser sechs Operationen dient ausschließlich der Session. Für Dateinamen mit Kollision empfiehlt sich eine exklusive Reservierung. `FileOutputStream(targetFile)` öffnet im Ist-Stand den festen Namen direkt. Der Catch-Pfad kann bei einem Kompressionsfehler auch eine zuvor vorhandene Datei entfernen. Für die spätere Freigabe bietet sich folgender Ausschnitt an.

```kotlin
// Heute öffnet der Stream auch eine vorhandene Datei zum Schreiben.
val targetFile = File(storageDirectory, safeFileName)

// Entwurf für die Wiederverwendung des bestehenden UUID-Pfads.
val targetFile = createImageFile(extension = format.extension)
```

Der zweite Ausschnitt passt nur mit freigegebenem Seed-Vertrag und geklärter Semantik von `fileName`. Alternativ reserviert der Speicher zuerst den gewünschten Namen exklusiv und wählt bei Kollision einen eindeutigen Namen. Für beide Varianten ist der zurückgegebene Pfad maßgeblich. Fehler dürfen nur eine Datei entfernen, die dieser Aufruf angelegt hat. Vor der Entscheidung sind erneute Seeds und vorhandene Room-Pfade zu prüfen. Für `deleteImageFromAppStorage` ist eine engere Pfadgrenze ebenfalls eine Vertragsfrage. Zuerst klären, welche Altpfade absichtlich zum Löschen übergeben werden. Systematische Suche oder Löschung verwaister Bilder ist aus dem Ablauf ausgeschlossen.

Der externe `CameraPickerHandler` besitzt den vorbereiteten Pfad bis zur Bestätigung oder zum Abbruch. `rememberSaveable` und der Activity-Result-Launcher halten den Übergang über Recreation. Ein Busy-Guard verhindert einen zweiten Auftrag. Galerie-Picker liefern URIs an aktuelle Callbacks über `rememberUpdatedState`. Der Single-Picker filtert null, der Mehrfach-Picker die leere Liste. `ImageSelection`, `ImageSelectionButtons` und `ImageRenderer` übernehmen UI, Accessibility und Callback-Weitergabe. Sie behalten ihre Rolle. Coil löst als Modell lokale Pfade, Content-/File-URIs und HTTP(S) unterschiedlich auf.

### Verlagerung der A4_02-exklusiven Ausstattung (D)

| Shared-Dateien | Ziel und Abhängigkeit |
| --- | --- |
| `data/local/io/ImageMediaStore.kt`, `domain/images/IImageMediaStore.kt` | A4_02-Datenschicht und Domain. `PhotoUcSave` prüft den privaten Pfad, exportiert und gibt das Ergebnis an die CameraX-App. MediaStore-Publish, Streaming und die vorhandene Rückabwicklung bei Fehlern mitnehmen. |
| `data/local/io/VideoMediaStore.kt`, `domain/images/IVideoMediaStore.kt` einschließlich `PendingVideo` | A4_02-Datenschicht und Domain. `CameraViewModel` und `VideoUcFinish` besitzen Aufnahme, Descriptor und Abschluss. `IS_PENDING`, Publish/Abort, Aufräumen und Altgerätepfad zählen zum Verhalten. |
| `ui/images/VideoPickerActions.kt`, `VideoPickerHandlerSingle.kt`, `VideoPlayer.kt` | A4_02-Video-UI. `VideoViewerAdapter` ruft den Picker auf, `VideoViewerScreen` den Player. `VideoPlayer` pausiert bei ON_STOP und gibt den Player beim Verlassen frei. Vier Player-Strings in beiden Sprachen und die benötigten Media3-Abhängigkeiten folgen. |
| `di/imageStorageModule.kt` | Beide MediaStore-Bindings wandern in die App-DI. Die elf bisherigen Modulaufrufe behalten den privaten Speicher. `SharedModulesTest` prüft danach den verbleibenden Singleton und A4_02 die lokalen Bindings. |

**Abnahme.** A4_02 muss Foto speichern, Video beenden oder abbrechen und ein Video auswählen und abspielen können. App-Tests für Kamera, Audio und Descriptor bleiben gültig. `ImageMediaStoreTest` und `ImageMediaStoreInstrumentedTest` wandern mit. Die Verlagerung erhält den Android-26-Mindeststand und die Legacy-Pfade unter Android 10. Das verknüpfte Testpaket sollte den Video-Publish-/Abort-Pfad und die Player-Freigabe an ihrem neuen Standort absichern. Ein `storageResult`-Import aus Shared ist wegen `internal` an dieser Grenze ungeeignet. `resultOf` ist bereits als öffentlicher Vertrag verfügbar.

Die alte `CameraPermissionHandler`-Datei hat keine produktive A4_02-Verwendung. Die App besitzt `CameraAndAudioPermissionsHandler` und ein eigenes `findActivity`. `PermissionReport` und `StepPermissionButton` haben ebenfalls keinen Verbraucher. Diese drei Dateien sind Löschkandidaten. CameraX, seine eigenen Berechtigungen und die unterstützende Implementierung werden weiter angeboten.

## Effects und Snackbar

| Öffentliche Schnittstelle | Verantwortung und Entscheidung |
| --- | --- |
| `IEffectSource<E>` | Flow für den konsumierenden Adapter. ViewModels delegieren die Implementierung. A |
| `EffectDelegate<E>` | Ein gepufferter Channel pro Erzeuger. `receiveAsFlow` verteilt Events an Empfänger, mehrere Collector bilden keine Broadcast-Schnittstelle. Ein aktiver Collector pro Quelle ist die Kursverwendung. A |
| `EffectDispatcher<E>` | Übersetzt Resource-/String-Texte in fachliche Effects, loggt Ursachen und sendet über denselben Delegate. Suspendierende Varianten laufen im Aufrufer. `launch*` startet im übergebenen Scope und liefert einen Job. A/B |
| `EffectHandler` | `LaunchedEffect(effects)` sammelt und verarbeitet Effects nacheinander. Der Collector lebt mit der Composition. Ein aktiver Entry wird in den Apps gesteuert. Die API hat kein STARTED-Gate und kein Replay für einen bereits entnommenen Effect. A |
| `SnackbarController` | Startet Anzeigejobs im übergebenen UI-Scope. Kurze Meldung, lange Fehlermeldung mit Dismiss-Aktion, lange Action-Snackbar mit getrennten Action-/Dismiss-Callbacks. Der Host serialisiert wartende Aufrufe. A |
| `rememberSnackbarController` | Bindet Controller und Composition-Scope an den Host. `AppNavigation` hält den gemeinsamen Zustand über den Screenwechsel. A |

Die suspendierenden Dispatcher-Aufrufe erhalten die Reihenfolge innerhalb derselben Coroutine. Das ist bei Save, Ergebnis und anschließender Navigation relevant. `launch*` eignet sich für Intent-Einstiege mit fachlich unabhängigem Versand. Mehrere gestartete Jobs haben keinen eigenen Ordnungsvertrag. Ein voller Puffer suspendiert. Cancellation beendet einen wartenden Send. StringProvider- und Factory-Fehler gehen an den Aufrufer des suspendierenden Aufrufs oder an dessen Scope bei der Launch-Variante. Sie erzeugen keinen sekundären Fehler-Effect. Getrennte Abstraktionen für Source, Transport, Versand und Collection bewirken hier eine klare Trennung der Eigentümer. A4_02 und einzelne Testhosts verwenden Delegate und Handler direkt.

**Vereinfachung B.** `showError(resId, ...)` prüft Cancellation und Kontext, löst die Ressource und ruft die String-Variante auf, die Eingabe und Kontext erneut prüft. Ein privater Pfad kann die zwei öffentlichen Einstiege aufnehmen. Die Prüfung muss vor Auflösung und Logging liegen. `emit` bleibt der geschützte Sendepunkt. Gleiches gilt für die beiden Message-Varianten, wenn die Umsetzung lesbarer wird. Der Nutzen ist eine einzige Stelle für die Reihenfolge von Prüfung, Ressourcenzugriff, Logging und Factory. `EffectDispatcherTest` deckt die Reihenfolge, unterbrochene Aufrufer, Testgrenzen für den Scope und nicht konfigurierte Message-Factory ab. `launchShowMessage(String)` wird zurzeit nur in Tests verwendet. Den symmetrischen Einstieg und den Job-Vertrag beibehalten, solange ihr Entfall keinen klaren Vorteil bringt.

**Snackbar-Abläufe.** A3_04 löst `ConfirmRemove` ausschließlich im Action-Callback aus. A3_05 blendet lokal aus, sendet einen Undo-Effect und hält das Element über den Listenabgleich. Undo blendet es ohne Repository-Write wieder ein. `Dismissed` übergibt die vorgesehene Löschung an das App-ViewModel. Beim Fehler ruft die App `restore` auf und zeigt die Person wieder an. `IVisualRemoval` und `VisualRemovalDelegate` verwalten die technische Sichtbarkeit bis zur Bestätigung des Datenstroms. Sie kennen keine Person und keinen Write. Die langlebige Aufgabenverteilung bleibt in der App. Die generische Visibility-Hilfe hat nur A3_05 als Produktionsverbraucher. Eine Verlagerung dorthin ist eine separate D-Option, aktuell ohne Priorität.

`SnackbarHostState` ist die vorhandene Warteschlange. Der Shared-Controller besitzt weder eine zweite Queue noch einen eigenen Timeout oder eine Wiederanbindung an einen neuen Host. Beim Navigationwechsel hält das App-Dach Host und Scope. Nach akzeptiertem `navigateBack(..., SAVE)` startet das App-Dach die Erfolgsmeldung. In einer verlassenen Composition wird der Anzeigejob abgebrochen. Cancellation ist dabei kein `Dismissed`. Das ist für die Löschbestätigung richtig. Bei A3_05 kann eine ausstehende Löschung im fortlebenden ViewModel nach Activity-Recreation ausgeblendet bleiben, bis eine neue Zustandsverarbeitung sie sichtbar macht. Dieser Fall muss mit einem echten Lifecycle-Test belegt werden. Eine Korrektur gehört zur App und darf Lifecycle-Abbruch nicht versehentlich als bestätigte Löschung deuten. Geänderte Animationen, Host-Überblendung und Material-Timeout mit Accessibility sind kein Grund für eine zweite Queue oder zusätzliche Zeitmessung.

## Navigation

| Prüfpunkt | Single | Multiple |
| --- | --- | --- |
| Fabrik und Zustand | `rememberSingleNavigationState(startKey)` hält einen NavBackStack und eine stabile, lesbare Ansicht. | `rememberMultiNavigationState(topLevelKeys)` validiert feste, geordnete Roots und hält je Root einen Backstack; selektierter Root wird separat wiederhergestellt. |
| Aktiver Visit | Wertgleichheit des obersten Keys. Fachliche Keys enthalten eine Visit-Identität, auch bei gleicher Person-ID. | Vergleich von ausgewähltem Owner und oberstem Key dieses Backstacks. Gleichwertige Keys in verschiedenen Tabs behalten ihren Owner. |
| `from`, abgelehnte Navigation | Verdeckter, alter oder bereits entfernter Entry scheitert vor Mutation. Der Root bleibt erhalten. | Dasselbe plus Owner-Prüfung. Späte Effects eines anderen Tabs dürfen weder pushen noch poppen. |
| Entry und Zustand | SaveableStateHolder- und ViewModelStore-Decorator erhalten überdeckte Formular-/Listen-Entries. Gepoppte Entries werden freigegeben. | Je Root bleiben die Decorators erhalten. Das Display nutzt Start- und ausgewählten Stack. Die EntryProvider werden je Owner aufgelöst. Tab-Wechsel erhält auch unsichtbare Stacks, Scroll- und Formularzustand. |
| Restoration | Nav3 stellt die Originalwerte inklusive Visit-ID wieder her. Die App liefert serialisierbare Keys. | `TopLevelKeyStateSerializer` delegiert an den NavKey-Serializer. Ein lesbarer unbekannter Key fällt auf den ersten Root zurück. Ein fehlerhaftes Format bleibt ein Fehler. |
| Back und Predictive Back | System Back poppt mit CANCEL. Am Root liefert der Navigator false, und das Display kann die Activity beenden. Predictive Back nutzt die Nav3-Transition. | Erst den aktiven Detail-Stack poppen, dann am Tab-Root zum Starttab wechseln, zuletzt Activity beenden. Das Display nutzt dieselben technischen Übergänge. |
| Transition und PopReason | SAVE und CANCEL wählen unterschiedliche Übergänge. Der Setter bleibt intern. Ablehnung darf einen gültigen Grund nicht überschreiben. | Wie Single. Die App übergibt die Dauer. Tab-Auswahl bleibt getrennt von Pop. |

Ein spät eintreffendes Save eines alten Visits schließt keinen neu geöffneten Editor. Die App-Adapter konsumieren den Back-Intent während `Saving` über ihre Navigation-Back-Handler und sperren fachliche Abbruchpfade. Shared kennt keine fachlichen ViewModels. App-Tests mit realen Keys und verschachtelten Editoren prüfen diese Integration. Der Shared-Testhost prüft Besitz, State Restoration, Guard und Freigabe technischer Entries. Das `SnackbarHostState` am App-Dach schützt die Erfolgsmeldung über den akzeptierten Pop.

**B-Vorschlag.** `MultiNavigator.onSystemBack()` schreibt CANCEL zurzeit bereits vor der Prüfung des Start-Roots. Der Single-Navigator schreibt den Grund erst bei akzeptiertem Pop. Für Multi den Schreibzugriff in die beiden tatsächlich konsumierten Pfade verschieben. Das verhindert eine grundlose Änderung der letzten Pop-Information. Nachweisen mit Root und zuvor gesetztem SAVE. Der `remove`-Guard in `BackStackOperations.kt` bleibt lokaler Schutz des Root-Vertrags. Separate eigene Log-Tests können zusammengelegt werden, sofern die weiter zugesicherten Logs erhalten bleiben. Die kleine Überschneidung zwischen den Varianten rechtfertigt keine Basisklasse. Optionen wie eine Änderung an `rememberNavKey`, am öffentlich lesbaren Stack oder am Display-Callback benötigen eigene Freigabe. Der vorliegende Entwurf setzt sie nicht voraus.

## Result, Cancellation und Ressourcenbesitz

`resultOf` setzt den Kursvertrag am Erzeuger um. Der Block liefert einen Wert oder wirft. Cancellation wird vor dem allgemeinen Catch weitergeworfen. `mapException` erhält die Ursache dort, wo die App einen technischen Mapper braucht. Eine vom Mapper selbst geworfene Exception verlässt `resultOf`; die vorgesehenen Mapper geben bei üblichen Fehlern ein Throwable zurück. `onFinally` läuft bei Erfolg, Fehler und Cancellation. Für diesen optionalen Parameter wurde in den 17 Apps kein Aufruf gefunden. Seine Entfernung betrifft die öffentliche Signatur und bleibt eine D-Option. Ein Cleanup, das selbst fehlschlägt, kann den ursprünglichen Ausgang überdecken. Das soll ein KDoc erklären, solange der Parameter angeboten wird.

`storageResult` ist derselbe Grundvertrag für die nicht suspendierenden Speicherblöcke in einem suspendierenden `withContext(IO)`. `resultOf` lässt sich dort direkt anwenden. Dadurch kann der interne Wrapper nach der A4_02-Verlagerung entfallen. `mapException` bleibt im Netzpfad, wo der Nutzen belegt ist. `NetworkExceptionMapper.map` und `userMessageOr` sind selbständig aufrufbare APIs für beliebige Throwables. Ihre explizite Cancellation-Semantik gehört zu diesen Verträgen. Sie ist unabhängig von der fehlenden Notwendigkeit, in App-Aufrufern alle vertragskonformen Results nochmals auf Cancellation zu prüfen. Der nur in der Session vorhandene defensive Recheck eines `Result.failure(CancellationException)` entfällt samt Test-Fake bei deren Ausbau.

### Alle produktiven Coroutine-Kontextprüfungen in Shared

| Komponente | Prüfung | Geschütztes Verhalten | Erforderlich? | Begründung |
| --- | --- | --- | --- | --- |
| `EffectDispatcher.emit` | `ensureActive()`, Z. 33 | Unterbrochener Aufrufer puffert keinen Effect. | Ja | Ein Send mit freiem Kanalpuffer kann ohne Suspension durchlaufen. Der Test `cancelledCaller_cannotSendEvenWhenTheChannelHasSpace` schützt diesen Vertrag. |
| `EffectDispatcher.showError(String)` | `ensureActive()`, Z. 53 | Kein Log oder Fehler-Factory-Aufruf bei unterbrochenem Aufrufer. | Ja, am gemeinsamen Einstieg | Die spätere Send-Prüfung würde Logging und Erzeugung schon zulassen. |
| `EffectDispatcher.showError(Int)` | `ensureActive()`, Z. 68 | Kein Ressourcen-Lookup nach Cancellation. | Ja, am gemeinsamen Einstieg | Ressourcenzugriff geschieht vor dem delegierten String-Aufruf. Ein gemeinsamer verzögerter Resolver akzeptiert dieselbe Garantie mit einer Prüfung vor dem Lookup. |
| `EffectDispatcher.showMessage(String)` | `ensureActive()`, Z. 89 | Kein Factory-Aufruf und kein Konfigurationsfehler nach Cancellation. | Ja, am gemeinsamen Einstieg | Der Factory- und CheckNotNull-Pfad ist synchron. |
| `EffectDispatcher.showMessage(Int)` | `ensureActive()`, Z. 102 | Kein Ressourcen-Lookup nach Cancellation. | Ja, am gemeinsamen Einstieg | Dieselbe Reihenfolge wie beim Error. Der Send-Guard bleibt für direkte `emit`-Aufrufe und als letzte Dispatch-Grenze. |
| `ImageEditDelegate.importGallery` | `ensureActive()`, Z. 50 vor der nächsten URI | Keine weiteren Kopien für eine abgebrochene Session. | Ja im Ist-Pfad, danach entfällt sie | Ein Storage-Fake oder eine unmittelbar zurückkehrende Operation garantiert an der Aufrufstelle keine Suspension. Jede zusätzliche Kopie verändert Dateien. |
| `ImageEditDelegate.importGallery` | `ensureActive()`, Z. 60 nach der Kopierschleife | Ein abgebrochener Import ändert weder Auswahl noch Besitz der Kopien. | Ja im Ist-Pfad, danach entfällt sie | Eine abgeschlossene Kopie kann verspätet eintreffen. Der Guard hält die Kopien im Cleanup-Pfad. |
| `ImageEditDelegate.acceptCamera` | `ensureActive()`, Z. 82 vor Übernahme | Abgebrochenen Kamera-Pfad nicht in die Session übernehmen. | Ja im Ist-Pfad, danach entfällt sie | Ein beanspruchter Pfad darf auf Abbruch hin zurückgegeben oder gelöscht werden, bevor die Session ihn übernimmt. |

`NonCancellable` in den Session-Cleanup-Pfaden ermöglicht Löschen bekannter temporärer Dateien nach Abbruch. Die Aufrufe verschwinden mit der Session. Shared verwendet produktiv kein `CoroutineStart.UNDISPATCHED`. Die A5_13-Fixture `GalleryImageIntegrationTest` startet damit einen Collector vor dem auslösenden Intent. Der Startmodus kontrolliert dort die Testreihenfolge. `isActive` in den Navigationszuständen prüft Visits und den Owner, unabhängig von Coroutine-Jobs.

| Konstruktion | Empfehlung und Wirkung |
| --- | --- |
| `try/finally` im Kamera-Picker | Vorbereitung und Verarbeitung geben ihren Busy-Zustand auch bei Abbruch frei. Beibehalten und Result-/Launcher-Pfade getrennt prüfen. |
| `catch` um Kamera-Launcher | Fehler beim Start trennen sich von Storage-Results. Der aktuelle Catch setzt den Pending-Pfad zurück und versucht Cleanup vor dem Cancellation-Test. Für normale Startfehler sinnvoll. Bei tatsächlich geworfener Cancellation sollte kein Fehler-Callback aus dem Cleanup folgen. Nur mit reproduzierbarem Pfad ändern. |
| `withContext(IO)` und Datei-I/O | Blocking I/O hat keinen kooperativen Abbruch pro gelesenem Byte. Die Rückkehr kann ein fertiges Result wegen Cancellation verwerfen. Ein einzelnes übrig gebliebenes, unverknüpftes Bild ist laut Kursmaßstab tolerierbar. Ein bevorzugter Test sichert die bekannte Dateikollision und die Producer-Fehler statt einer allgemeinen Suche nach Restdateien. |
| MediaStore-`catch`, `use`, `PendingVideo.close` | Streams und Descriptor halten Ressourcen. IS_PENDING verhindert Sichtbarkeit halbfertiger scoped Medien. `runCatching` in `close` ist synchron und behandelt Close bestmöglich. Es erzeugt keinen öffentlichen Result-Vertrag. Cleanup darf bei einer Folgeexception den anfänglichen Fehler möglichst erhalten. Bei der Verlagerung Verhalten und Tests übernehmen. |
| `try/catch` in Retrofit und Paging | Technische Klassifikation bleibt im Mapper. Entitätsspezifische Entscheidungen wie 404 → null bei einer Suche oder der 409-ProblemDetails-Pfad werden vorher in der App getroffen. Paging liefert seinen eigenen Load-Fehlertyp. |

## Netzwerk, Room, Compose und Utilities

### Netzwerk und Retrofit

`networkModule` erstellt per Koin genau einen OkHttpClient, einen `Json` und einen Retrofit-Client je App-Registrierung. Die Apps erhalten den Mapper aus demselben Modul. Retrofit verwendet den Client mit seinen Interceptors und den Kotlinx-Converter. Typisierte DTOs liegen in den Apps. JSON ignoriert unbekannte Felder, lässt implizite null-Werte zu und nutzt Defaults für coercible Werte. BASIC-Logging nutzt die isDebug-Einstellung. Die Maskierung von Authorization, Cookie, Set-Cookie und X-Api-Key schützt bei ausführlicheren Logging-Stufen. A5_11/12 fügen den API-Key-Interceptor vor dem Logging ein. Der Shared-Bearer-Interceptor hat keinen benötigten Verbraucher und keine DI-Registrierung. Beispielmaterialien, die ihn noch zeigen, sind bei der späteren Dokumentationsabnahme zu prüfen.

| Fall | Aktueller Pfad und Entwurf |
| --- | --- |
| Emulator/Loopback | `10.0.2.2`, `localhost`, `127.0.0.1` und `::1` erhalten NONE. Keine Abfrage der aktiven Netzwerkfähigkeiten. Ein B-Schritt kann den vorhandenen No-op-Interceptor im Builder unter NONE überspringen, falls das die Konfiguration lesbarer macht. Koin-Auflösbarkeit und Reihenfolge der anderen Interceptors bleiben erhalten. |
| LAN | Private IPv4-Hosts und `.local` erhalten LOCAL_NETWORK. Das aktive Standardnetz benötigt WLAN oder Ethernet. Unvalidiertes WLAN darf einen lokalen Server erreichen. Die Prüfung beantwortet keine Erreichbarkeitsfrage. |
| Internet | Andere Hosts erhalten INTERNET mit INTERNET und VALIDATED am Android-Standardnetz. A5_11/12 verwenden das mit NewsAPI. Verbindungsfehler, DNS und Ausfälle nach Vorprüfung bleiben im HTTP-Client/Mapper. |
| Fehler | Der Mapper erhält Cause und HTTP-Code. Er trennt DNS/Connect, Socket-/Call-Timeout, HTTP und übrige I/O-Fehler. Die OkHttp-5.5.1-Timeout-Signatur ist versionsgebunden und durch einen realen Test abgesichert. `userMessageOr` lokalisiert und nutzt sonst den fachlichen Fallback. |
| ProblemDetails | A5_13 wertet beim Testfahrt-Write den Error-Body des 409 lokal aus und schließt ihn. Das fachliche Feld bestimmt die Meldung. A5_10 und die übrigen A5_13-Entitäten verwenden ihren HTTP-Vertrag und Mapper. Ein generischer Shared-ProblemDetails-Parser würde den konkreten Verbraucher nicht vereinfachen. |

Die Vorabprüfung läuft im produktiven Shared-Client einmal pro Request. Demo-/Integrationstests können Checker und Policy separat prüfen. Eine Möglichkeit zur Reduktion zusätzlicher Infrastruktur ist das Weglassen des No-op-Interceptors unter NONE. Eine generelle Entfernung der Policy würde Fehlerarten und Verhalten bei unvalidiertem oder fehlendem Netz ändern und erfordert einen fachlichen Entscheid. Timeouts, Endpoint-Konfiguration, TLS-/Cleartext-Entscheide der Apps und die REST-Verträge bleiben für die Konsolidierung fest. `prettyPrint` ist ein ungenutzter öffentlicher Debug-Parameter. Seine Entfernung hat geringe Priorität.

### Room

> Seit PD01 liegen die folgenden Teile und der Seed in [PeopleData](../../PeopleData/readme_ger.md). Seit PD03 registriert `databaseModulePerson` auch `Seed` und `SeedDatabase`.

`databaseModulePerson` registriert `AppDatabasePerson` und den generierten `IPersonDao` als Singletons. Die Datenbank verwendet den gebündelten SQLite-Treiber und den angegebenen Query-Kontext. `PersonDto` hat persistierte Felder und eine UUID-Standardeinstellung. `observeAll` liefert einen reaktiven Flow mit sortierten Einträgen. CRUD, Count, Primärschlüssel und ISO-Instant-Konverter sind belegt. `InstantEpochConverters` wird in A5_02 separat für die lokale Zeitpersistenz genutzt. ISO- und Epoch-Formate enthalten eigenständige Datenverträge. Ein gemeinsamer Konverter wäre hier keine sinnvolle Vereinfachung.

Der Seed liegt pro App und verwendet den DAO bzw. das jeweilige Repository. Er benutzt beim Bilder-Seed den privaten Bildspeicher. Shared liefert die Datenbank-Infrastruktur. Das generische `databaseModule<TDatabase>` bindet keine verwendete App ein. A5_01 und A5_02 besitzen ihre Datenbankkonfiguration. `checkInserted`, `checkUpdated` und `checkDeleted` prüfen echte Zeilenresultate für die lokalen Repositories in A5_01/02 und den gespeicherten News-Bestand in A5_11/12. Die leere Klasse `checkRows` erfüllt keinen dieser Verträge.

### Weitere Funktionen

| Bestandteil | Entscheidung |
| --- | --- |
| `SwipeCard` | A. Der Zustand springt vor dem Detail-/Delete-Callback auf Settled. `rememberUpdatedState` hält den aktuellen Callback. Das verhindert erneutes Löschen beim Wiedererscheinen eines animierten Elements. Der separate Komponententest prüft beide Richtungen und Restoration. |
| `InputValueString` | A. Gibt Rohtext an den Aufrufer, zeigt Validierungsrückmeldung bei Done und entfernt die alte Meldung bei Neueingabe. Fachliche Normalisierung bleibt in der App. |
| `ScrollToItemIfNotVisible` | A. A3_05 scrollt nach Wiederherstellung nur bei Bedarf. Der stabile Schlüssel schützt bei Listenänderung und ist Teil des Kurses. |
| `ui.common.toImageModel` | A. Der Render-Pfad unterstützt File, Content-/File-URI und HTTP(S). Die zweite Domain-Extension ist allein für Tests erreichbar und unterstützt HTTP(S) anders. Löschung der Domain-Variante ist sicherer als Zusammenführen zweier Verträge. URI, Datei und HTTP-Modell des verbleibenden Pfads prüfen. |
| `sanitizeEmailInput`, `sanitizePhoneInput` | A. Zeicheneingabe, Tastatur-Normalisierung, Umlaut-/Diakritika-Verhalten und Längenbegrenzung sind von mehreren Apps verwendet. Deutsche Transliteration und Sonderzeichen sind Teil des beobachteten Vertrags. Die doppelte Behandlung von Trema vor/nach Vokal ist bei Bedarf mit Beispielen zu klären. Der Entwurf streicht keine Eingabefälle. |
| `newUuid`, `Alog`, `BaseActivity` | A/E. UUID, JVM-/Android-Logging und Activity-Setup sind wiederverwendbar. `Alog.e` meldet die Cause über Logcat und ruft anschließend `printStackTrace` auf. Ein B-Schritt kann die doppelte Android-Ausgabe beseitigen, sofern beim JVM-Pfad der Stacktrace bleibt und die Log-Tests den vereinbarten Vertrag sichern. Kein allgemeines Logging-Framework. |
| `IStringProvider`, `StringProvider`, `utilitiesModule` | A. Ein Ersatzpunkt für Android-Ressourcen in ViewModel-Tests. Der echte Provider und Varargs bleiben für Lokalisierung wichtig. |
| Dispatcher und Zeit | Shared injiziert IO-/Query-Kontexte über Speicher- und DB-Konfiguration und nutzt keinen zentralen Dispatcher-Container. Zeit und Datum betreffen die Instant-Konverter und die Timestamp-Dateinamen des Videodienstes. Fachliche Preise, Terminformate, Validierung und Uhren bleiben in den Apps. |

## Änderungskatalog und Freigabe

**A** bewahrt die Infrastruktur. **B** vereinfacht intern bei gleichbleibendem öffentlichen Vertrag. **C** entfernt einen unbelegten Pfad vollständig aus Shared. **D** ändert Standort oder öffentlichen Vertrag mit Auswirkungen auf Apps oder Testhosts und braucht gesonderte Architekturfreigabe. **E** betrifft ausschließlich Sprache. C-Kandidaten mit öffentlicher Sichtbarkeit werden vor Freigabe gegen Lehrmaterial und Auslieferung geprüft. Der Katalog nennt auch die erforderlichen App-Restarbeiten zur Session.

| ID | Gegenstand, heutige Aufgabe und konkretes Problem | Geplante Änderung und Nutzen | Verbraucher, Tests und Risiko | Shared-Kotlin-Reduktion |
| --- | --- | --- | --- | ---: |
| C1 | `ui/images/ImageEdit.kt`, `ImageEditDelegate.kt`, `domain/images/IImageEdit.kt`, `IImageEditDelegate.kt`, `ImageChange.kt`, `ImageSelectionMode.kt`, Factory/Imports in `di/imageStorageModule.kt`. Zustandsverwaltung, Import und Session-Rollback ohne produktive Auflösung. | Sechs Dateien und Factory entfernen. Reduziert den Bildpfad auf die tatsächlich genutzten Operationen. | Vor Typentfernung A4_02-Import und die A5_13-Reste in `FakeImageEdit`, `FormInputContractsTest` und `CarViewModelNetworkErrorTest` behandeln. `ImageEditDelegateTest`, `ImageEditProcessingTest` und einzelner Factory-Test entfallen. `FormInputContractsTest` behält Gate und Assertions. Wichtigstes Risiko ist eine verborgene DI-Auflösung. | ca. 193 |
| C2 | `data/network/BearerTokenInterceptor.kt`. Statischer Bearer-Header ohne Verwendung im Kurs. | Datei entfernen. Kurs-API-Key und zusätzliche Interceptors bleiben nutzbar. | Keine produktiven Verbraucher oder relevanten Tests. Historische Lehrreferenzen prüfen. | 22 |
| C3 | `di/databaseModule.kt`. Generische Room-Koin-Fabrik ohne Verbraucher. | Entfernen. Bereitgestellte Personen-DB und lokale A5-Konfigurationen bleiben. | Keine Auflösung gefunden. README nennt sie als API; Lehrreferenzen abgleichen. Existing DAO-/DI-Tests bleiben. | 23 |
| C4 | `ui/permissions/ButtonStepPermission.kt`, `CameraPermissionHandler.kt` samt `findActivity`, `PermissionReport.kt` samt `PermissionEntry`. Unbenutzte generische Permission-UI/Debug-Auswertung. | Drei Dateien entfernen. In beiden Sprachdateien `action_ok`, `action_cancel`, `action_open_settings`, `permission_camera_rationale`, `permission_camera_settings` danach entfernen. | A4_02 nutzt den eigenen Handler samt eigenen Ressourcen. Dessen Instrumentation bleibt. Risiko bei externen Beispielen und gleichnamigen App-Ressourcen; nur Shared-IDs anfassen. | 171 |
| C5 | `domain/utilities/checkRows.kt`. Leere Klasse ohne Vertrag. | Entfernen. Zeilenprüfungen in `data/local/checkDataRows.kt` behalten. | Keine Verbraucher/Tests für die leere Klasse. Room-/News-Tests decken die wirklichen Funktionen. | 3 |
| C6 | `domain/utilities/convertUUID.kt`. Sentinel, Kürzung und fest formatierte ID sind ausschließlich testgenutzt. | `emptyUuid`, `String.as8`, `createUuid` samt ungenutztem Import entfernen. `newUuid` bleibt. | Vier Tests in `UuidUtilitiesTest` entfallen. Keine produktive Zeichenformatierung oder Seed-Identität betroffen. | ca. 9 |
| C7 | `domain/utilities/toImageModel.kt`. Alte Nur-lokal-Variante doppelt den Rendering-Einstieg. | Domain-Extension und ihre Tests entfernen. `ui/common/toImageModel.kt` bleibt die Rendering-Grenze. | Nur `ToImageModelTest` nutzt sie. HTTP(S)-Vertrag der UI-Version erhalten. | 9 |
| C8 | Beide `res/values*/strings.xml`. `action_save`, `action_enable_steps` sind unreferenziert. | Shared-Strings entfernen. | App-eigene gleichnamige Strings bleiben. Der Permission-Button verwendet aktuell einen String-Literal. | 0 |
| B1 | `data/local/io/StorageResult.kt` mit Aufrufen in den drei Storage-Klassen. Doppelter Result-Catch. | `resultOf` in den jeweiligen IO-Blöcken verwenden und internen Wrapper entfernen. Ein Producer-Vertrag für Cancellation. | ImageFileStorage und die beiden MediaStore-Dienste. `StorageResultTest`-Prüfziele den bestehenden `ResultOfTest` zuordnen und Producer-Integration erhalten. Reihenfolge von Dispatcher, Cleanup und Catch erhalten. | ca. 11 nach D1 |
| B2 | `ui/effects/EffectDispatcher.kt`. Verschachtelte Overloads prüfen denselben synchronen Einstieg mehrfach. | Gemeinsamer privater Error-Pfad und bei gleicher Lesbarkeit Message-Pfad. Prüfen vor Ressource, Log und Factory. Geschütztes Emit bleibt. | A3_02–05, A4_01 und A5-Apps. `EffectDispatcherTest` vollständig erhalten. Ressourcenzugriff bei Abbruch und Send-Reihenfolge sind Risiken. | ca. 0–4 |
| B3 | `ui/navigation/multiple/MultiNavigator.kt`. Root-Back kann den Pop-Grund ohne Backstack-/Tab-Änderung zurücksetzen. | CANCEL nur in konsumierten Zweigen setzen. Angleichung an den beobachtbaren Guard-Vertrag ohne Umbau der Displays. | A5_02 und A5_11–13. Ergänzung in `MultiNavigatorTest`; Restore/Back-Tests unverändert nötig. Bei abweichendem bewusstem Root-Vertrag Änderung verwerfen. | ca. −1 bis 0 |
| B4 | `di/networkModule.kt`. NONE bindet für den normalen Request einen Interceptor ein, dessen Prüfung sofort zurückkehrt. | Kleinere Konfigurationsoption, nur falls im Builder lesbarer. Registrationen beibehalten, automatische Policy unverändert. | Vier Retrofit-Apps, News-Integration und `NetworkModuleTest`. Interceptor-Order und Debug-Logs sind Abnahmepunkte. | ca. −2 bis 0, optional |
| B5 | `domain/utilities/Loggers.kt`. Doppelter Stacktrace im Android-Pfad. | Android-Log-Ausgabe einmal, bisherige JVM-Diagnose inkl. Cause beibehalten. | Alle Apps und `AlogTest`. Auf konkrete doppelte Ausgabe in Logcat prüfen und beabsichtigte Diagnosesichtbarkeit erhalten. | ca. 0, optional |
| B6 | `Shared/build.gradle.kts`. Doppelte ExoPlayer-Deklaration, Gson-Converter/Gson ohne Quellenpfad; weitere Kandidaten unten. | Doppelte Deklaration und nach Classpath-Abgleich ungenutzte Kanten entfernen. | Alle App-Builds. Retrofit-/Coil- und A4_02-Testkompilierung absichern. | 0 |
| D1 | MediaStore/Video-Dateien, Bindings und Ressourcen aus dem Abschnitt A4_02. Aktive Infrastruktur in einem von 17 Projekten. | API, Ressourcen, Tests und benötigte Media3-Konfiguration nach A4_02 übernehmen. Shared-Image-Storage-DI erhält eine Aufgabe. | A4_02 und Shared-Module-Test. Alle 17 App-Builds absichern. Legacy-Dateipfade, Descriptor, Export/Publish, Cancellation und Lifecycle bleiben fachliche Risiken. | ca. 694 verlagert |
| D2 | `IImageFileStorage.kt` und `ImageFileStorage.kt`. Seed-Namen können überschreiben. Lösch-API akzeptiert vom Aufrufer gelieferte absolute Pfade. | Vertrag für exklusive Anlage bei Seed-Kollision festlegen. Separat über eine strengere Löschgrenze entscheiden. | A3_01–05, A4_01, A5_01/02/10/13 Seeds; A4_02 und Picker für Löschpfade. Kollisionstest mit vorhandenen Bytes und Save-Fehler, bestehende Runtimes behalten. Risiko bei erneutem Seed, bisherigen Pfaden und Koin-Fakes. | ca. −8 bis 0, offen |
| D3 | `domain/utilities/resultOf.kt`, `di/networkModule.kt`. `onFinally` und `prettyPrint` haben keine angegebenen App-Aufrufe. | Optionale API-Verschlankung, falls die jeweiligen Verträge nach Architekturabnahme entfallen dürfen. | Source-/binäre API, Kursbeispiele und Tests auf Caller prüfen. `mapException` und wählbare Verbindungs-/Timeout-Konfiguration verbleiben. | ca. 5, optional |
| D4 | `domain/IVisualRemoval.kt`, `ui/removal/VisualRemovalDelegate.kt`. Sichtbarkeitskoordination mit einem produktiven Verbraucher. | Option, beide Dateien und Tests nach A3_05 zu verlagern. In diesem Entwurf als technische Hilfe beibehalten. | A3_05-Undo und `VisualRemovalDelegateTest`. Risiken sind Commit/Flow-Reihenfolge und Restore bei Fehler. | 54 verlagert, optional |

Die Estimates zählen entfernte Codezeilen netto. Ein negativer Reduktionswert bedeutet wenige zusätzliche Codezeilen. Die Verlagerung nach A4_02 umfasst rund 679 Zeilen in sieben Dateien und rund 15 Zeilen Koin-Bindings/Imports. Kotlin-Zeilen in A4_02 steigen entsprechend, abzüglich gemeinsam genutzter Result-Hilfe. `ImageFileFormat` bleibt erforderlich für Seed-Bilder; `CameraImageFile` bleibt erforderlich für `TakePicture`.

## Testanalyse

**T1** Vertrag, **T2** realistisches Risiko, **T3** Redundanz, **T4** obsolete Infrastruktur, **T5** seltener Grenzfall mit harmloser Folge, **T6** fehlender notwendiger Schutz. Mehrere Kategorien pro Suite sind beabsichtigt.

### Unit-Tests

| Datei(en) | Prüfziel und Klassifikation |
| --- | --- |
| `CheckDataRowsTest`, `InstantConvertersTest`, `PersonDtoTest` | **T1** Insert/Update/Delete-Zeilenvertrag; nullable/UTC Roundtrip; DTO-Defaults und IDs. Parameter-Durchreichung im DTO hat geringere Priorität als Room-Roundtrip. |
| `ImageFileStorageTest`, `ImageIoTypesTest` | **T1/T2** Private Datei, Fehler am Zielverzeichnis, kanonischer Pfad, leeres/externes Ziel, Löschen, Bildformat und URI. **T3** Doppelte Fehler-/Idempotenzfälle mit Instrumentation prüfen. Verschiedene Android- und JVM-Grenzen separat erhalten. |
| `ImageMediaStoreTest` | **T1/T2** Quellfehler, Gruppe und Erweiterung; bei D1 mit der Implementierung umziehen. Doppelte Eingabeprüfungen in Instrumentation sind **T3**, wenn derselbe Pfad im JVM-Test abgedeckt ist. |
| `StorageResultTest`, `ResultOfTest` | **T1** Erfolg, Fehler, Weiterwurf von Cancellation, Exception-Mapping. Bei B1 redundanter Wrapper-Test **T3**; Verhalten am zentralen Erzeuger erhalten. |
| `NetworkExceptionMapperTest`, `NetworkModuleTest` | **T1/T2** technische Ursachen, HTTP, unveränderte bekannte Fehler, Cancellation, exakte und reale Call-Timeout-Erkennung, Koin teilt Client/Json, JSON-Optionen, Header unverändert auf dem Wire und maskiert im Log, API-Key gesetzt/leer. Die künstliche Timeout-Exception und der reale Request decken Klassifikation und tatsächliche Signatur getrennt ab. |
| `SharedModulesTest` | **T1** Koin-Singleton für StringProvider und Speicher, bei D1 Tests an beide Orte aufteilen. **T4** Session-Factory-Test. |
| `AlogTest`, `StringProviderTest`, `BaseActivityTest` | **T1** Logging-Level/JVM, Android-String inkl. Formatargumente und Basis-Lifecycle. Untergrenze der Log-Zeilen ist Implementierungsbezug. Bei B5 Cause und Logging-Level weiter belegen. |
| `SanitizeEmailInputTest`, `SanitizePhoneInputTest` | **T1** Zeichen-, Umlaut- und Rohtextverträge. Diakritika und Plus-Position sind unterschiedliche Eingaben. **T5** Leere Eingabe ist ein einfacher Grenzfall, der bei einer Umstrukturierung mit einer Gruppe vorhandener Fälle zusammengefasst werden kann. |
| `ToImageModelTest`, `UuidUtilitiesTest` | **T1** UI-Pfad/URI und echte UUID, **T4** Domain-Kopie und drei obsolete UUID-Helfer. **T6** HTTP(S) als String-Modell absichern, weil Onlinebilder real verwendet werden. |
| `EffectDelegateTest`, `EffectDispatcherTest` | **T1/T2** Delegate/Interface-Kopplung, gepufferter Versand, Reihenfolge, voller Kanal, Preservation des Caller Context, gestartete Jobs, Cancellation vor Seiteneffekten, Fehler vor Log/Factory. **T3** Reine Puffer-Erstlieferung kann bei konsolidierter Prüfung mit derselben beobachtbaren Garantie zusammengelegt werden. |
| `SnackbarControllerTest` | **T1** Nachricht, Serialisierung über HostState, Fehler-Dismiss-Button, genau je ein Action-/Dismiss-Callback. **T6** Abbruch eines hängenden Action-Jobs beim Dispose darf weder Bestätigung noch Commit als Dismiss auslösen. Der echte Wiederanlauf in A3_05 ist ein separater App-Test. |
| `ImageEditDelegateTest`, `ImageEditProcessingTest` | **T4** 29 Session-Tests zu Auswahl, Alter/Original, Dateibesitz, Kamera-Deduplizierung, Limit, Commit/Discard und Cleanup. Die produktiven Picker- und Persistenzpfade besitzen eigene weiter gültige Abnahmen. |
| `PickerActionsTest` | **T1/T3** Callback- und Busy-Datenvertrag. Der bloße Callback-Durchreichungstest überschneidet sich mit den Picker-Handler-Tests. Einen Test mit tatsächlichem Launcher-/Ergebnisweg bevorzugen, falls das Prüfziel dort vollständig erhalten ist. |
| `BackStackOperationsTest`, `SingleNavigationStateTest`, `SingleNavigatorTest` | **T1/T2** unveränderliche Live-Ansicht und Snapshots, Root-Schutz, geordnete Visits, Wertgleichheit nach Restoration, alte/überdeckte Visits, Gründe und System Back. **T3** wiederholte Log-Assertions und bloße Push/Pop-Wiederholung je Fixture, wenn zentraler Vertrag bestehen bleibt. |
| `MultiNavigationStateTest`, `MultiNavigatorTest`, `TopLevelKeyTest`, `RememberNavKeyTest` | **T1/T2** Owner-Isolation, immutable Konfiguration, gespeicherte Auswahl, alte und gleichwertige Visits, PopReason, Tab-/Start-Policy und Serializer. **T5** exotische Fehlkonfigurationen von statischen Keys und nicht lesbares Saved State können als kompakte Tests bleiben. **T6** B3 deckt den Root-Fall nach zuvor akzeptiertem SAVE ab. |
| `UserMessageOrTest`, `UserMessageLocalizationTest`, `UserMessageOrLocalizationTest` | **T1** klassifizierte Fehler, HTTP-Status und Formatargument, Cause bleibt am Fehler, Locale-Fallback, unbekannte Fehler und Cancellation. **T3** Cancellation/Fallback wird teils auf derselben UI-Ebene mit realem und simuliertem Provider wiederholt. Ein repräsentativer Test für jeden eigenständigen Vertrag genügt. |
| `VisualRemovalDelegateTest` | **T1/T2** Pending/Undo, wiederholte Aufnahme, Flow vor/nach Commit, Restore nach Fehler. Keine Rückschlüsse auf einen Write ohne zusätzlichen App-Test. |

`MultiTestKeys.kt` und `SingleTestKeys.kt` sind im jeweiligen Source Set technische Fixtures. Die App-Restoration-Tests verwenden echte App-Keys. Deren Aussagen bleiben unabhängig von der Shared-Fixture gültig.

### Android-Tests

| Datei(en) | Prüfziel und Klassifikation |
| --- | --- |
| `PersonDaoInstrumentedTest`, `DatabaseModuleInstrumentedTest` | **T1/T2** CRUD, Reihenfolge/reaktiver Read, fehlende ID, doppelter Primärschlüssel, Room-Treiber und Koin-Singletons. |
| `ImageFileStorageInstrumentedTest` | **T1/T2** echtes FileProvider-Grant-Modell, neue JPEGs, bestätigter Pfad, Resolver-Kopie, Drawable, Eingabefehler, idempotentes Löschen. **T6** vorhandene Seed-Datei und ihre Bytes dürfen nach Namenskollision und späterem Fehler erhalten bleiben. |
| `ImageMediaStoreInstrumentedTest` | **T1/T2** Scoped Publish/Delete und Fehlerpfade. Roundtrip zieht mit D1 um. **T3** redundante fehlerhafte Quell-/Gruppenfälle nach Erhalt äquivalenter Tests beurteilen. |
| `SharedComposeComponentsInstrumentedTest` | **T1/T2** Bildaktionen/Enabled/Accessibility, Renderer und Placeholder, Text-Hoisting/Validierungsfeedback, Effect-Reihenfolge. Zwei Enabled-Varianten und das Wrapping von Bildaktionen auf **T3** prüfen, Effects für reale Collection behalten. |
| `SwipeCardTest` | **T1/T2** beide Gesten und kein zweites Delete bei restauriertem animiertem Eintrag. Der dritte Test schützt reale Datenänderung durch einen UI-Rückruf. |
| `PickerHandlersInstrumentedTest`, `PickerResultsInstrumentedTest` | **T1/T2** Single/Multiple APIs, Activity-Result: URI, Abbruch, bestätigtes Bild, Teildatei und vorbereiteter Pfad. **T6** Pending-Dateipfad und einmalige Weitergabe über echte Recreation absichern, falls die späteren Änderungen den Besitzpfad berühren. |
| `AppBottomNavigationTest`, `MultiNavDisplayTest`, `NavigationEntriesTest`, `MultiNavigationRestorationTest` | **T1/T2** Tabs, Aktivität der App, System-Back-Reihenfolge, Owner und sichtbare Komposition, retained ViewModel/Scroll, Dispose und Restore aller Stacks. **T6** Gestenabbruch und Commit beim Predictive Back auf unterstütztem API-Level bei Abnahme prüfen. |
| `SingleNavDisplayTest`, `SingleNavigationRestorationTest` | **T1/T2** Activity-Finish am Root, stateful Liste und frühere Visits, Dispose nur beim Pop, tatsächliche Wiederherstellung und Stale Callback. Ein simpler Root-Restore kann mit einem weiter vollständigen Restore-Test zusammengefasst werden. |

### Compiler-Warnungen und Synchronisation

- **`ImageEditProcessingTest`** enthält mehrere allein stehende `getOrThrow()` für `ImageChange`. Solche Aufrufe prüfen implizit Erfolg, verwerten den Wert aber nicht. Sie verschwinden mit C1. Bei einer Zwischenfassung bleiben Erfolg und gewollte Nebenwirkung durch explizite Assertions abgesichert. Aufrufe für `Result<Unit>` getrennt betrachten.
- **Altes `createComposeRule`** ist noch in `RememberNavKeyTest` (Robolectric), `SingleNavigationRestorationTest` und `MultiNavigationRestorationTest` (Gerät) importiert. Die übrigen acht Compose-Testdateien in `androidTest` verwenden laut ihren Imports v2 bereits. Dazu gehören `SwipeCardTest`, die Picker- und Display-Tests, BottomNavigation, NavigationEntries und SharedComposeComponents. Die geplante v2-Umstellung prüft Restore-Assertions erst nach `runOnIdle` bzw. `waitForIdle`. Nach `emulateSavedInstanceStateRestore()` muss zuerst die erneute Composition stabil sein. Bei `emptyConfigurationIsRejected` und `duplicateConfigurationIsRejected` ist der Synchronisationspunkt mit `assertThrows` zu verbinden, falls v2 die erste Komposition erst beim Idle ausführt. Bei `changedStaticConfigurationIsRejected` liegt die Zustandsänderung bereits in `runOnIdle`; die Ausnahme wird heute an `waitForIdle` geprüft. Serialisierungsfälle ohne UI benötigen keine Compose-Clock. Bei Swipe, Activity-Result und Channel-Collection bleiben echte Zustandsbedingungen oder kontrollierte Registries maßgeblich. Eine pauschale Timeout-Erhöhung ist kein Teil der Umstellung.
- **`decodeFromString`** in `RememberNavKeyTest.malformedSavedSelectionIsNotSilentlyReplaced` liegt in `assertThrows`; der Erfolgspfad darf dort keinen Wert liefern. Andere Dekodierungen werden tatsächlich ausgewertet. Für die spätere Warnungsbereinigung die Methode einen unerwartet erfolgreich dekodierten Wert explizit als Testfehler melden und dabei den Wert verwenden. Der Test muss bei erfolgreicher Deserialisierung fehlschlagen.

### Vorhandene Laufbelege

Die Unit-XMLs unter `Shared/build/test-results/testDebugUnitTest` enthalten 35 Suites mit **215 Tests, 0 Fehlern und 0 übersprungenen Tests**. Die Dateizeit liegt am 17.12.2026 um 17:21 Uhr MEZ. Das Android-XML `TEST-Pixel_10(AVD) - 17.xml` unter `Shared/build/outputs/androidTest-results/connected/debug` meldet **59 Tests, 0 Fehler und 0 übersprungene Tests**, am 17.12.2026 um 17:22 Uhr MEZ. Das sind vorhandene Ergebnisartefakte. Die Quellzählung stimmt mit beiden Summen überein. Im Verzeichnis `logs/debug-checks-20261217-172006-scJaCY` zeigen `unit-Shared.log` und `android-Shared.log` die Testtasks ohne UP-TO-DATE-/FROM-CACHE-Markierung. Die Android-Testkompilierung war UP-TO-DATE. Das Unit-Log nennt fünf `getOrThrow()`-Warnungen in `ImageEditProcessingTest` (Z. 141, 248, 268, 281, 316) sowie die v2- und JSON-Warnungen in `RememberNavKeyTest`. Laut Compilerwechsel betrifft v2 die initiale Einplanung auf dem StandardTestDispatcher; die Tests sollen ihre beobachtbare Zustandsgrenze synchronisieren. Eine spätere Build-Zeile mit UP-TO-DATE oder FROM-CACHE weist keinen neuen Lauf nach. Für AP 12.1 wurde kein neuer Build und kein Test gestartet.

## Gradle, Ressourcen und Manifest

| Befund | Bewertung |
| --- | --- |
| `mobile.android.library` und Build-Konventionen | Erforderlich für Android-Library, Compose, Serialisierung, KSP/Room und die Testartifacts. Keine allgemeine Toolchain-Migration. Shared wird über einen bestehenden App-Build ausgeführt. |
| Navigation- und Compose-Abhängigkeiten | Die expliziten `api`-Einträge für BOM, UI, Animation und Navigation3-Runtime stützen veröffentlichte Signaturen und App-Integration. Navigation3-UI und ViewModel-Decorator sind tatsächlich verwendet. Sichtbarkeit nur mit Abgleich der App-Classpaths ändern. |
| Room/SQLite, Coil und Activity | Room 3 mit KSP und Bundled SQLite erzeugt DB-/DAO-Code. Coil Compose plus OkHttp lädt lokale und Remote-Bilder. `activity-compose` stellt Launcher und Activity-Integration bereit. |
| Retrofit, Gson und Datum | Retrofit Core, Kotlinx-Converter, Json und HTTP-Logging sind aktiv. `retrofit2.gson` und `gson.json` haben keinen Aufruf oder Converter in Shared. `kotlinx.datetime` ist ebenfalls ein Kandidat; die Konverter importieren `kotlin.time.Instant`. Vor dem Entfernen prüfen, welche Apps mit ihren eigenen Deklarationen oder über Transitivität kompilieren. |
| Media3 | `exoplayer` ist doppelt deklariert. `exoplayer`, `ui.compose` und ggf. `common.ktx` folgen der Verlagerung. `common.ktx` hat keinen erkennbaren KTX-Aufruf im VideoPlayer. CameraX-App-Compile- und Runtime-Classpath vor Freigabe prüfen. |
| Koin und Testabhängigkeiten | Core/Android sind produktiv verwendet. In Shared-Quellen gibt es keine direkte Compose-Koin-Auflösung. `koin.androidx.compose` in main und androidTest sowie Mockito Core/Android/Kotlin sind statische Entfernungskandidaten. Koin-Test/JUnit und MockWebServer sind getrennt zu prüfen. Compose-Test-JUnit4 wird für Robolectric und Gerät gebraucht. Die App-/Library-Konvention liefert Lifecycle-, Compose- und Coroutines-Test-Basis. |
| Keep-Regeln | `consumer-rules.keep` und `src/main/keepRules/rules.keep` enthalten Kommentare ohne aktive Regel. Der Convention-Plugin referenziert die Consumer-Datei. Sie bewirken keinen Keep-Eingriff. Dateigerüst beibehalten, solange die Konvention darauf verweist. |
| Produktionsmanifest und Provider | `INTERNET` dient Retrofit und Remote-Coil. `ACCESS_NETWORK_STATE` dient ConnectionChecker. Der FileProvider mit `${applicationId}.fileprovider` wird für externe Kamera und Test-URIs gebraucht. Er ist nicht exportiert und erlaubt URI-Grants. `image_file_paths.xml` nutzt `filesDir` als Wurzel, weil das Bildverzeichnis pro App konfigurierbar ist. Keine Manifest-Bereinigung aus der Session-Entfernung ableiten. Kein Shared-CAMERA-Eintrag vorhanden. |
| Testmanifest | Die Activity ist der deklarierte Bibliotheks-Testhost. Native Activity-Result-, Restore- und Navigationstests hängen an der Hostkonfiguration. Umstieg auf Compose-Test-v2 allein belegt keinen Wegfall. |
| Texte | Ressourcen liegen in `values` und `values-de`. 14 Netzwerk-String-IDs, `error_image_save` sowie drei Bildauswahltexte bleiben gebraucht. Vier Player-Texte folgen D1. Sieben IDs sind direkte oder nach C4 unbenutzte Löschkandidaten (C4/C8). Die namensgleichen App-Ressourcen haben eigene Verbraucher. |

Die statische Prüfung belegt fehlende Aufrufe, aber keine erfolgreiche Classpath-Reduktion. Neue Gradle-Läufe liegen außerhalb AP 12.1. Die Compose-Deprecation ist Testwartung. Sie begründet keine Aktualisierung von Gradle, AGP, Kotlin oder Android.

## Quantitativer Vergleich

| Messgröße | Referenz V1 | Aktuell | Zielschätzung mit D1 |
| --- | ---: | ---: | ---: |
| Kotlin-Dateien im Produktivcode | 81 | 81 | 60 |
| Kotlin-Codezeilen im Produktivcode | 3.450 | 3.450 | 2.311–2.316 |
| Klassen | 44 | 44 | 33 |
| Interfaces | 10 | 10 | 6 |
| Benannte Objects | 3 | 3 | 3 |
| Unit-Tests | 203 | 215 | ca. 170–175 |
| Android-Tests | 55 | 59 | ca. 56–60 |
| Kotlin-Dateien in `src/test` / `src/androidTest` | 34 / 15 | 37 / 16 | ca. 33 / 15 |

Der produktive Kotlin-Unterschied zu V1 liegt im Netzmodul. Das gleichzeitige Entfernen und Ergänzen von Technik, unter anderem für konfigurierbare Interceptors, ergibt netto denselben Umfang. Testzuwachs kommt unter anderem von Zeilenprüfungen, Result, Netzmodul und Swipe/Back. Die Zielschätzung enthält C1–C8, D1 und B1–B3. Ohne D1 verbleiben rund 3.010 Shared-Zeilen und 67 produktive Kotlin-Dateien nach den vorgesehenen internen Vereinfachungen. Für Tests ergibt eine einfache Rechnung 215 − 30 Session − 4 UUID − 3 Domain-Mapping − 4 verlagerte MediaStore-Unit − 3 Wrapper = 171 Unit-Tests vor Ergänzungen und weiteren Zusammenlegungen. Von 59 Android-Tests ziehen drei mit dem MediaStore nach A4_02. Tests am neuen Standort bleiben Teil der Kurslösung.

Die Bereiche verwenden disjunkte Dateigruppen. Die zwei Teilbereiche von `imageStorageModule.kt` sind geschätzt aufgeteilt. Die Zielwerte sind Planungsschätzungen in Kotlin-Codezeilen.

| Bereich | Aktuell | Geschätzt entfallend aus Shared | Erwarteter Zielumfang |
| --- | ---: | ---: | ---: |
| Bildsession inkl. DI | 193 | 193 | 0 |
| Bilddateiverwaltung und Picker inkl. MediaStore und Video-Picker | 1.092 | 599 | 493 |
| Effects inkl. Source | 107 | 0–4 | 103–107 |
| Snackbar | 61 | 0 | 61 |
| Single Navigation | 118 | 0 | 118 |
| Multiple Navigation | 263 | −1 bis 0 | 263–264 |
| Gemeinsame technische Navigationshelfer | 118 | 0 | 118 |
| Netzwerk inkl. DI und UI-Fehlerauflösung | 318 | 22 | 296 |
| Room inkl. DI und Zeilenprüfungen | 139 | 23 | 116 |
| Compose inkl. Bildauswahl, Rendering, Listen und Player | 511 | 106 | 405 |
| Utilities inkl. Logging, Permissions, BaseActivity, StringProvider und Sichtbarkeit | 530 | 192 | 338 |
| **Shared gesamt** | **3.450** | **1.134–1.139** | **2.311–2.316** |

Die Dateiverlagerung senkt den Shared-Umfang, während Kurscode in A4_02 erhalten bleibt. Die Messung belohnt keine Verdichtung. Optionale D2–D4 und weitere Dependency-Kandidaten gehören nicht in die Zielzahlen.

## Risiken und Abhängigkeiten

### A4_02b vor der Medienverlagerung abschließen

Der Datei-Auftrag [Auftrag_A4_02b_CameraXPermissions.md](<../../../PPT_Folien/Claude outputs/Auftrag_A4_02b_CameraXPermissions.md>) liegt im benachbarten Lehrmaterialbaum. Er gibt ausschließlich Änderungen in A4_02 frei. Im ausgewerteten Arbeitsbaum ist A4_02 sauber. Die folgenden Punkte sind im Ist-Code offen. Der Auftrag belegt den Befund auf dem Pixel 6 für den Aufnahmeabbruch. AP 12.1 hat ihn statisch abgeglichen. Der A4_02-Quellstand enthält 12 deklarierte Unit- und 8 Android-Tests, wie im Auftrag beschrieben. Für den ausstehenden Umbau liegt noch keine Abnahme vor.

| Auftrag | Ist-Befund bei HEAD `4d688fd0` | Abhängigkeit |
| --- | --- | --- |
| Video bei Drehung und Home sichern | `finishVideo` übergibt `recordedSuccessfully = !event.hasError()`. Für `ERROR_SOURCE_INACTIVE` gibt es keine Ausnahme. Das kann brauchbare Aufnahmen verwerfen. [CameraViewModel](../../A4_02_CameraXPermissions/src/main/java/de/rogallab/mobile/ui/camerax/CameraViewModel.kt#L293) | Zuerst A4_02b-Grenze festigen. Danach erfolgreichen Export und abspielbares Video nach Drehung/Home prüfen. `finishScope` und Fälle mit ungültiger Aufnahme bleiben eigene Abnahme. |
| Doppelte Rücknavigation aus Viewer | Die App entfernt Entries direkt mit `removeLastOrNull()`. `VideoViewerKey` enthält nur die URI. `AppNavigation` (alter Stand) | A4_02b stellt die App auf die bereits etablierte Single Navigation um. Shared-Änderungen für diese App-Navigation sind kein Bestandteil der Verlagerung. |
| Kamera nicht verfügbar | Die Aufrufe von `awaitInstance` und `bindToLifecycle` liegen ohne den im Auftrag vorgesehenen Fehlerpfad vor. [CameraViewModel](../../A4_02_CameraXPermissions/src/main/java/de/rogallab/mobile/ui/camerax/CameraViewModel.kt#L125) | Die App übernimmt CameraX-Fehler, Meldungen und Cancellation. Den Fehlerpfad durch A4_02b vor der Verlagerung absichern. |
| Berechtigungen bei Recreation | `canAskAgain` ist saveable, der einmalige Aufruf läuft in `LaunchedEffect(Unit)`. Die geforderte gespeicherte Markierung einer bereits ausgelösten Anfrage ist noch nicht vorhanden. [CameraAndAudioPermissionsHandler](../../A4_02_CameraXPermissions/src/main/java/de/rogallab/mobile/ui/camerax/CameraAndAudioPermissionsHandler.kt#L43) | Die App besitzt Permission-UI und ihre Tests. Shared-Permissions-Entfernung betrifft diesen Handler nicht. |

Der kommentierte ältere CameraX-Code und `effectModule()` sind ebenfalls noch vorhanden. Der Wechsel zu `EffectDispatcher` ist Auftragsteil. Ein nur an `viewModelScope` gebundener Launch kann die aus `finishScope` ausgelöste Abschlussmeldung verlieren. A4_02b verlangt am selben Punkt die bisherige Lebensdauer. Die D1-Verlagerung deshalb an einen technisch abgenommenen A4_02b-Stand koppeln. Die beiden Pakete sollten die MediaStore-Verträge und CameraX-Lifecycle-Änderungen getrennt prüfbar halten.

- **Arbeitsbaum anderer Arbeit.** Die vorhandenen Änderungen stammen laut Bernd aus einem parallelen Arbeitspaket für Telefonnummern und A5_13. Shared war sauber. Vor AP 12.2 die betroffenen A5_13-Fixtures mit dem dann aktuellen Arbeitsbaum abgleichen. A4_02s Restimport und A5_13s testbezogene Referenzen müssen im selben umsetzbaren Stand verschwinden, bevor die Session-Typen entfernt werden.
- **Speicher und alte Daten.** Feste Seed-Dateinamen und schon gespeicherte absolute Pfade machen eine Namensänderung sichtbar. Tests sollen vorhandene Bytes und Pfade prüfen. Gerätetests für echten FileProvider, MediaStore und Activity-Result sind nach Verlagerung relevanter als eine pauschale Löschregel.
- **Navigation und Snackbar.** Die Eigentümer für NavKey, Entry-ViewModel und Host-State schützen unterschiedliche Lebensdauern. Eine Verlagerung in einzelne Screens könnte Erfolgsmeldungen oder ausstehende Aktionen abbrechen. A3_05 mit bewusst ausgelöstem Lifecycle-Wechsel prüfen, falls eine Korrektur freigegeben wird.
- **REST und transitive Bibliotheken.** Kein Entfernen einer Dependency allein aufgrund fehlender Imports. Info aus Convention-Plugin, App-Classpaths und Gerätetests abgleichen. Timeout und HTTP-Fehler behalten ihre Bedeutung.
- **Auslieferung und Dokumentation.** Die beiden Shared-READMEs dokumentieren aktuell Session, generische Room-Fabrik, Medien und alte Permissions. Bild-/CameraX-Lehrmaterialien, AP-11-Referenzen, Netzwerk-, Navigation- und Testmaterialien auf Links und aktuelle Codebeispiele prüfen. Historische Berichte eindeutig historisch lassen. `Shared.zip` ist ein getrenntes Auslieferungsartefakt. Auswirkung beim nächsten freigegebenen Export prüfen.

## Folgende Arbeitspakete

| Arbeitspaket | Zuständig | Umfang und eigenständige Abnahme |
| --- | --- | --- |
| AP 12.1 – Bestandsanalyse | Codex | Dieser Bericht, Messung und Belege. |
| AP 12.2 – Obsolete Infrastruktur | Codex | Zuerst A4_02-/A5_13-Restverweise und die tote Fake-Nutzung behandeln. Dann C1 mit Session-Tests und Factory sowie C2–C8 in prüfbaren Sätzen umsetzen. Abnahme durch Kandidatensuche, App-Kompilierung, Koin-Test und weiter gültige Picker-/Formtests. |
| AP 12.3a – Mediengrenze A4_02 | Codex | Nach D1- und A4_02b-Abstimmung. Fotoexport, Video-MediaStore, Picker, Player, Ressourcen, Tests und DI in A4_02 verlagern. Abnahme mit Fotoaufnahme/Export, Video-Finalize/Abort, Video-Auswahl und Abspielen sowie Shared-Bildabläufen. |
| AP 12.3b – Privater Bildspeicher | Codex | B1 und nach Freigabe ggf. D2. Eindeutige Namensvergabe, Seed-Wiederholung, fehlerfreie Release-/Cleanup-Pfade, kein Write auf vorhandene Bilder und echte Kamera-/Galeriepfade prüfen. |
| AP 12.3c – Effects und Snackbar | Codex | B2 und der bestehende UI-Host. Abnahme mit Channel-Reihenfolge, Cancellation, Root-Pop-Erfolgsmeldung, Bestätigung und A3_05-Undo einschließlich Fehler-Recovery. Lifecycle-Verhalten zuerst mit kontrolliertem Test belegen. |
| AP 12.3d – Navigation | Codex | B3 gezielt an Multi, beide Nav3-Varianten beibehalten. Abnahme mit alten Visits, System/Predictive Back, Speichern-Sperre, Tab-/Form-Retention und Restoration in Shared und repräsentativen Apps. |
| AP 12.3e – Netzwerk, Utilities und Gradle | Codex | B4–B6 soweit belegt und freigegeben. Abnahme mit Emulator/LAN/Internet, Mapping, MockWebServer, JSON/HTTP- und Paging-Verträgen; nur belegbar überflüssige Dependencies entfernen. |
| AP 12.4 – Shared-Testkonsolidierung | Codex | T3 zusammenlegen, T4 mit ihrem Produktivpfad behandeln, T6 nach Risiko ergänzen, drei Shared-Regeln auf v2 umstellen. Assertionen und Laufzeitverhalten behalten. |
| AP 12.5 – Sprache | Claude | Erst stabilen technischen Stand bearbeiten. Produktionskommentare und KDocs in Deutsch, Tests in Englisch, saubere Zeilenlängen, keine Tokenänderungen in einem rein sprachlichen Schritt. Technische Abweichungen wie `cCount` separat entscheiden. |
| AP 12.6 – Projektübergreifende Regression und Abnahme | Codex / Bernd | Alle 17 App-Builds; Shared-Unit/Android über einen Anwendungs-Build, z. B. A5_01. App-Tests für echte Navigation, Saving, Undo, Bildpersistenz, CameraX, REST und Paging. Tatsächliche Testausführung von Cache und UP-TO-DATE trennen. Technische Vorabnahme der einzelnen Pakete liegt vor AP 12.5. |
| AP 12.7 – Lehrmaterialien | Claude | Nach technischer Abnahme. Betroffene Beispiele, Diagramme, Referenzen, Prüfsummen, Exporte und Bearbeitungsstände abgleichen. |
| Separates späteres Arbeitspaket – Compose-Testregeln der Lehrprojekte | Gesondert festzulegen | v2-Umstellung in den App-Testhosts eigenständig planen und verifizieren. AP 12.4 bleibt auf Shared beschränkt. |

Die Session hat Priorität. Eine A4_02-Verlagerung kann danach erfolgen und verengt den Speicherbereich. So hängt die Speichervereinfachung nicht von noch unbeschlossenen MediaStore-Aufgaben ab. Wenn D1 zunächst zurückgestellt wird, kann B1 mit unverändertem Standort der drei Speicherklassen umgesetzt werden. Verknüpfte Tests gehen mit obsoleten Typen oder verlagertem Code in dem Paket mit, das ihre Kompilierung ändert. AP 12.4 bewertet die verbleibenden Tests.

## Sprachliche Konsolidierung und offene Entscheidungen

Der Lexer erfasst im Ist-Stand **2.229 Kommentarzeilen im Produktivcode**, darunter **3 Zeilen über 80 Zeichen**, sowie **177 Unit- und 91 Android-Testkommentarzeilen**. Gemessen wurde die gesamte physische Zeile einschließlich Einrückung. Für die spätere Sprachprüfung sind alle verbleibenden Kommentare nach den technischen Paketen maßgeblich. Technische Links können begründete Ausnahmen sein. `ConnectionChecker`, `NetworkExceptionMapper` und `InputValueString` enthalten die drei langen Zeilen. In `AppBottomNavigationTest` sind deutsche Kommentare zum Idle-Zeitpunkt belegt. Given/When/Then und technische Direktiven bleiben erhalten.

- KDocs an `IImageFileStorage`, `resultOf`, Netzwerk-Mapper, EffectSource/Dispatcher, SnackbarController, Navigationsfabriken und den weiter bereitgestellten MediaStore-Interfaces präzisieren. Beschreiben, wem URI, Datei, Descriptor, Scope, Backstack und Job gehören. Cancellation, Aufrufreihenfolge und Restore sind dafür konkrete Verträge.
- `ImageSelectionButtons.kt` verwendet den Recomposition-Zähler **`cCount` statt `nComp`**. AP 12.5 erfasst die Abweichung. Eine Umbenennung ändert Kotlin-Tokens und braucht eine technische Freigabe außerhalb des rein sprachlichen Schritts. Der zugehörige `SideEffect`-Kommentar folgt dem vereinbarten einheitlichen Hinweis.
- Produktive Kommentare in einfachem Deutsch und Testkommentare in Englisch überprüfen. Lange Didaktik-Blöcke auf aktuelle Funktion, kurze Sätze, Zweck und Dopplungen sichten. Die vollständige Folge der Kotlin-Tokens außerhalb von Kommentaren durch einen Lexer-Vergleich sichern.

| Entscheidung | Empfehlung und Zuständigkeit |
| --- | --- |
| A4_02-Grenze und Reihenfolge | D1 als eigenes Paket freigeben. Bernd und ChatGPT stimmen den Übergabepunkt mit dem A4_02b-Arbeitsstand und Claude ab. |
| Seed-Kollision und Löschgrenze | Namensstrategie, bestehende Pfade und Kanonisierung nach D2 entscheiden. Zulässige Dateiquellen vor einem engeren Vertrag bestimmen. |
| Lifecycle einer ausstehenden Undo-Aktion | Beobachteten Fall belegen und fachliches Verhalten in A3_05 entscheiden. Shared-Snackbar-Architektur beibehalten. |
| Öffentliche Komfort-APIs und allgemeine Fähigkeiten | Bisherige Signal- und Navigationseinstiege behalten. D3 und D4 nur bei ausdrücklicher Freigabe. Gleicher Maßstab für eine Änderung der Connection Policy. |
| Toolchain und Testmigration | Compose-v2 gesondert für Shared und später die Apps. Keine gekoppelte Toolchain-Aktualisierung. |

**Abschlussgrenze.** AP 12.1 dokumentiert die Bestandsaufnahme und den Entwurf. Die einzige Änderung dieses Arbeitspakets ist dieses neue Dokument. `AGENTS.md`, Produktivcode, Tests, Lehrprojekte, bestehende Lehrmaterialien und Build-Konfiguration bleiben im freigegebenen Bestand. Die neuen Vorschläge sind noch keine allgemein freigegebenen Regeln.
