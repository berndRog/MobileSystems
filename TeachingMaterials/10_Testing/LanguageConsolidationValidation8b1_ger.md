# AP 8b.1 – Fachsprachliche Konsolidierung in Shared

## Ausgangszustand

Der Arbeitsbranch `develop/teaching` stand auf `31869ef333a6b22034f0344ebfd8ea829f2798d3`. `master` und der annotierte Tag `teaching-baseline-2026-12-13` verwiesen nach Auflösung auf denselben Commit. Der Arbeitsbaum war zu Beginn sauber. Der lokale Branch und `origin/develop/teaching` hatten denselben Stand.

Maßgeblich waren die Architektur- und Arbeitsregeln aus AGENTS.md sowie die technische Abnahme. Der zurückgenommene Stand `85cd089d` diente zur Einordnung der Fehler des ersten Sprachversuchs und zum Vergleich des Lexer-Verfahrens. Die Neufassung entstand aus dem Kontext der aktuellen Shared-Dateien. [AGENTS.md](../../AGENTS.md) · [Shared-Architektur](../03_Navigation3/SharedNavigationDesign.md) · [Technische Gesamtabnahme AP 8a.3](TechnicalAcceptance8a3.md)

## Bearbeitungsumfang

| Shared-Quellbereich | Kotlin-Dateien geprüft | Kotlin-Dateien geändert | Kommentartokens geprüft | KDocs geprüft |
|---|---:|---:|---:|---:|
| `src/main` | 81 | 67 | 509 | 27 |
| `src/test` | 34 | 11 | 35 | 0 |
| `src/androidTest` | 15 | 9 | 22 | 0 |
| **Gesamt** | **130** | **87** | **566** | **27** |

| Kategorie | Kotlin-Kommentartokens | Davon KDoc |
|---|---:|---:|
| Aus dem Englischen übertragen und fachsprachlich neu formuliert | 492 | 26 |
| Vorhandene deutsche Formulierung präzisiert | 41 | 1 |
| Geeignete deutsche Formulierung beibehalten | 23 | 0 |
| Technische Tokens unverändert | 10 | 0 |
| Begründete englische Erklärungssätze | 0 | 0 |

Die KDoc-Zahlen sind in den Kotlin-Zahlen enthalten. Zusammenhängende //-Zeilen zählt der Lexer als einzelne Tokens. Ein KDoc oder Blockkommentar zählt unabhängig von seiner Länge als ein Token. Alle 27 KDocs wurden bearbeitet. `@param` und `@property` sind die vorhandenen Tag-Arten. Ihre Beschreibungen wurden vollständig berücksichtigt. Tags wie `@return`, `@throws` und `@see` kommen im geprüften Bestand nicht vor.

In fünf XML-Dateien lagen drei Kommentare vor. Alle drei wurden übertragen. Die beiden Ressourcen-Dateien für Strings enthalten keine XML-Kommentare. Die Änderungen betreffen den Testhost, den FileProvider und dessen Pfadkonfiguration.

Im ersten Durchgang wurden die Kommentare im Zusammenhang von Schnittstellen, Implementierungen und Tests neu formuliert. Der zweite Durchgang prüfte technische Aussagen, Terminologie und Stil im jeweiligen Zusammenhang erneut. Bei KDoc lag der Schwerpunkt auf Eigentümerschaft von Zustand und Ressourcen, Vorbedingungen, Rückgabewerten, Fehlermeldungen und Grenzen der Bereinigung. Vorhandene Didaktikblöcke behielten ihre Gliederung.

## Sprachliche Entscheidungen

Das [technische Glossar](../00_Architecture/TechnicalGlossary_ger.md) wurde vor der Neufassung angelegt. AGENTS.md schreibt deutsche Kommentare und Lernziele, englische technische Bezeichner und die Verwendung des Glossars vor. Logging-Texte und String-Literale bleiben unverändert.

### Repräsentative Beispiele

#### 1. Dateispeicher

