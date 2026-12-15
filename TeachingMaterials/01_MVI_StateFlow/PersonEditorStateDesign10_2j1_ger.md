# AP 10.2j.1 – Zustandsmodell des Person-Editors

## 1. Verbindlicher Referenzstand

Der Pilot verwendet den aktuellen `PersonViewModel` aus A5_01_PeopleRoom3.
Zu Beginn stand `develop/navigation3` auf
`a9162bdc3f961960bda99b9ded592b5273903988`.
Der vorbestehende Diff umfasste 59 versionierte Pfade mit 1.454 Einfügungen
und 1.913 Löschungen. Zusätzlich waren 18 unversionierte Einzelpfade
außerhalb von `PPT_Folien/` vorhanden. Dazu gehören die A4_01-Ergänzungen
und die vier Berichte AP 10.1, AP 10.2, AP 10.2h und AP 10.2h.1.
`PPT_Folien/` wurde nur als bereits vorhandener Verzeichniseintrag erfasst.

Der PersonViewModel hat **349 physische Zeilen**, davon **320 nichtleere
Textzeilen** und **242 Zeilen mit Kotlin-Tokens außerhalb von Kommentaren**.
Die Kotlin-Codezeilen wurden mit KotlinLexer 2.5.0 ermittelt.
Die Prüfsummen beziehen sich auf die tatsächlichen Dateibytes zu Beginn.
[PersonViewModel V0](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt)

| Produktive Datei im Person-Editor | SHA-256 |
| --- | --- |
| [PersonEffect.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonEffect.kt) | `330827595ad377b869d1ae1aa87d9d572601674c8f21f5d27dffe3a5b21be0ee` |
| [PersonForm.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonForm.kt) | `35ea41b980c9c341a95072a2de2a64dcc86460c434ff036c1aeeb4ae87338041` |
| [PersonInputMapping.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonInputMapping.kt) | `a3a4de07f2bd207f0a14b6a59e80f8b584ee00aebf45e7a9c893bcb6a3bba096` |
| [PersonIntent.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonIntent.kt) | `1145052395f84e421b214a269ce6b0bcc48a10b2feae248c88a4eeb658fd1d92` |
| [PersonLoadFailure.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonLoadFailure.kt) | `a6f816dfd4426193a61eb1d58b9857fee8189d9fc1baf7f09722e71b18360e75` |
| [PersonUiState.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonUiState.kt) | `3a7859091b03445bd979dab8edd22a72781fd7960559640baaaef618906b38ed` |
| [PersonValidator.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonValidator.kt) | `682e8a15850547e90174eee1e1f53807c71907e7fba2d5009d91087286bb5e40` |
| [PersonViewModel.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt) | `28836082c84867b39a72680eeb30ec39691a865cc809c7f4c3f1cb51c8fcd8d6` |
| [comp/PersonAdapter.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt) | `d2ca328ef64a392258cc303cbfd3848d065f1cf57cdf7c6429432d0d28e8c322` |
| [comp/PersonScreen.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonScreen.kt) | `ab0992b1ab614e999e802f3c58929ac4af3d78bab7f8368f834c7f04a1fe9e0a` |

## 2. Freigegebenes EditorMode-Modell

```kotlin
sealed interface EditorMode {

   sealed interface Closable : EditorMode

   data object Loading : Closable

   data class LoadFailed(
      val failure: PersonLoadFailure,
   ) : Closable

   data object Ready : Closable

   data object EditingImage : EditorMode
   data object Saving : EditorMode

   data class Closing(
      val from: Closable,
   ) : EditorMode
}
```

Der Typ bleibt lokal im Person-Feature. `Closing.from` hält den bisherigen
Darstellungsmodus. `Saving` und `EditingImage` sind selbst nicht durch
Cancel schließbar.

## 3. PersonUiState-Entwurf

```kotlin
@Immutable
data class PersonUiState(
   val form: PersonForm = PersonForm(),
   val isNew: Boolean = true,
   val mode: EditorMode = EditorMode.Ready,
) {
   private val displayMode: EditorMode
      get() = when (mode) {
         is EditorMode.Closing -> mode.from
         else -> mode
      }

   val isLoading: Boolean
      get() = displayMode == EditorMode.Loading

   val isSaving: Boolean
      get() = mode == EditorMode.Saving

   val isEditingImages: Boolean
      get() = mode == EditorMode.EditingImage

   val loadFailure: PersonLoadFailure?
      get() = (displayMode as? EditorMode.LoadFailed)?.failure

   val isClosing: Boolean
      get() = mode is EditorMode.Closing
}
```

Die fünf Properties sind abgeleitet. V1 entfernt `_isClosing` und speichert
für den Ablauf ausschließlich `mode`. Adapter und Screen verwenden
`isLoading` und `loadFailure` weiter für die Darstellung und
`isClosing` zusätzlich für die Bedienbarkeit.

Während Closing gelten diese verbindlichen UI-Regeln.

- Toolbar-Aktionen sowie Formular-, Bild- und Retry-Buttons deaktivieren.
- Weitere Back-Aktionen dürfen keinen zweiten Abschluss auslösen.
  Die bestehende Lifecycle- und Destination-Bindung des Back-Handlers
  bleibt aktiv. Closing darf `isBackEnabled` nicht ausschalten, damit
  System Back nicht an `SingleNavDisplay` fällt und der Editor nicht vor
  Discard geschlossen wird. Ein weiterer Cancel-Intent wird ignoriert.
  Die bestehende Predictive-Back-Semantik bleibt erhalten.
- Bestehende Lade- oder Fehlerdarstellung erhalten.
- Textfelder optisch unverändert lassen. Das ViewModel ignoriert
  Text-Intents während Closing.
- Picker-Handler weiterhin stabil komponieren. Verspätete
  Kameraergebnisse weiterhin zur Bereinigung weiterleiten.

`InputValueString` bleibt unverändert. Die Shared-API erhält keinen
`enabled`-Parameter. Der Closing-Zustand allein verändert weder Fokus
noch IME-Verhalten.