KDoc in [ImageFileStorage.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/io/ImageFileStorage.kt#L23).

Ausgangsfassung

```kotlin
/**
 * Stores images in a configurable subdirectory of the app's private files area.
 *
 * The class encapsulates Android-specific file access and implements the
 * platform-independent IImageFileStorage interface used by higher layers.
 *
 * @param context Android context. The application context is retained internally.
 * @param directoryName Subdirectory below Context.filesDir.
 * @param ioDispatcher Dispatcher used for all file operations.
 * @param fileProviderAuthority Authority declared by the library FileProvider.
 */
```

Neufassung

```kotlin
/**
 * Speichert Bilder in einem konfigurierbaren Unterverzeichnis der privaten App-Dateien.
 *
 * Die Klasse kapselt Androids Dateizugriff. Höhere Schichten verwenden
 * die Schnittstelle IImageFileStorage. Die konkrete Dateiverwaltung bleibt gekapselt.
 *
 * @param context Android-Context. Die Klasse hält nur den Application Context.
 * @param directoryName Unterverzeichnis von Context.filesDir.
 * @param ioDispatcher Dispatcher für alle Dateioperationen.
 * @param fileProviderAuthority Authority des für diese App registrierten FileProviders.
 */
```

Die Schnittstelle kapselt den Dateizugriff. Das KDoc vermeidet die weitergehende Aussage der Plattformunabhängigkeit, da die Schnittstelle Androids Uri verwendet. Die Parameterbeschreibungen unterscheiden Context, Verzeichnis, Dispatcher und Provider-Authority.

#### 2. MediaStore und Ressourcenlebensdauer

KDoc in [IVideoMediaStore.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IVideoMediaStore.kt#L7).

Ausgangsfassung

```kotlin
/**
 * A video entry that already exists in the MediaStore but is not yet visible
 * to other apps.
 *
 * @property uri Content Uri of the hidden MediaStore entry.
 * @property fileDescriptor Writable and seekable descriptor of the entry.
 *
 * The descriptor must be closed when writing has finished. Closing the
 * PendingVideo does exactly that.
 */
```

Neufassung

```kotlin
/**
 * Hält einen MediaStore-Eintrag, in den der Recorder schreiben kann.
 * Bei Scoped Storage bleibt er bis zur Veröffentlichung verborgen.
 *
 * @property uri Content-URI des MediaStore-Eintrags.
 * @property fileDescriptor Schreibbarer Descriptor, dessen Dateiposition sich ändern lässt.
 *
 * Nach der Aufnahme muss der Descriptor geschlossen werden.
 * Dafür kann der Aufrufer PendingVideo schließen.
 */
```

Die Aussage zur Sichtbarkeit gilt für Scoped Storage. Der Descriptor erlaubt das Ändern der Dateiposition. Der Aufrufer kann ihn über PendingVideo schließen.

#### 3. Compose-Formular und UiState

KDoc in [InputValueString.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/components/InputValueString.kt#L29).

Ausgangsfassung

```kotlin
/**
 * Displays a reusable single-line input field with optional validation.
 *
 * The actual input value is owned by the calling composable or its ViewModel.
 * This composable only manages presentation-related validation state.
 *
 * Validation is triggered when:
 * - the input field loses focus,
 * - the user selects the Next IME action,
 * - the user selects the Done IME action.
 *
 * While the user edits the value again, an existing validation message is
 * hidden. The field is validated again when editing is finished.
 *
 * @param value Current text value supplied by the state owner.
 * @param onValueChange Called whenever the input value changes.
 * The callback should usually dispatch an intent to the ViewModel.
 * @param label Label displayed inside the outlined text field.
 * @param leadingIcon Optional icon displayed at the beginning of the field.
 * @param validate Reine Validierungsfunktion. Sie liefert bei gültiger Eingabe
 * null, andernfalls eine Fehlermeldung.
 * @param keyboardType Type of software keyboard requested for this input.
 * @param imeAction Action displayed in the software keyboard, such as Next
 * or Done.
 * @param modifier Modifier applied to the complete text field.
 */
```

Neufassung

```kotlin
/**
 * Zeigt ein einzeiliges Eingabefeld mit optionaler Validierung.
 *
 * Das aufrufende Composable oder ViewModel hält den Eingabewert.
 * Das Feld verwaltet nur die Sichtbarkeit der Validierungsmeldung.
 *
 * Bei aktivierter Validierung erscheint die Meldung in folgenden Situationen:
 * - Das zuvor fokussierte Feld verliert den Fokus.
 * - Die IME-Aktion Next wird ausgeführt.
 * - Die IME-Aktion Done wird ausgeführt.
 *
 * Beim erneuten Tippen blendet das Feld die Meldung aus.
 * Bei den genannten Ereignissen wird die Meldung wieder eingeblendet, wenn der Wert ungültig ist.
 *
 * @param value Aktueller Text aus dem Zustand des Aufrufers.
 * @param onValueChange Callback für tatsächliche Eingabeänderungen.
 * Im MVI-Ablauf sendet er typischerweise einen Intent an das ViewModel.
 * @param label Beschriftung des Eingabefelds.
 * @param leadingIcon Optionales Icon am Anfang des Felds.
 * @param validate Reine Prüffunktion. Bei gültiger Eingabe liefert sie
 * null, sonst eine Fehlermeldung.
 * @param keyboardType Angeforderter Typ der Bildschirmtastatur.
 * @param imeAction Aktion der Bildschirmtastatur, etwa Next
 * oder Done.
 * @param modifier Modifier für das gesamte Eingabefeld.
 */
```

Der Eingabewert bleibt beim Aufrufer. Das Composable steuert die Sichtbarkeit der Meldung. Die Beschreibung unterscheidet Fokusverlust nach tatsächlichem Fokus sowie die IME-Aktionen Next und Done.

#### 4. Effect-Versand und Coroutines

KDoc in [EffectDispatcher.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcher.kt#L13).

Ausgangsfassung

```kotlin
/**
 * Resolves message texts and sends typed effects through the existing delegate.
 * Only launch-prefixed methods start a new coroutine in the supplied scope.
 */
```

Neufassung

```kotlin
/**
 * Löst Meldungstexte auf und sendet typisierte Effects über das vorhandene Delegate.
 * Nur Methoden mit dem Präfix launch starten eine neue Coroutine im übergebenen Scope.
 */
```

Die Unterscheidung zwischen suspendierendem Versand und zusätzlichem Job bleibt Teil des Vertrags. Der Scope wird von außen übergeben.

#### 5. Snackbar und Scope-Lebensdauer

KDoc in [SnackbarController.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/SnackbarController.kt#L63).

Ausgangsfassung

```kotlin
/**
 * Creates a SnackbarController whose CoroutineScope belongs to this composition.
 */
```

Neufassung

```kotlin
/**
 * Erzeugt einen SnackbarController mit einem an diese Composition gebundenen CoroutineScope.
 */
```

Die Bindung an die konkrete Composition beschreibt, warum der Erzeugungsort die Lebensdauer des Controllers bestimmt.

#### 6. Kamera und FileProvider

KDoc in [CameraPickerHandler.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/CameraPickerHandler.kt#L18).

Ausgangsfassung

```kotlin
/**
 * Encapsulates the TakePicture Activity Result contract.
 *
 * A camera application needs a destination Uri before it is started.
 * The handler creates a provisional private file through IImageFileStorage,
 * launches the camera with its FileProvider Uri and confirms the file
 * after a successful capture.
 *
 * Cancelled or failed captures remove the provisional file.
 */
```

Neufassung

```kotlin
/**
 * Kapselt eine Kameraaufnahme mit dem Activity-Result-Vertrag TakePicture.
 *
 * Die Kamera-App benötigt schon beim Start eine Ziel-URI.
 * Der Handler lässt IImageFileStorage eine private Datei vorbereiten,
 * startet die Kamera mit der FileProvider-URI und prüft nach Erfolg die Datei.
 * Erst nach dieser Prüfung gibt er den internen Pfad weiter.
 *
 * Bei Abbruch oder Fehler versucht der Handler, die vorbereitete Datei zu löschen.
 */
```

Ziel-URI, Bestätigung der Datei und der anschließend weitergereichte Pfad sind getrennt. Das Löschen nach Abbruch wird als Bereinigungsversuch beschrieben.

#### 7. Typisierte Navigation-3-Wiederherstellung

Inline-Kommentar in [RememberNavKey.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKey.kt#L48).

Ausgangsfassung

```kotlin
// A readable but unconfigured key is not a valid selected destination.
```

Neufassung

```kotlin
// Ein deserialisierbarer Key ist nur gültig, wenn er als Top-Level-Destination konfiguriert ist.
```

Deserialisierbarkeit und Zugehörigkeit zur statisch konfigurierten Top-Level-Auswahl sind zwei Bedingungen.

#### 8. Single-Backstack-Navigation

Inline-Kommentar in [SingleNavigationState.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationState.kt#L19).

Ausgangsfassung

```kotlin
// Keep Snapshot reads live while preventing mutation through the UI API.
```

Neufassung

```kotlin
// Die Backstack-Ansicht bleibt reaktiv und erlaubt über die öffentliche API keine Änderungen.
```

Die öffentliche Ansicht bleibt reaktiv. Ihre Schreibsperre betrifft die öffentliche API und lässt die modulinterne Backstack-Verwaltung zu.

#### 9. Multiple-Backstack-Navigation

Inline-Kommentar in [MultiNavigator.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigator.kt#L24).

Ausgangsfassung

```kotlin
// Ignore callbacks from covered entries, inactive owners or older visits.
```

Neufassung

```kotlin
// Callbacks verdeckter Entries, inaktiver Owner oder früherer Visits werden abgelehnt.
```

Owner, Entry und Visit benennen die Gründe, weshalb ein verspäteter Callback abgewiesen werden kann.

#### 10. Entry-Decorators

Inline-Kommentar in [NavigationEntries.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntries.kt#L10).

Ausgangsfassung

```kotlin
// Decorate all stacks before selecting the entries to display.
```

Neufassung

```kotlin
// Dekoriert alle Backstacks, bevor die sichtbaren Entries ausgewählt werden.
```

Die Reihenfolge erklärt, weshalb auch inaktive Backstacks ihre Decorators behalten.

#### 11. Netzwerkfehler und lokalisierte Meldungen

KDoc in [userMessageOr.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/network/userMessageOr.kt#L15).

Ausgangsfassung

```kotlin
/**
 * Resolves classified network failures through Shared's localized Android resources.
 * The provider supplies the current language; technical messages and causes stay intact
 * for diagnosis. Unknown failures use the caller's localized feature fallback.
 * Cancellation propagates before any resource lookup or user-visible feedback.
 */
```

Neufassung

```kotlin
/**
 * Ordnet klassifizierten Netzwerkfehlern lokalisierte String-Ressourcen aus Shared zu.
 * Der StringProvider löst den Text in seiner aktuellen Sprache auf. Die Exception bleibt unverändert.
 * Für unbekannte Fehler bleibt die fachliche Ersatzmeldung des Aufrufers erhalten.
 * Eine CancellationException wird vor der Ressourcenauflösung weitergegeben.
 */
```

Der StringProvider verarbeitet den Anzeigetext. Die Exception behält ihre technischen Daten. Cancellation verlässt die Funktion vor dem Ressourcenabruf.

#### 12. Bilddatei und Nebenläufigkeit

Inline-Kommentar in [ImageEditDelegate.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEditDelegate.kt#L79).

Ausgangsfassung

```kotlin
// Claim before suspending: duplicate results must not adopt a file being deleted.
```

Neufassung

```kotlin
// Den Pfad vor dem ersten suspendierenden Aufruf übernehmen, damit kein zweites Ergebnis dieselbe Datei auswählt.
```

Die Übernahme des Pfads vor der ersten Suspension verhindert, dass ein doppelt eintreffendes Ergebnis die bereits zur Löschung bestimmte Datei übernimmt.

#### 13. Undo und Persistenz

KDoc in [VisualRemovalDelegate.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/removal/VisualRemovalDelegate.kt#L5).

Ausgangsfassung

```kotlin
/**
 * Stores the temporary removal state for one list feature.
 *
 * The delegate keeps the current source list, the ids hidden only in the UI
 * and the items that still wait for a final persistence decision. It does not
 * access a repository and does not emit UI effects.
 */
```

Neufassung

```kotlin
/**
 * Verwaltet vorläufige Entfernungen für eine Liste.
 *
 * Der Delegate hält die zuletzt gelieferte Quellliste, die ausgeblendeten IDs
 * und die Einträge, deren endgültige Löschung noch offen ist. Repository-Aufrufe
 * und UI-Effects übernimmt der Aufrufer.
 */
```

Die Beschreibung nennt die lokal gehaltenen Daten und delegiert Repository-Aufrufe und UI-Effects an den Aufrufer.

#### 14. Android-Test und State Restoration

Inline-Kommentar in [SingleNavigationRestorationTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationRestorationTest.kt#L93).

Ausgangsfassung

```kotlin
// PopReason is transient presentation state, not persisted navigation history.
```

Neufassung

```kotlin
// PopReason startet nach der Wiederherstellung mit CANCEL, da er nicht im Backstack gespeichert wird.
```

Der Kommentar macht den erwarteten Anfangswert von PopReason und die Grenze des gespeicherten Zustands explizit.

#### 15. Unit-Test und Job-Reihenfolge

Inline-Kommentar in [EffectDispatcherTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcherTest.kt#L155).

Ausgangsfassung

```kotlin
// Join each send explicitly; independent launch calls need not be ordered.
```

Neufassung

```kotlin
// Der Test wartet nach jedem Versand auf dessen Job, damit die Reihenfolge feststeht.
```

Explizites Warten auf jeden Job sichert die getestete Reihenfolge, die unabhängige launch-Aufrufe allein nicht festlegen.

#### 16. Unit-Test und OkHttp-Timeout

Inline-Kommentar in [NetworkExceptionMapperTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/data/network/NetworkExceptionMapperTest.kt#L125).

Ausgangsfassung

```kotlin
// The call timeout cancels the call and releases the waiting interceptor.
```

Neufassung

```kotlin
// Der Call-Timeout bricht den Aufruf ab. Das Abbruchsignal gibt den wartenden Interceptor frei.
```

Die Freigabe entsteht durch das Abbruchsignal. Dadurch ist nachvollziehbar, warum der Interceptor aus seinem Wartezustand zurückkehrt.

#### 17. Unit-Test und Root Entry

Inline-Kommentar in [MultiNavigatorTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigatorTest.kt#L249).

Ausgangsfassung

```kotlin
// Preserve the previous root-Back behavior: it resets CANCEL before returning false.
```

Neufassung

```kotlin
// System Back setzt auch am Root Entry CANCEL, bevor der Navigator false zurückgibt.
```

Der Kommentar erklärt die Reihenfolge der beiden beobachtbaren Ergebnisse an der Startdestination.

## Nachweis der technischen Identität

Der Kotlin-Lexer stammt aus `kotlin-compiler-embeddable:2.4.21`, wie im ersten Prüfverfahren. `TokenInvariant` las für alle 130 Dateien die jeweilige Git-Fassung vom Referenzcommit und die aktuelle Datei. `KtTokens.COMMENTS` trennte die Kommentartokens von den übrigen Lexer-Tokens. Der Vergleich von Typ, exaktem Text und Reihenfolge der übrigen Tokens ergab **78.088 identische Tokens** einschließlich sämtlicher Whitespace-Tokens. Damit sind auch String-Literale, Logs, Bezeichner, Annotationen und Test-Assertions identisch. `CommentTokens` lieferte zusätzlich die tatsächlichen Start- und Endpositionen und Zeilenumbrüche der Kommentare. Die Bytefolgen zwischen jeweils korrespondierenden Kommentartokens und die Zeilennummern der Kommentare stimmen überein.

Für KDoc wurden die Delimiter, leeren Absatzzeilen, Präfixe, Tags samt technischen Bezeichnern, Links und Inline-Code geprüft. Bei den übrigen Kommentaren blieben technische Direktiven, auskommentierter Code und technische Referenzen erhalten. Die zehn vollständig beibehaltenen technischen oder leeren Tokens verteilen sich auf die auskommentierten Fragmente in `ConnectionChecker.kt`, `networkModule.kt`, `convertUUID.kt` und `resultOf.kt`, den OkHttp-Quelllink in `NetworkExceptionMapper.kt`, zwei leere Trennkommentare in `IImageMediaStore.kt` und `IVideoMediaStore.kt` sowie die literalen Kategoriewerte in `PermissionReport.kt`.

Die XML-Prüfung verwendete Expat mit Comment Handler und Namespace-Auswertung. Sie verglich Start- und Endelemente, Attribute und Textinhalte sowie die exakten Bytefolgen außerhalb der Kommentarspannen. Die drei Kommentarpositionen und ihre Zeilenumbrüche blieben erhalten. Die beiden Ressourcen-XML-Dateien stimmen vollständig überein.

### Quellkopien

31 verlinkte vollständige Shared-Kopien wurden gegen den aktuellen Quelltext und die SHA-256-Angabe geprüft. 28 kommentargeänderte Dateien wurden neu übernommen. Die drei übrigen Kopien stimmen mit ihrem bisherigen SHA-256-Wert überein. Bei Quelldateien ohne abschließenden Zeilenumbruch ist der Zeilenumbruch vor dem schließenden Markdown-Zaun Teil der Darstellung. Historische Prüfberichte und die Quellkopien der Anwendungen blieben erhalten.

| Datei | Neu übernommene Shared-Kopien |
|---|---:|
| [Navigation](../03_Navigation3/SharedNavigationCodeExamples.md) | 25 |
| [Retrofit](../05_Retrofit/CodeExamples.md) | 3 |

Die aktualisierten Quellkopien verweisen bei geänderten Shared-Dateien auf den AP-8b.1-Arbeitsstand auf Basis von `31869ef3`. [Retrofit-Quellenreferenzen](../05_Retrofit/SourceReferences.md)

## Aktuelle Build- und Testergebnisse

Die Prüfungen liefen mit Corretto 21.0.12.1 über A5_01. Für die Android-Tests war der vorhandene AVD Pixel_10 unter `emulator-5554` mit Android 17 (API 37) verbunden. Beide Test-Tasks wurden mit `--rerun` ausgeführt.

```bash
./gradlew -p A5_01_PeopleRoom3 :Shared:assembleDebug --console=plain
./gradlew -p A5_01_PeopleRoom3 :Shared:testDebugUnitTest --rerun --console=plain
./gradlew -p A5_01_PeopleRoom3 :Shared:connectedDebugAndroidTest --rerun --console=plain
```

| Prüfung | Start am 13.12.2026 (MEZ) | Laufzeit | Exit-Code | Status | Bestanden | Fehler | Skips | Aktuelle XML-Dateien |
|---|---|---:|---:|---|---:|---:|---:|---:|
| Debug-Build | 15:43:31 | 4,140 s | 0 | Ausgeführt | – | – | – | 0 |
| Unit-Tests | 15:43:35 | 8,412 s | 0 | Ausgeführt | 203 | 0 | 0 | 32 |
| Android-Tests | 15:43:44 | 55,832 s | 0 | Ausgeführt | 55 | 0 | 0 | 1 |

Die gemessene Prozesslaufzeit betrug insgesamt **68,384 s**. Die drei Zieltasks waren weder UP-TO-DATE noch FROM-CACHE. Die Auswertung zählt Testfälle aus 32 frisch geschriebenen Unit-XML-Dateien und einem frischen Gerätebericht. Konsolenlogs und die XML-Dateien wurden je Task gesichert. Lokaler Nachweisordner für diesen Lauf ist `/tmp/ap8b1-shared-v7v13yg1`.

| Log | SHA-256 |
|---|---|
| `build.log` | `cd417ccdd707550ce231630dc131a35726b7fb31210d0c605cf73d9633c700d8` |
| `unit.log` | `1e7cb42dadfd00b7fc45bb69ac9bea90c8e982471ac8625e6e8718d58f487951` |
| `android.log` | `9439d5ba891e59a9ebaae2c6cdf049213e614a580a7e6521da802dffd36ad44d` |

## Offene Punkte und Abnahme

Alle drei Shared-Prüfungen waren erfolgreich. Der sprachliche Stand kann in AP 8b.2 unabhängig abgenommen werden. In `CameraPickerHandler.kt` verwendet die bestehende didaktische Ablaufskizze `cameraLauncher.launch(contentUri)` als technischen Bezug, während die lokale Variable im Code `launcher` heißt. Dieser Bezug blieb bei der Sprachbearbeitung erhalten. Bei der unabhängigen Prüfung lohnt sich vor allem der Abgleich der noch vorhandenen didaktischen Ablaufskizzen mit dem Code.

Alle 17 Lehrprojekte blieben unverändert. In Shared wurden 87 Kotlin-Dateien und drei XML-Dateien ausschließlich an Kommentarstellen verändert. Der Dateibestand in Shared blieb gleich. AGENTS.md, die betroffenen vollständigen Codekopien und Quellenreferenzen wurden aktualisiert. Neu hinzugekommen sind das Glossar und dieser Bericht. Es gab keine Änderungen an Gradle, Skripten, Ressourcenwerten oder Dateirechten. Branch und HEAD entsprechen weiterhin dem Ausgangszustand.

Die Abschlussprüfung umfasst `git status`, `git diff --stat`, `git diff --check`, `git diff --name-only` und `git log -3 --oneline` sowie die Prüfung der unversionierten Dateien und der Dateimodi. Die weitere fachsprachliche Bearbeitung anderer Lehrprojekte gehört in ihre freigegebenen Arbeitspakete.

## Dateiinventar

Die Angaben zählen Tokens. Die KDoc-Spalte ist eine Teilmenge der Kommentarspalten. Die Kurzpfade führen zu den vollständigen Quelldateien.

<details>
<summary>Alle 130 geprüften Kotlin-Dateien einschließlich Dateien ohne Kommentare</summary>

| Shared-Quellpfad | Übertragen | Deutsch präzisiert | Deutsch beibehalten | Technisch | KDocs |
|---|---:|---:|---:|---:|---:|
| [src/androidTest/PersonDaoInstrumentedTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/data/PersonDaoInstrumentedTest.kt) | 1 | 0 | 0 | 0 | 0 |
| [src/androidTest/ImageFileStorageInstrumentedTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/data/local/io/ImageFileStorageInstrumentedTest.kt) | 3 | 0 | 0 | 0 | 0 |
| [src/androidTest/ImageMediaStoreInstrumentedTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/data/local/io/ImageMediaStoreInstrumentedTest.kt) | 2 | 0 | 0 | 0 | 0 |
| [src/androidTest/DatabaseModuleInstrumentedTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/di/DatabaseModuleInstrumentedTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/androidTest/SharedComposeComponentsInstrumentedTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/SharedComposeComponentsInstrumentedTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/androidTest/PickerHandlersInstrumentedTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/images/PickerHandlersInstrumentedTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/androidTest/PickerResultsInstrumentedTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/images/PickerResultsInstrumentedTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/androidTest/AppBottomNavigationTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigationTest.kt) | 3 | 1 | 0 | 0 | 0 |
| [src/androidTest/MultiNavDisplayTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavDisplayTest.kt) | 0 | 1 | 0 | 0 | 0 |
| [src/androidTest/MultiNavigationRestorationTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationRestorationTest.kt) | 0 | 1 | 0 | 0 | 0 |
| [src/androidTest/MultiTestKeys.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiTestKeys.kt) | 0 | 0 | 1 | 0 | 0 |
| [src/androidTest/NavigationEntriesTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntriesTest.kt) | 3 | 1 | 0 | 0 | 0 |
| [src/androidTest/SingleNavDisplayTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplayTest.kt) | 1 | 1 | 0 | 0 | 0 |
| [src/androidTest/SingleNavigationRestorationTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationRestorationTest.kt) | 1 | 1 | 0 | 0 | 0 |
| [src/androidTest/SingleTestKeys.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleTestKeys.kt) | 0 | 0 | 1 | 0 | 0 |
| [src/main/IPersonDao.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/IPersonDao.kt) | 2 | 0 | 0 | 0 | 0 |
| [src/main/checkDataRows.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/checkDataRows.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/main/AppDatabasePerson.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/database/AppDatabasePerson.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/main/Converters.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/database/Converters.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/main/PersonDto.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/dtos/PersonDto.kt) | 1 | 0 | 0 | 0 | 0 |
| [src/main/ImageFileStorage.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/io/ImageFileStorage.kt) | 52 | 1 | 0 | 0 | 1 |
| [src/main/ImageMediaStore.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/io/ImageMediaStore.kt) | 42 | 1 | 0 | 0 | 1 |
| [src/main/StorageResult.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/io/StorageResult.kt) | 1 | 0 | 0 | 0 | 1 |
| [src/main/VideoMediaStore.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/io/VideoMediaStore.kt) | 40 | 1 | 0 | 0 | 1 |
| [src/main/ApiKeyInterceptor.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/ApiKeyInterceptor.kt) | 2 | 1 | 0 | 0 | 0 |
| [src/main/BearerTokenInterceptor.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/BearerTokenInterceptor.kt) | 7 | 1 | 0 | 0 | 1 |
| [src/main/ConnectionChecker.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/ConnectionChecker.kt) | 9 | 0 | 1 | 2 | 0 |
| [src/main/ConnectionInterceptor.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/ConnectionInterceptor.kt) | 0 | 1 | 0 | 0 | 0 |
| [src/main/ConnectionPolicy.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/ConnectionPolicy.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/main/NetworkExceptionMapper.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/NetworkExceptionMapper.kt) | 4 | 0 | 1 | 1 | 0 |
| [src/main/NetworkExceptions.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/NetworkExceptions.kt) | 11 | 0 | 1 | 0 | 0 |
| [src/main/databaseModule.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/di/databaseModule.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/main/databaseModulePerson.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/di/databaseModulePerson.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/main/imageStorageModule.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/di/imageStorageModule.kt) | 1 | 0 | 0 | 0 | 1 |
| [src/main/networkModule.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/di/networkModule.kt) | 11 | 1 | 0 | 1 | 0 |
| [src/main/utilitiesModule.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/di/utilitiesModule.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/main/IEffectSource.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/IEffectSource.kt) | 2 | 0 | 1 | 0 | 1 |
| [src/main/IStringProvider.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/IStringProvider.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/main/IVisualRemoval.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/IVisualRemoval.kt) | 11 | 0 | 1 | 0 | 1 |
| [src/main/CameraImageFile.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/CameraImageFile.kt) | 1 | 0 | 0 | 0 | 1 |
| [src/main/IImageEdit.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEdit.kt) | 6 | 0 | 0 | 0 | 0 |
| [src/main/IImageEditDelegate.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEditDelegate.kt) | 1 | 0 | 0 | 0 | 0 |
| [src/main/IImageFileStorage.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageFileStorage.kt) | 10 | 0 | 0 | 0 | 1 |
| [src/main/IImageMediaStore.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageMediaStore.kt) | 8 | 0 | 0 | 1 | 1 |
| [src/main/IVideoMediaStore.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IVideoMediaStore.kt) | 11 | 0 | 0 | 1 | 2 |
| [src/main/ImageChange.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/ImageChange.kt) | 1 | 0 | 0 | 0 | 0 |
| [src/main/ImageFileFormat.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/ImageFileFormat.kt) | 1 | 0 | 0 | 0 | 1 |
| [src/main/ImageSelectionMode.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/ImageSelectionMode.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/main/Loggers.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/Loggers.kt) | 8 | 0 | 0 | 0 | 0 |
| [src/main/StringProvider.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/StringProvider.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/main/checkRows.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/checkRows.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/main/convertUUID.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/convertUUID.kt) | 1 | 0 | 0 | 1 | 0 |
| [src/main/resultOf.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/resultOf.kt) | 3 | 0 | 0 | 2 | 0 |
| [src/main/sanitizeEmailInput.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/sanitizeEmailInput.kt) | 5 | 1 | 0 | 0 | 0 |
| [src/main/sanitizePhoneInput.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/sanitizePhoneInput.kt) | 7 | 0 | 1 | 0 | 0 |
| [src/main/toImageModel.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/toImageModel.kt) | 1 | 0 | 0 | 0 | 0 |
| [src/main/BaseActivity.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/BaseActivity.kt) | 8 | 0 | 0 | 0 | 0 |
| [src/main/toImageModel.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/common/toImageModel.kt) | 1 | 0 | 0 | 0 | 0 |
| [src/main/InputValueString.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/components/InputValueString.kt) | 17 | 1 | 0 | 0 | 1 |
| [src/main/SwipeCard.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/components/SwipeCard.kt) | 20 | 1 | 0 | 0 | 0 |
| [src/main/EffectDelegate.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDelegate.kt) | 4 | 0 | 1 | 0 | 1 |
| [src/main/EffectDispatcher.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcher.kt) | 6 | 1 | 0 | 0 | 1 |
| [src/main/EffectHandler.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectHandler.kt) | 1 | 1 | 0 | 0 | 1 |
| [src/main/SnackbarController.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/SnackbarController.kt) | 5 | 1 | 0 | 0 | 2 |
| [src/main/CameraPickerActions.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/CameraPickerActions.kt) | 1 | 0 | 0 | 0 | 0 |
| [src/main/CameraPickerHandler.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/CameraPickerHandler.kt) | 25 | 1 | 0 | 0 | 1 |
| [src/main/GalleryPickerActions.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/GalleryPickerActions.kt) | 1 | 0 | 0 | 0 | 0 |
| [src/main/GalleryPickerHandlerMultiple.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/GalleryPickerHandlerMultiple.kt) | 2 | 2 | 0 | 0 | 1 |
| [src/main/GalleryPickerHandlerSingle.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/GalleryPickerHandlerSingle.kt) | 3 | 1 | 0 | 0 | 0 |
| [src/main/ImageEdit.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEdit.kt) | 13 | 1 | 0 | 0 | 1 |
| [src/main/ImageEditDelegate.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEditDelegate.kt) | 4 | 0 | 0 | 0 | 0 |
| [src/main/ImageRenderer.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageRenderer.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/main/ImageSelection.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageSelection.kt) | 4 | 1 | 0 | 0 | 1 |
| [src/main/ImageSelectionButtons.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageSelectionButtons.kt) | 3 | 0 | 0 | 0 | 0 |
| [src/main/VideoPickerActions.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/VideoPickerActions.kt) | 1 | 0 | 0 | 0 | 0 |
| [src/main/VideoPickerHandlerSingle.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/VideoPickerHandlerSingle.kt) | 3 | 0 | 0 | 0 | 0 |
| [src/main/VideoPlayer.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/VideoPlayer.kt) | 7 | 0 | 0 | 0 | 0 |
| [src/main/ScrollToItemIfNotVisible.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/lists/ScrollToItemIfNotVisible.kt) | 3 | 1 | 0 | 0 | 1 |
| [src/main/BackStackOperations.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperations.kt) | 5 | 0 | 1 | 0 | 0 |
| [src/main/NavigationAnimations.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/NavigationAnimations.kt) | 7 | 0 | 1 | 0 | 0 |
| [src/main/PopReason.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/PopReason.kt) | 1 | 1 | 0 | 0 | 0 |
| [src/main/AppBottomNavigation.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigation.kt) | 1 | 0 | 1 | 0 | 0 |
| [src/main/MultiNavDisplay.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavDisplay.kt) | 1 | 1 | 0 | 0 | 0 |
| [src/main/MultiNavigationState.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationState.kt) | 4 | 1 | 0 | 0 | 0 |
| [src/main/MultiNavigator.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigator.kt) | 9 | 1 | 0 | 0 | 0 |
| [src/main/NavigationEntries.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntries.kt) | 4 | 1 | 0 | 0 | 0 |
| [src/main/RememberNavKey.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKey.kt) | 3 | 0 | 1 | 0 | 0 |
| [src/main/TopLevelKey.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/TopLevelKey.kt) | 3 | 0 | 1 | 0 | 0 |
| [src/main/SingleNavDisplay.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplay.kt) | 1 | 1 | 0 | 0 | 0 |
| [src/main/SingleNavigationState.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationState.kt) | 3 | 1 | 0 | 0 | 0 |
| [src/main/SingleNavigator.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigator.kt) | 5 | 1 | 0 | 0 | 0 |
| [src/main/userMessageOr.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/network/userMessageOr.kt) | 2 | 0 | 1 | 0 | 1 |
| [src/main/ButtonStepPermission.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/permissions/ButtonStepPermission.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/main/CameraPermissionHandler.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/permissions/CameraPermissionHandler.kt) | 2 | 0 | 0 | 0 | 0 |
| [src/main/PermissionReport.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/permissions/PermissionReport.kt) | 0 | 0 | 0 | 1 | 0 |
| [src/main/VisualRemovalDelegate.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/removal/VisualRemovalDelegate.kt) | 14 | 1 | 0 | 0 | 1 |
| [src/test/InstantConvertersTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/data/local/database/InstantConvertersTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/test/PersonDtoTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/data/local/dtos/PersonDtoTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/test/ImageFileStorageTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/data/local/io/ImageFileStorageTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/test/ImageMediaStoreTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/data/local/io/ImageMediaStoreTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/test/StorageResultTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/data/local/io/StorageResultTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/test/NetworkExceptionMapperTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/data/network/NetworkExceptionMapperTest.kt) | 2 | 0 | 1 | 0 | 0 |
| [src/test/SharedModulesTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/di/SharedModulesTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/test/ImageIoTypesTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/domain/images/ImageIoTypesTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/test/AlogTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/domain/utilities/AlogTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/test/SanitizeEmailInputTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/domain/utilities/SanitizeEmailInputTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/test/SanitizePhoneInputTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/domain/utilities/SanitizePhoneInputTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/test/StringProviderTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/domain/utilities/StringProviderTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/test/ToImageModelTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/domain/utilities/ToImageModelTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/test/UuidUtilitiesTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/domain/utilities/UuidUtilitiesTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/test/BaseActivityTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/BaseActivityTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/test/EffectDelegateTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/effects/EffectDelegateTest.kt) | 0 | 1 | 0 | 0 | 0 |
| [src/test/EffectDispatcherTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcherTest.kt) | 2 | 0 | 1 | 0 | 0 |
| [src/test/SnackbarControllerTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/effects/SnackbarControllerTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/test/ImageEditDelegateTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/images/ImageEditDelegateTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/test/ImageEditProcessingTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/images/ImageEditProcessingTest.kt) | 1 | 0 | 0 | 0 | 0 |
| [src/test/PickerActionsTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/images/PickerActionsTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/test/BackStackOperationsTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperationsTest.kt) | 1 | 1 | 0 | 0 | 0 |
| [src/test/MultiNavigationStateTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationStateTest.kt) | 1 | 1 | 0 | 0 | 0 |
| [src/test/MultiNavigatorTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigatorTest.kt) | 10 | 1 | 0 | 0 | 0 |
| [src/test/MultiTestKeys.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiTestKeys.kt) | 0 | 0 | 1 | 0 | 0 |
| [src/test/RememberNavKeyTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKeyTest.kt) | 1 | 1 | 0 | 0 | 0 |
| [src/test/TopLevelKeyTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/TopLevelKeyTest.kt) | 1 | 0 | 1 | 0 | 0 |
| [src/test/SingleNavigationStateTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationStateTest.kt) | 0 | 1 | 0 | 0 | 0 |
| [src/test/SingleNavigatorTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigatorTest.kt) | 0 | 0 | 1 | 0 | 0 |
| [src/test/SingleTestKeys.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleTestKeys.kt) | 0 | 0 | 1 | 0 | 0 |
| [src/test/UserMessageLocalizationTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/network/UserMessageLocalizationTest.kt) | 0 | 0 | 1 | 0 | 0 |
| [src/test/UserMessageOrLocalizationTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/network/UserMessageOrLocalizationTest.kt) | 0 | 0 | 1 | 0 | 0 |
| [src/test/UserMessageOrTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/network/UserMessageOrTest.kt) | 0 | 0 | 0 | 0 | 0 |
| [src/test/VisualRemovalDelegateTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/removal/VisualRemovalDelegateTest.kt) | 2 | 0 | 0 | 0 | 0 |

</details>

| XML-Datei | Kommentare geprüft | Geändert |
|---|---:|---:|
| [src/androidTest/AndroidManifest.xml](../../Shared/src/androidTest/AndroidManifest.xml) | 1 | 1 |
| [src/main/AndroidManifest.xml](../../Shared/src/main/AndroidManifest.xml) | 1 | 1 |
| [src/main/res/values-de/strings.xml](../../Shared/src/main/res/values-de/strings.xml) | 0 | 0 |
| [src/main/res/values/strings.xml](../../Shared/src/main/res/values/strings.xml) | 0 | 0 |
| [src/main/res/xml/image_file_paths.xml](../../Shared/src/main/res/xml/image_file_paths.xml) | 1 | 1 |