[PersonAdapter V0](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt#L110) ·
[PersonScreen V0](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonScreen.kt#L42)

## 4. Vollständige Intent-Matrix

| Kürzel | Modus |
| --- | --- |
| L | `Loading` |
| LF-F | `LoadFailed(Failed)` |
| LF-N | `LoadFailed(NotFound)` |
| R | `Ready` |
| E | `EditingImage` |
| S | `Saving` |
| C-L | `Closing(from = Loading)` |
| C-F | `Closing(from = LoadFailed(Failed))` |
| C-N | `Closing(from = LoadFailed(NotFound))` |
| C-R | `Closing(from = Ready)` |

| Intent | L | LF-F | LF-N | R | E | S | C-L | C-F | C-N | C-R |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `FirstNameChange` | — | — | — | Ja | Ja | — | — | — | — | — |
| `LastNameChange` | — | — | — | Ja | Ja | — | — | — | — | — |
| `EmailChange` | — | — | — | Ja | Ja | — | — | — | — | — |
| `PhoneChange` | — | — | — | Ja | Ja | — | — | — | — | — |
| `GalleryImageSelected` | — | — | — | Ja | — | — | — | — | — | — |
| `CameraImageTaken` | Reject | Reject | Reject | Accept | Reject | Reject | Reject | Reject | Reject | Reject |
| `RemoveImage` | — | — | — | Ja | — | — | — | — | — | — |
| `ImageFailed` | Ja | Ja | Ja | Ja | Ja | Ja | — | — | — | — |
| `RetryLoad` | — | Ja | — | — | — | — | — | — | — | — |
| `Save` | — | — | — | Ja | — | — | — | — | — | — |
| `Cancel` | Ja | Ja | Ja | Ja | — | — | — | — | — | — |

Ein Strich bedeutet, dass der Intent keine Aktion auslöst.
`RetryLoad` wiederholt ausschließlich denselben Abruf aus
`LoadFailed(Failed)`. `CameraImageTaken` erreicht immer Accept oder
Reject. Bei Reject bleibt das Formular gleich, und das Delegate
bereinigt die nicht angenommene Datei nach seinem bestehenden Vertrag.
`ImageFailed` in Closing erzeugt keinen Meldungs-Effect. Die zentrale
Regelstelle von V1 entscheidet anhand des tatsächlichen `mode`.
[Intent-Einstieg V0](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L82) · [Kamera-Guard V0](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L228)

## 5. Zustandsübergänge und Session-Invariante

| Auslöser | Übergang und bestehende Operation |
| --- | --- |
| Neuer Editor | Leeres Formular, `start(emptyList())`, Ready. |
| Bestehender Editor | Loading. Ein erfolgreiches Ergebnis wird bei aktiver Coroutine und weiter bestehendem Loading übernommen. Session mit Originalpfad beginnen, Formular übernehmen, Ready. |
| Abruf ohne Datensatz / Fehler | Loading → LoadFailed(NotFound) / LoadFailed(Failed). Ein abgebrochener oder verspäteter Abruf veröffentlicht weder Daten noch Ladefehler. |
| Retry | LoadFailed(Failed) → Loading vor Start der Coroutine. Weitere Retries während Loading bleiben wirkungslos. |
| Bildoperation | Ready → EditingImage vor `launch(UNDISPATCHED)`. Rohtexte bleiben editierbar. Result und Cancellation wie in V0 behandeln. `finally` setzt ausschließlich noch aktives EditingImage auf Ready zurück. |
| Validierung vor Save | Ready bleibt bestehen. Normalisiertes Formular veröffentlichen, Fehler melden oder daraus genau einen Domain-Snapshot erstellen. |
| Save | Ready → Saving synchron vor `launch(UNDISPATCHED)`. Persistierung und Bild-Commit bleiben im Use Case. Erfolgreicher Save setzt Closing(Ready) vor Erfolgsmeldung und `NavigateBack(Save)`. `finally` setzt ausschließlich noch aktives Saving auf Ready zurück. |
| Cancel aus Ready | Closing(Ready) vor dem Coroutine-Start. Discard, dann `NavigateBack(Cancel)`. Bei gewöhnlichem Discard-Fehler Ready wiederherstellen und Fehler melden. Cancellation bleibt Cancellation und emittiert weder Fehler noch Navigation. |
| Cancel aus Loading oder LoadFailed | Closing mit dem ursprünglichen Darstellungsmodus. Ohne begonnene Session direkt `NavigateBack(Cancel)`. Spätere Ladeergebnisse werden verworfen. |

Für den produktiven Ladepfad gilt die Session-Voraussetzung. Koin stellt
pro Editor eine frische Session bereit. `init` ruft `start` direkt nur
für eine neue Person auf. Bei einer vorhandenen Person liegen
Repository-Fehler, `getOrThrow()`, `ensureActive()`, Closing-Prüfung und
die NotFound-Verzweigung vor `start`. Der anschließende Mapper übernimmt
die unveränderlichen Person-Felder und ersetzt nullable Kontaktwerte
durch leere Strings. Die konkrete `ImageEdit.start`-Implementierung
normalisiert und speichert Pfadlisten synchron. Zwischen erfolgreichem
`start` und dem Ready-Update gibt es weder Suspension noch eine
Operation mit vorgesehenem gewöhnlichem Fehlerpfad. Der breite V0-Catch
umfasst auch diesen Abschnitt. Ein produktiver Fall, der nach bereits
begonnener Session regulär in LoadFailed mündet, liegt im aktuellen
Pfad nicht vor.

V0 ruft auch vor `start` noch `discard` auf. Dessen Listen sind dort
leer. V1 kann für Loading und LoadFailed direkt navigieren. Der
vorhandene Ladeaufruf wird weder durch einen neuen `_loadJob` verwaltet
noch nach Cancel neu gestartet. Vor Ergebnisübernahme bleiben der
aktive Coroutine-Kontext und der noch gültige Modus entscheidend.
[Ladepfad V0](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L113) ·
[Save V0](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L250) ·
[Cancel V0](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L302) ·
[Person-Mapper](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonInputMapping.kt#L23) ·
[Koin-Session](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/di/appModules.kt#L146) ·
[ImageEdit](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEdit.kt#L18)

## 6. Freigegebene Verhaltensänderungen

1. Text-Intents während Loading und LoadFailed ignorieren. V0 blockiert
   sie nur während Saving und Closing.
2. Cancel vor Sessionbeginn überspringt Discard. Die bisherige
   Darstellung bleibt bis zur Navigation sichtbar.
3. `ImageFailed` während Closing ignorieren. Der Intent
   `CameraImageTaken` muss auch in Closing über Reject verarbeitet werden.

Closing wird im UiState beobachtbar. Die Anzeige folgt weiter dem
Ausgangsmodus. Try-Catch-Finally, `UNDISPATCHED`, `ensureActive()`,
Cancellation, AppTiming, EffectDispatcher, Bildsession und Delegate,
Repository-Verträge, Use Cases und Shared Navigation bleiben für V1
fachlich unverändert. V1 verwendet die bestehende Result-Verarbeitung.

## 7. Vollständige V0-Testsuite

```bash
./gradlew -p A5_01_PeopleRoom3 :testDebugUnitTest \
   --rerun --console=plain
```

Der abschließende Lauf hat `:testDebugUnitTest` tatsächlich ausgeführt.
Die XML-Berichte aus `A5_01_PeopleRoom3/build/test-results/testDebugUnitTest`
enthalten **113 Testfälle in 16 Testsuiten**, ohne Fehler, Fehlschläge oder
übersprungene Tests. Darin enthalten sind alle 112 vorbestehenden
Testfälle und der neue Charakterisierungstest. Der gezielte Lauf vor
der Ergänzung hatte 39 Testfälle ausgeführt.

| Vorhandene Prüfstelle | Übergänge und beobachtbarer Vertrag |
| --- | --- |
| `PersonViewModelTest`, `PersonViewModelImageTest` | Initiales Laden, Failed/NotFound und Retry. Rohwerte und Normalisierung, Save über Use Case, normale Fehler und Cancellation, Bildersatz und Discard. |
| `technicalFailureAndNotFound_blockSaveAndImages_untilSuccessfulRetry`, `repeatedRetries_startOnlyOneLoadForTheOriginalId` | Failed und NotFound sperren Save und Bildimport. Nur Failed kann Loading starten. Überlappende Retries rufen dieselbe ID einmal ab. |
| `lateLoadOutcomes_afterCancellation_doNotChangeState`, `cancellationResult_duringLoad_isNotAUserError`, `lateLoadOutcomes_afterAcceptedCancel_doNotRestartTheSession` | Abbruch und Closing unterdrücken verspäteten Erfolg und Ladefehler. Kein nachträgliches Starten der Session. |
| `save_freezesSnapshot_blocksDuplicatesAndNavigation_untilEffectsAreHandled` | Unveränderlicher Save-Snapshot, ein Write, keine Überschneidung mit Edit oder Cancel. Erfolgsmeldung kommt vor Navigation. Weitere Saves und Cancel bleiben auch nach Abschluss gesperrt. |
| `cancelledWrites_releaseSavingWithoutErrorOrNavigation`, `immediateCancellation_releasesSaveAndImageGuards`, `saveFailure_logsOnce_andCancellationDoesNotLogOrEmit` | Auch sofortiger Abbruch betritt die Cleanup-Grenze. Geworfene und in Result enthaltene Cancellation führen nicht zu Fehler- oder Navigations-Effects. |
| `imageImport_blocksSaveCancelAndOverlap_butAllowsTextInput`, `imageChange_distinguishesUnchangedReplacementRemovalAndFailure` | EditingImage sperrt konkurrierende Operationen. Texteingabe bleibt möglich. `null`, Ersatz, leere Auswahl und Fehler werden unterscheidbar verarbeitet. |
| `realDelegate_sharesSessionWithSave_andSupportsFailureThenRetryOrCancel`, `PersonUseCasesTest`, `PersonDependencyInjectionTest` | Bildsession bleibt innerhalb eines Visits gemeinsam und zwischen Visits getrennt. Persistierung vor Commit. Fehler, Retry und Discard behalten die bisherigen Fachverträge. |
| `acceptedCancel_discardsOnce_andBlocksQueuedActions`, `failedDiscard_allowsOneRetry_andKeepsClosingActionsBlocked`, `cancelledDiscard_hasNoErrorOrNavigation_whetherThrownOrReturned` | Cancel sperrt synchron, führt Discard einmal aus und navigiert erst danach. Gewöhnlicher Fehler lässt erneuten Cancel zu. Abbruch erzeugt keine Effects. |
| `rejectedCameraFailure_afterCancellation_doesNotPublishAnError`, `PersonBackEffectTest`, `NavigationEffectTest` | Spätes Kameraergebnis und Abbruch der Bereinigung, fachliche Back-Reasons und ihre Behandlung. |

[Koordinationstests](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt) ·
[Bildtests](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelImageTest.kt) ·
[Back-Test](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/navigation/PersonBackEffectTest.kt)

## 8. Ergänzende V0-Charakterisierung

Ein neuer Test weist Reject während des laufenden Abrufs und nach Failed
nach. Vier bestehende Tests erhalten zusätzliche Assertions für bisher
nicht beobachtete Teile ihres Ablaufs. Die bisherigen Assertions bleiben
erhalten.

| Prüfstelle | Ergänztes Prüfziel |
| --- | --- |
| `cameraResults_duringLoadAndAfterLoadFailure_areRejected` | Zwei konkrete Pfade werden in Loading beziehungsweise Failed am Delegate abgelehnt. Die jeweilige Darstellung bleibt erhalten, kein Effect. |
| `acceptedCancel_discardsOnce_andBlocksQueuedActions` | Kontrollierter Discard-Gate. Während Closing wird ein verspätetes Kamerabild abgelehnt. Formular und persistierter Pfad bleiben unverändert. Navigation folgt erst nach Discard. |
| `imageImport_blocksSaveCancelAndOverlap_butAllowsTextInput` | Spätes Kameraergebnis wird auch während laufendem Gallery-Import über Reject an das Delegate weitergegeben. |
| `lateLoadOutcomes_afterAcceptedCancel_doNotRestartTheSession` | Der UiState zeigt vor der Zustellung der späten Ergebnisse weiterhin Loading. |
| `acceptedCancel_blocksRetryOfFailedLoad` | Failed-Darstellung und Fehlerobjekt bleiben bei Cancel und dem danach gesendeten Retry erhalten. |

Der Delegate-Fake belegt die Übergabe zur technischen Bereinigung.
Das Entfernen von Dateien selbst bleibt durch die vorhandenen
Delegate-/Session-Tests und den realen Delegate im Integrationsteil
abgesichert. Die drei V1-Abweichungen werden in V0 nicht als
Ziel-Assertions erzwungen. [Koordinationstests](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt)

## 9. V1-Testkonzept

**Matrix mit echtem PersonViewModel.** Parametrisiere die 11 Intents und
die 10 Moduskontexte aus Abschnitt 4. Richte jede Kombination mit einem
frischen ViewModel und kontrollierten Fakes für Repository und
Bild-Delegate ein. Erreiche Loading, EditingImage und Saving über je
ein `CompletableDeferred`-Gate, LoadFailed über die passende Antwort
und Closing über Cancel oder erfolgreichen Save. Closing(Ready) wird
zusätzlich auf beiden Abschlusswegen geprüft. Verifiziere den
tatsächlich erreichten Modus vor dem Test-Intent. Halte die Gate-Operation
während der Auswertung offen und schließe sie im Tear-down ab.
Unter bereits eingetretenen Effects gilt nur die Differenz nach dem
Test-Intent. Die erwarteten Werte stammen aus der freigegebenen Tabelle,
unabhängig von der produktiven Guard-Auswertung.

| Fallgruppe | Messbare Assertions |
| --- | --- |
| Text, Gallery, Remove | Korrektes einzelnes Rohfeld oder genau ein Delegate-Aufruf mit erwarteter URI/Pfad bei Zulassung. Bei Sperre keine Mutation, kein Aufruf und kein Effect. Bei einem blockierten Remove einen vorhandenen Pfad explizit mitgeben. |
| Kamera | In Ready genau Accept, in jedem anderen Modus genau Reject mit dem neuen Pfad. Keine Übernahme bei Reject. Mit echtem Delegate einen frischen abgelehnten Pfad sowie Schutz eines bekannten Pfads prüfen, soweit die vorhandenen Integrationstests dies nicht bereits tragen. |
| `ImageFailed` | Außerhalb Closing genau ein `ShowError` mit dem Text. In jedem Closing-Kontext kein neuer Effect. |
| Retry, Save | Retry zählt und identifiziert den erneuten Abruf. Save nutzt einen validen geladenen oder ausgefüllten Snapshot und zählt den Write. Verbotene Kombinationen lösen weder Abruf noch Write aus. |
| Cancel | Closing mit konkretem `from` und gleicher Darstellung. Aus Ready Discard einmal vor Navigation. Aus Loading sowie beiden LoadFailed-Varianten null Discards und einmal Cancel-Navigation. |
| Erfolgs- und Fehlergrenzen | Save-Erfolg bleibt nach Effect-Zustellung und `finally` Closing(Ready). Save-Fehler und Cancellation setzen noch aktives Saving zurück. EditingImage kehrt bei Erfolg, Fehler und Cancellation nach Ready zurück. Wiederholte Abschluss-Intents während Closing ändern den Modus nicht. |
| Darstellung und Bedienbarkeit | Loading-Indikator in Closing(Loading), Fehlermeldung samt Typ in Closing(LoadFailed), sichtbares Formular in Closing(Ready). Toolbar-Aktionen sowie Formular-, Bild- und Retry-Buttons sind gesperrt. Textfelder bleiben optisch gleich, Text-Intents werden ignoriert. Fokus, IME und Zustellung der Picker-Ergebnisse bleiben erhalten. |

Die Ergänzungen zu den freigegebenen Verhaltensänderungen prüfen alle
vier Text-Intents in Loading und in beiden LoadFailed-Varianten,
`ImageFailed` in jedem Closing-Kontext sowie Cancel ohne Discard, solange
`start` noch keinen Aufruf erhalten hat. Mit Start-Aufrufzähler lässt
sich auch eine leere, bereits gestartete Session unterscheiden.
Verwendet werden beobachtete Formwerte, State, Effects und
Collaborator-Aufrufe.

- **Unverändert gültig.** V0-Verträge für Rohwerte in Ready/EditingImage,
  Snapshots, Busy, Cancellation, Fehler, spät eintreffende Ergebnisse,
  Bildsession und Effect-Reihenfolge bleiben bestehen.
- **Mechanische Anpassung.** Die aktuellen Unit- und Android-Tests von
  A5_01 konstruieren `PersonUiState` nicht direkt. Neue Fixtures setzen den
  Modus statt früherer Statusfelder. Bestehende Assertions auf Loading,
  Busy und Load-Failure greifen weiter über die abgeleiteten Properties.
- **Bewusste Unterschiede.** Nur Erwartungen an Text-Intents vor Ready,
  Discard vor Sessionbeginn und `ImageFailed` in Closing dürfen auf die
  freigegebenen Regeln umgestellt werden. Die neuen V0-Tests setzen keine
  dieser alten Verhaltensweisen voraus. Keine Assertion wird entfernt
  oder abgeschwächt.

## 10. Offene Punkte für V2 (AP 10.2j.3)

- Verbindlichkeit der vorhandenen Result-Verträge.
- Vollständige Dokumentation des `IImageEditDelegate`-Vertrags.
- `Throwable` gegenüber `Exception` in `resultOf()`.
- Direkte Tests für `resultOf()`.
- Geworfene Exceptions aus vertragskonformen Komponenten.
- Cancellation innerhalb eines Result.
- Fehler nach erfolgreicher Persistierung.
- Fehler beim anschließenden `ImageEdit.commit()`.
- Retry nach teilweise erfolgreichem Create.
- Trennung von Persistierungsfehlern und Effect-Verarbeitungsfehlern.

## 11. Git-Abschlusskontrolle

Branch und HEAD stimmen mit Abschnitt 1 überein. Index und Inhalt aller
77 vorbestehenden geänderten, fehlenden oder unversionierten Pfade
außerhalb von `PPT_Folien/` stimmen mit der Erfassung vor Beginn überein.
Die zehn SHA-256-Werte der produktiven Editor-Dateien sind identisch.
`git diff --check` meldet keine Beanstandungen.

Die Änderungen dieses Arbeitspakets betreffen ausschließlich
`PersonViewModelCoordinationTest.kt` in A5_01 und diesen neuen Bericht.
Produktiver Quellcode, Shared, A4_01, andere Lehrprojekte, Toolchain,
AGENTS.md und bestehende Berichte sind unverändert. `PPT_Folien/` blieb
unangetastet. Es gab keinen Commit, Push, Tag oder Branchwechsel. V1 und
V2 wurden nicht umgesetzt.

## 12. Abschließende V0-Abnahme (AP 10.2j.1a)

### Korrektur des Charakterisierungstests

`acceptedCancel_blocksRetryOfFailedLoad` prüft jetzt gezielt, ob derselbe
Ladefehler und dasselbe Formular sichtbar bleiben und `isLoading` falsch
ist. Die vollständige Gleichheit des UiState entfällt an dieser Stelle,
weil V1 beim Cancel den neuen Modus Closing speichert. Die übrigen
Assertions wurden beibehalten, einschließlich der Prüfung, dass kein
zweiter Lesezugriff erfolgt und `NavigateBack(Cancel)` gesendet wird.
[Koordinationstest](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L465)

```kotlin
val state = vm.stateFlow.value
assertEquals(failedState.loadFailure, state.loadFailure)
assertEquals(failedState.form, state.form)
assertFalse(state.isLoading)
```

Die verbindlichen UI-Regeln für Closing stehen in Abschnitt 3.

### Debug-Build und Tests

```bash
./gradlew -p A5_01_PeopleRoom3 :assembleDebug --console=plain
./gradlew -p A5_01_PeopleRoom3 :testDebugUnitTest --rerun --console=plain
./gradlew -p A5_01_PeopleRoom3 :connectedDebugAndroidTest --rerun --console=plain
```

Der Debug-Aufruf war erfolgreich. Gradle meldete `:assembleDebug` als
`UP-TO-DATE`. Das APK
`A5_01_PeopleRoom3/build/outputs/apk/debug/A5_01_PeopleRoom3-debug.apk` war
vorhanden. Die Test-Tasks wurden mit den angegebenen Gradle-Argumenten
über den Android-Studio-Gradle-Runner neu ausgeführt. Der Gerätelauf war
auf den vorhandenen **Pixel_10-Emulator** mit der Serienkennung
`emulator-5554` gerichtet. Der XML-Bericht führt das Gerät als
`Pixel_10(AVD) - 17` und bestätigt die Serienkennung.

| Task | XML-Berichte | Ausgeführt | Bestanden | Fehlschläge | Fehler | Übersprungen |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| `:testDebugUnitTest` | 16 | 113 | 113 | 0 | 0 | 0 |
| `:connectedDebugAndroidTest` | 1 | 20 | 20 | 0 | 0 | 0 |

Die Unit-Ergebnisse stammen aus
`A5_01_PeopleRoom3/build/test-results/testDebugUnitTest/`. Die
Instrumentierungsergebnisse stammen aus
`A5_01_PeopleRoom3/build/outputs/androidTest-results/connected/debug/TEST-Pixel_10(AVD) - 17.xml`.
Die Tests beider Läufe entsprechen dem erwarteten Umfang.

### Git-Abschluss und Meilenstein

Beim Start von AP 10.2j.1a stand `develop/navigation3` auf
`e8333dbff5ce0dd98a28c703c19f23d890a03502`. Die Vorgängerarbeiten waren
in `e8333dbf` bereits versioniert. `PPT_Folien/` war der einzige
unversionierte Verzeichniseintrag. Der Tag
`editor-v0-baseline-2026-12-15` ist vorhanden.

| Bestandteil des gemeinsamen V0-Referenzstands | Stand |
| --- | --- |
| `A4_01_ImagePicker/` | AP 10.2 in `e8333dbf`. 69 Git-Statuseinträge, davon 45 in `src/main`, 22 in Testquellmengen und zwei README-Dateien. |
| `AGENTS.md` | Freigegebene Sprachregel in `e8333dbf`. |
| `SharedNavigationMigrationAnalysis10_1_ger.md`, `SharedNavigationMigration10_2_ger.md` | Analyse und Abnahme von AP 10.1/10.2 in `e8333dbf`. |
| `SharedNavigationCodeExamples.md`, `Slides_SharedSingleNavigation_ger.md` | Zugehörige Navigation-Lehrmaterialien in `e8333dbf`. |
| `SharedImageHandlingAnalysis10_2h_ger.md`, `SharedImageHandlingDesign10_2h1_ger.md` | Bildanalyse und Entwurfsvergleich in `e8333dbf`. |
| `PersonViewModelCoordinationTest.kt` in A5_01 | Charakterisierung aus AP 10.2j.1 in `e8333dbf`, Korrektur aus AP 10.2j.1a im Arbeitsbaum. |
| `PersonEditorStateDesign10_2j1_ger.md` | Ursprünglicher Ergebnisbericht in `e8333dbf`, diese Ergänzung im Arbeitsbaum. |

Die vollständige Liste der bereits versionierten Pfade liefert
`git show --name-status --format= e8333dbf`. Im Arbeitsbaum sind nur
der [Koordinationstest](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt) und dieser
Bericht geändert. `PPT_Folien/` bleibt unversioniert und unangetastet.
Index, Arbeitsbranch und HEAD blieben unverändert. `git diff --check`
meldet keine Beanstandungen. Die **zehn SHA-256-Prüfsummen** der
produktiven Editor-Dateien aus Abschnitt 1 stimmen bytegenau überein.
Produktivcode, Shared, A4_01, die übrigen Projekte, Toolchain und
`AGENTS.md` sind unverändert.

**Offener Abnahmepunkt AP 10.2g.** In den Lehrmaterialien wurde kein
eigenständiger ergänzender Konsistenznachweis gefunden. Auch die Suche in
den Commit-Betreffzeilen ergab keinen entsprechenden Nachweis.

Vorgeschlagene Git-Befehle nach Freigabe. Der Abnahme-Tag erhält einen
eigenen Namen. Der bestehende Baseline-Tag bleibt erhalten.

```bash
git add -- \
   A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt \
   TeachingMaterials/01_MVI_StateFlow/PersonEditorStateDesign10_2j1_ger.md
git diff --cached --check
git diff --cached --stat
git commit -m "Accept editor V0 reference after full A5_01 validation"
git tag -a editor-v0-accepted-2026-12-15 \
   -m "A5_01 editor V0 accepted (113 unit, 20 Android tests)"
```

Es wurde kein Commit, Tag oder Push ausgeführt. V1 und V2 wurden nicht
begonnen.
