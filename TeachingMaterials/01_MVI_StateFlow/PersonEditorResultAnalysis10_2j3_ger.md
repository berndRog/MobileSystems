# AP 10.2j.3 – Result-Verträge im Person-Editor

## 1. Referenzstand

`develop/navigation3` und der Tag `editor-v1-accepted-2026-12-15`
zeigen auf `3382816200ddcbcf5b226d9bb380660681a826a0`. Der Index war leer.
Der SHA-256 des produktiven `PersonViewModel.kt` ist
`84a1d89ba255180a1ed7ad87d8bcb9a5ee513cdb3d414d75596b5788295dcbe3` und stimmt mit der V1-Messung überein.
Im Arbeitsbaum waren die separat bearbeiteten Navigationsfolien
und die unversionierten `SingleNavigation_Architecture.svg` und
`SingleNavigation_VisitGuard.svg` vorhanden. Die Analyse beruht auf
dem tatsächlichen Code dieses V1-Stands. Die 238 Unit- und 24 Android-
Tests sind Ergebnisse der V1-Abnahme.
[Implementierungs- und Abnahmebericht V1](PersonEditorStateImplementation10_2j2_ger.md)

## 2. ResultOf und gemeinsame Result-Helper

### Vollständiger Quellcode

~~~kotlin
package de.rogallab.mobile.shared.domain.utilities

import kotlin.coroutines.cancellation.CancellationException

/**
 * Führt [block] suspendierend aus und verpackt den Rückgabewert
 * in Result.success.
 * @param mapException Ordnet Fehler aus [block] vor Result.failure zu.
 *    Wirft der Mapper selbst, wird diese Exception weitergegeben.
 * @param onFinally Läuft beim Verlassen des Aufrufs auch bei Fehler
 *    oder Abbruch. Eine hier geworfene Exception kann das ursprüngliche
 *    Ergebnis ersetzen.
 * @throws CancellationException Wenn [block] einen Coroutine-Abbruch meldet.
 */
suspend inline fun <T> resultOf(
   crossinline block: suspend () -> T,       // try { block }
   crossinline onFinally: () -> Unit = {},   // finally { onFinally }
   crossinline mapException: (Throwable) -> Throwable = { it },
): Result<T> =

   try {
      Result.success(block())
   }

   // Eine CancellationException wird als Abbruch weitergegeben.
   catch (cancelled: CancellationException) { throw cancelled }

   // Nur Exceptions aus block gelangen in diesen catch-Zweig.
   // Der Mapper läuft außerhalb des try-Blocks.
   catch (throwable: Throwable) {
      Result.failure(mapException(throwable))
   }

   // onFinally läuft sowohl bei Erfolg als auch bei einer Exception.
   finally {
      onFinally()
   }
~~~


### Verhalten und mögliche Änderung der Catch-Grenze

| Eingang oder Abschluss | Heute | Bei `catch (exception: Exception)` nach dem Cancellation-Catch |
| --- | --- | --- |
| Normaler Rückgabewert aus `block` | `Result.success`, auch bei `null` und `Unit`. | Gleich. |
| Gewöhnliche geworfene Exception | `Result.failure(mapException(exception))`. | Gleich. |
| Geworfene `CancellationException` | Dieselbe Instanz wird vor dem Mapper geworfen. `onFinally` läuft. | Gleich. |
| Geworfener `Error` oder ein sonstiger `Throwable` außerhalb des Exception-Zweigs | Der Mapper erhält ihn. Ohne eigenen Mapper wird dieselbe Instanz in `Result.failure` zurückgegeben. | Der Throwable verlässt den Helper. Der Mapper läuft dafür nicht. `onFinally` läuft weiterhin. |
| Block gibt `Result.failure(CancellationException(...))` zurück | Ist `T` selbst ein Result, entsteht ein erfolgreiches äußeres Result mit diesem inneren Fehler. Die generische Funktion wertet die Nutzlast nicht aus. | Gleich. Der Aufrufer muss unwrapen oder den inneren Abbruch gezielt weitergeben. |
| Mapper liefert eine CancellationException als Wert | `Result.failure` enthält den Abbruch. Der separate Catch gilt nur für aus `block` geworfene Exceptions. | Für gemappte Exceptions gleich. |
| Mapper wirft / `onFinally` wirft | Die Mapper-Exception entkommt dem Catch. Ein werfendes `onFinally` kann jedes bisherige Result oder eine laufende Exception ersetzen, auch Cancellation. | Gleich. |

Es gibt im Helper keine implizite Prüfung des Coroutine-Jobs vor oder
nach dem Block. Ein blockinternes `getOrThrow()` ist etwa in
`PersonUcCreate`, `PersonUcUpdate` und der Bildbereinigung bewusst
eine **Entpackungsgrenze**. Es sorgt dort dafür, dass ein innerer
Cancellation-Fehler als geworfener Abbruch bis zum Caller gelangt.
[resultOf.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/resultOf.kt#L15) · [PersonUcCreate](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcCreate.kt#L18) · [ImageEdit.deleteImages](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEdit.kt#L70)

`storageResult()` ist der interne synchrone Helper für private
Dateien und Medien. Er wirft Cancellation ebenfalls ausdrücklich
weiter und fängt sonst `Throwable` ab. Er hat weder Mapper noch
Finally-Callback. `ImageFileStorage` ruft ihn innerhalb von
`withContext(ioDispatcher)` auf. Die Context-Grenze liegt außerhalb
des Helpers. Eine Verengung von `resultOf` ändert die Catch-Grenze
von `storageResult` nicht. Als weitere Muster gibt es das synchrone
Kotlin-`runCatching` beim Schließen eines Dateideskriptors in
`IVideoMediaStore`, `getOrElse` im Camera-Handler und
`Flow.catch` im A5_01-ReadModel. Der ReadModel-Flow gibt Cancellation
weiter und emittiert sonst `Result.failure(throwable)`. Der
Person-Editor lädt seine einzelne Person über das Repository.
[storageResult](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/io/StorageResult.kt#L9) · [ImageFileStorage.copyImageToAppStorage](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/io/ImageFileStorage.kt#L51) ·
[IVideoMediaStore](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IVideoMediaStore.kt#L24) ·
[CameraPickerHandler](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/CameraPickerHandler.kt#L133) ·
[PersonReadModel](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt#L27)

### Direkte Verbraucher und Auswirkung

Die Suche in produktiven Kotlin-Quellen hat **66 Aufrufstellen in
40 Dateien** ergeben. Die Zeilennummern unten bezeichnen die
Aufrufstellen. Zu den indirekten Verbrauchern gehören Apps, die
`ImageEdit` oder `ImageEditDelegate` aus Shared benutzen.
Wird der Catch enger, können insbesondere ein bisher protokollierter
Datei-Cleanup-Fehler vom Typ Error, eine Repository-Störung oder ein
Paging-Fehler einen anderen Aufruferpfad nehmen. Beim Entpacken eines bereits transportierten Fehlers bestimmt
die nächste Catch-Grenze, ob der Fehler entkommt. Deshalb bleibt die globale Catch-Grenze für V2
unverändert.

| Projekt | Produktive Dateien | Aufrufe |
| --- | ---: | ---: |
| `A4_01_ImagePicker` | 4 | 7 |
| `A5_01_PeopleRoom3` | 5 | 8 |
| `A5_02_UsedCarsRoom3` | 12 | 21 |
| `A5_10_PeopleRetrofit` | 5 | 8 |
| `A5_11_NewsApiRetrofit` | 2 | 3 |
| `A5_12_NewsApiPagingRetrofit` | 1 | 2 |
| `A5_13_UsedCarsRetrofit` | 9 | 10 |
| `Shared` | 2 | 7 |

<details>
<summary>Vollständige Liste der direkten Aufrufstellen</summary>

- **A4_01_ImagePicker**
  - [PersonRepository.kt](../../A4_01_ImagePicker/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt#L18) · 18, 21, 24, 27
  - [PersonUcCreate.kt](../../A4_01_ImagePicker/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcCreate.kt#L21) · 21
  - [PersonUcDelete.kt](../../A4_01_ImagePicker/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcDelete.kt#L27) · 27
  - [PersonUcUpdate.kt](../../A4_01_ImagePicker/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcUpdate.kt#L21) · 21
- **A5_01_PeopleRoom3**
  - [MainApplication.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/MainApplication.kt#L50) · 50
  - [PersonRepository.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt#L25) · 25, 30, 40, 50
  - [PersonUcCreate.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcCreate.kt#L19) · 19
  - [PersonUcDelete.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcDelete.kt#L25) · 25
  - [PersonUcUpdate.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcUpdate.kt#L19) · 19
- **A5_02_UsedCarsRoom3**
  - [MainApplication.kt](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/MainApplication.kt#L39) · 39
  - [CarReadModel.kt](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/data/readmodels/CarReadModel.kt#L50) · 50
  - [CarRepository.kt](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/data/repositories/CarRepository.kt#L22) · 22, 27, 36, 47
  - [PersonRepository.kt](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt#L18) · 18, 23, 32, 41
  - [TDriveRepository.kt](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/data/repositories/TDriveRepository.kt#L22) · 22, 27, 36, 46
  - [CarUcCreate.kt](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/domain/usecases/CarUcCreate.kt#L20) · 20
  - [CarUcDelete.kt](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/domain/usecases/CarUcDelete.kt#L15) · 15
  - [CarUcUpdate.kt](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/domain/usecases/CarUcUpdate.kt#L15) · 15
  - [PersonUcCreate.kt](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcCreate.kt#L14) · 14
  - [PersonUcDelete.kt](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcDelete.kt#L19) · 19
  - [PersonUcUpdate.kt](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcUpdate.kt#L14) · 14
  - [TDriveUcDelete.kt](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/domain/usecases/TDriveUcDelete.kt#L13) · 13
- **A5_10_PeopleRetrofit**
  - [PersonReadModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt#L16) · 16
  - [PersonRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt#L24) · 24, 44, 80, 118
  - [PersonUcCreate.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcCreate.kt#L24) · 24
  - [PersonUcDelete.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcDelete.kt#L22) · 22
  - [PersonUcUpdate.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcUpdate.kt#L24) · 24
- **A5_11_NewsApiRetrofit**
  - [NewsReadModel.kt](../../A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/data/readmodels/NewsReadModel.kt#L24) · 24
  - [ArticleRepository.kt](../../A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/data/repositories/ArticleRepository.kt#L34) · 34, 44
- **A5_12_NewsApiPagingRetrofit**
  - [ArticleRepository.kt](../../A5_12_NewsApiPagingRetrofit/src/main/java/de/rogallab/mobile/data/repositories/ArticleRepository.kt#L32) · 32, 41
- **A5_13_UsedCarsRetrofit**
  - [CarReadModel.kt](../../A5_13_UsedCarsRetrofit/src/main/java/de/rogallab/mobile/data/readmodels/CarReadModel.kt#L27) · 27, 50
  - [TDriveReadModel.kt](../../A5_13_UsedCarsRetrofit/src/main/java/de/rogallab/mobile/data/readmodels/TDriveReadModel.kt#L26) · 26
  - [CarUcCreate.kt](../../A5_13_UsedCarsRetrofit/src/main/java/de/rogallab/mobile/domain/usecases/CarUcCreate.kt#L18) · 18
  - [CarUcDelete.kt](../../A5_13_UsedCarsRetrofit/src/main/java/de/rogallab/mobile/domain/usecases/CarUcDelete.kt#L16) · 16
  - [CarUcUpdate.kt](../../A5_13_UsedCarsRetrofit/src/main/java/de/rogallab/mobile/domain/usecases/CarUcUpdate.kt#L18) · 18
  - [PersonUcCreate.kt](../../A5_13_UsedCarsRetrofit/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcCreate.kt#L18) · 18
  - [PersonUcDelete.kt](../../A5_13_UsedCarsRetrofit/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcDelete.kt#L16) · 16
  - [PersonUcUpdate.kt](../../A5_13_UsedCarsRetrofit/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcUpdate.kt#L18) · 18
  - [TDriveUcDelete.kt](../../A5_13_UsedCarsRetrofit/src/main/java/de/rogallab/mobile/domain/usecases/TDriveUcDelete.kt#L13) · 13
- **Shared**
  - [ImageEdit.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEdit.kt#L75) · 75
  - [ImageEditDelegate.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEditDelegate.kt#L44) · 44, 78, 101, 104, 119, 131

</details>

Ein konkreter Unterschied zeigt sich in `ImageEdit.deleteImages`.
Wenn der Storage einen Error im Result liefert, wirft `getOrThrow()`
ihn an der nächsten Grenze. Heute fängt `resultOf` ihn dort und
`onFailure` protokolliert ihn. Bei einer Verengung entkommt er
zunächst aus der Löschschleife. Bereits gelöschte Dateien bleiben
gelöscht und nachfolgende Pfade werden in diesem Lauf nicht bearbeitet.
Welche äußeren Aufrufer ihn anschließend melden, hängt von deren
Grenzen ab. Eine pauschale Änderung betrifft damit auch
Cleanup-Verhalten und nicht nur die Darstellung eines Fehlers.
[ImageEdit.deleteImages](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEdit.kt#L70)

### Direkte Vertragstests

Es gibt im untersuchten Baum keinen Test, der `resultOf()` direkt
aufruft. `StorageResultTest` prüft Erfolg, gewöhnliche Exception und
geworfene Cancellation für den eigenständigen Storage-Helper. Die
Repository-, Use-Case- und Delegate-Tests sichern das Verhalten indirekt,
mit ihren jeweiligen weiteren Fehlergrenzen.
[StorageResultTest](../../Shared/src/test/java/de/rogallab/mobile/shared/data/local/io/StorageResultTest.kt#L12) ·
[PersonUseCasesTest](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/domain/usecases/PersonUseCasesTest.kt#L141) ·
[ImageEditProcessingTest](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/images/ImageEditProcessingTest.kt#L175)

Ein direkter `Shared/src/test`-Vertragstest im Paket
`de.rogallab.mobile.shared.domain.utilities` sollte Erfolg nach
Suspension, identische Ursache bei Exception, Error und sonstigem
Throwable, geworfene Cancellation ohne Mapper, ein verschachteltes
Result mit Cancellation, Mapper-Transformation und Mapper-Ausnahme
sowie die Aufrufzahl und Fehlerpriorität von `onFinally` absichern.
Für `storageResult` fehlt die direkte Error-/Throwable-Assertion.
Diese Tests sind eine Empfehlung für einen freigegebenen Folgeschritt.

## 3. Vertragsmatrix

**Lesart.** „Geworfen“ beschreibt zuerst reguläre Laufzeitpfade.
Programmierfehler, Vertragsverletzungen austauschbarer
Implementierungen und unbehandelte Plattformfehler sind zusätzlich
angegeben. Ein KDoc allein beweist weder einen Errortyp noch das
Verhalten einer Test-Fixture. Die Produktionsbindung verwendet
`PersonRepository`, denselben `IImageEdit` für Delegate und Use Cases
sowie einen konfigurierten `EffectDispatcher`.
[appModules.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/di/appModules.kt#L145)

| Komponente und Funktion | Rückgabetyp | Erwartbare technische Fehler | Fachliche Fehler | Geworfene Exceptions | CancellationException | Error | Vorhandene Vertragsdokumentation | Vorhandene Tests | Fehlende Absicherung |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| [IPersonRepository](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/domain/repositories/IPersonRepository.kt#L8) · Einzelabruf und Writes | `Result<Person?>` bzw. `Result<Unit>` | Vertrag sieht Fehler im Result vor. | Fehlende Person als Erfolg mit null. Update/Delete können fehlende Zeile melden. | Interface verhindert direkten Wurf durch alternative Implementierung nicht. | Weitergabe dokumentiert. Kein Compilerzwang für Abbruch im Result. | Kein eigener Typvertrag. | KDoc zum Interface, fehlendem Datensatz und Room-Abbruch beim Insert. | [PersonRepositoryTest](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/data/repositories/PersonRepositoryTest.kt#L42) · Load-Fixtures im VM | Konkreter Vertrag für Error und fehlerhafte alternative Implementierungen. |
| [PersonRepository.findById](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt#L24) | `Result<Person?>` | DAO-Abfrage oder DTO-Mapping liefert Fehler im Wrapper. | Null wird erst vom Editor zu NotFound. | `resultOf` umschließt den DAO und das Mapping. Null ist kein Wurf. | Geworfener Abbruch entkommt dem Wrapper. | Aus dem Block geworfenes Error liegt zunächst im Result. | KDoc nennt Result- und Cancellation-Verhalten. | [findById_handlesExceptionsAndPropagatesCancellation](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/data/repositories/PersonRepositoryTest.kt#L147) | Error-Durchreichung bis zum Editor separat prüfen. |
| [PersonRepository.create/update/remove](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt#L29) | `Result<Unit>` | Room, Mapping, Logging und ungültiger DAO-Rückgabewert liegen im Wrapper. | Doppelter Schlüssel oder keine passende Zeile ergibt Fehler ohne separaten Domain-Typ. | `checkInserted/Updated/Deleted` wirft bei ungültigem Ergebnis. Kann nach dem DAO-Aufruf liegen. | Geworfener Abbruch wird weitergegeben. | `resultOf` liefert Error als Fehler. | KDoc zu Schreibresultat und Session-Grenze. | [Duplicate ID, Row Counts und Cancellation](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/data/repositories/PersonRepositoryTest.kt#L83) | Keine Zusicherung einer Atomizität über DAO und nachgelagerte Schritte. |
| [PersonUcCreate.invoke](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcCreate.kt#L18) und [PersonUcUpdate.invoke](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcUpdate.kt#L17) | `Result<Unit>` | Write oder anschließend `commit()` kann scheitern. | Keine zusätzliche Formularprüfung. | Write-Result wird geöffnet. Gewöhnliche Würfe von Repository oder Commit werden in das äußere Result übersetzt. | Geworfen und als Write-Result transportiert werden durch `getOrThrow` und `resultOf` weitergegeben. | Wird im äußeren Result erfasst. V1-VM wirft ihn anschließend wieder. | KDoc belegt Reihenfolge, Result unterscheidet die Phasen nicht. | [Write und Commit](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/domain/usecases/PersonUseCasesTest.kt#L141) · [Commit-Fehler](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/domain/usecases/PersonUseCasesTest.kt#L222) | Eigene Phase im Result wäre eine Vertragsänderung. Test für ViewModel nach erfolgreichem Write und defektem Erfolgseffect fehlt. |
| [IImageEditDelegate.start](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEditDelegate.kt#L12) und [ImageEditDelegate.start](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEditDelegate.kt#L41) | `Unit` | Bei der produktiven Listeninitialisierung kein vorgesehener I/O-Fehler. Abweichende Session kann werfen. | Initialisiert bekannte Originale. | Kein Wrapper bei `start`. Das ViewModel schützt den Ladeübergang. | Keine Suspension. Ein expliziter Wurf wird nicht abgefangen. | Propagiert. | Interface definiert keinen No-Throw-Vertrag. | [Original bleibt bis Commit](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/images/ImageEditProcessingTest.kt#L99) · Session-Identität im V1 | Gewöhnlichen Wurf eines austauschbaren `start` im Ladepfad gezielt absichern, falls die Catch-Grenze geändert wird. |
| [ImageEditDelegate.importGallery](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEditDelegate.kt#L46) | `Result<ImageChange>` | Lese-/Kopierfehler, Cleanup; Teilimporte als Erfolg mit `failedImports`. Vollausfall als Fehler. | Auswahlgrenze, bekannte Pfade, keine Änderung bei leerer Auswahl. | Wrapper um den gesamten Import samt `finally`. Ein werfender Storage-Fake wird dort normalisiert. | Prüft Job und gibt geworfenen oder im Storage-Result transportierten Abbruch weiter. `NonCancellable` schützt temporäre Bereinigung. | Storage-Error als Result kann in Teil-/Vollfehler zählen. Unmittelbarer Throwable im Block kann in Result.failure landen. | [Importvertrag](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEditDelegate.kt#L13) | [Teilimport, Cleanup und Cancellation im Result](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/images/ImageEditProcessingTest.kt#L79) | Cancellation nach Rückgabe aus dem Delegate und vor dem Formularupdate separat am VM prüfen. |
| [ImageEditDelegate.acceptCamera/remove](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEditDelegate.kt#L81) | `Result<ImageChange>` | Session-/Löschoperationen unter `resultOf`. Gewöhnliche Einzel-Löschfehler ggf. nur geloggt. | Duplikat/Blank kann ohne Änderung enden. Remove ändert die Auswahl. | Im Wrapper in Result übersetzt. Guard bei Accept und Cleanup bei nicht übergebener Datei. | Geworfene Cancellation weiter; Session entpackt Storage-Result. | Innerhalb Wrapper als Fehler möglich. | Accept beschrieben, Remove ohne eigenen Error-KDoc. | [Duplikate und Löschfehler](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/images/ImageEditProcessingTest.kt#L136) | Gleichartige Cancellation-/Error-Verträge für alle Funktionen am Interface präzisieren, bevor ein Caller die Fallbacks entfernt. |
| [ImageEditDelegate.rejectCamera](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEditDelegate.kt#L95) | `Result<Unit>` | Bereinigung kann scheitern. Vorläufige Datei wird nur einmal beansprucht. | Bekannte und leere Pfade sind erfolgreiche No-ops. | `deleteUnadopted` normalisiert. Pfad-Guard und Fehlerlogging stehen außerhalb seines Wrappers. | `getOrThrow` öffnet inneren Abbruch. Cleanup in `NonCancellable`; der Caller prüft die eigene Lebensdauer. | Unter Wrapper als Fehler, außerhalb nicht allgemein abgesichert. | KDoc nennt Cleanup-Result. | [Reject und Cleanup-Fehler](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/images/ImageEditProcessingTest.kt#L149) · [spätes Reject-Ergebnis](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L536) | Eigenständige Result-/Cancel-Regel für die ganze Schnittstelle, falls nötig. |
| [ImageEditDelegate.discard](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEditDelegate.kt#L109) | `Result<Unit>` | Session-Abbruch kann fehlschlagen. Regulärer Datei-Einzelfehler kann intern abgehandelt sein. | Verwirft Session-Auswahl, erhält Originale. | Produktiver Wrapper normalisiert Session-Würfe. Alternatives Delegate kann direkt werfen. | Geworfener Abbruch wird weitergegeben. Fehler-Result eines Fakes ist im Caller geprüft. | Wird im Wrapper als Fehler erfasst und von V1/Entwurf wieder geworfen. | Eigener Error-/Cancellation-KDoc für Discard fehlt. | [Discard der Session](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/images/ImageEditProcessingTest.kt#L245) · [Discard-Fehler und Abbruch](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L473) | Fallback aus dem VM erst nach Vertrag für alternative Implementierungen entfernen. |
| [IImageEdit](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEdit.kt#L8) · start, replace, add und remove | `Unit` / `List<String>` | In-Memory-Normalisierung. Austausch/Remove räumt neue Pfade best effort auf. | Abwahl eines Originals löscht es vor Save nicht. | Operationen haben keinen Result-Vertrag. Produktionscode behandelt gewöhnliche Einzellöschfehler intern. | `deleteImages` entpackt Storage-Ergebnisse, Weitergabe durch `resultOf`. | Lösch-Error unter per-Datei-Wrapper kann geloggt werden. Error außerhalb kann entkommen. | KDoc zu Session und Auswahl; konkretes Verhalten in ImageEdit. | [Session-Auswahl und Originale](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/images/ImageEditDelegateTest.kt#L18) · [Löschfehler nach Replace/Remove](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/images/ImageEditProcessingTest.kt#L265) | Error am Wrapper und Cancellation der Rückkehr zur Auswahl separat beobachten. |
| [ImageEdit.commit/discard](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEdit.kt#L53) | `Unit` | Gewöhnliche Dateifehler protokolliert; kein zusammengesetztes atomisches Result. | Commit übernimmt aktuelle Auswahl als Original. Discard stellt Originale wieder her. | Innerer Löschfehler gewöhnlich abgefangen. Abweichende Implementierung darf werfen. | Kann Bereinigung vor Abschluss stoppen; neues Original/Restore erst nach Schleife. | Per-Datei-Error kann abgefangen sein; Error außerhalb ist möglich. | Interface beschreibt Änderung der Session, Klasse dokumentiert Log und Cancellation. | [Commit und Discard](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/images/ImageEditDelegateTest.kt#L49) · [Commit-Fakes](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/domain/usecases/PersonUseCasesTest.kt#L222) | Reales Commit bei fehlschlagendem Delete und unterbrochenem Cleanup gezielt abdecken. |
| [IImageFileStorage](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageFileStorage.kt#L8) / [ImageFileStorage.copy/delete](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/io/ImageFileStorage.kt#L51) | `Result<String>` / `Result<Unit>` | URI, Provider, Streams, leere Kopie, privater Dateipfad, Delete-Fehler. | Leerer/fehlender Pfad ist bei Delete Erfolg. | `storageResult` normalisiert Blockfehler; Dispatcher-Wechsel liegt außerhalb. | Im Helper und an `withContext`-Grenze geworfen möglich, auch nach I/O. | Innerer Throwable wird im Result erfasst. | Fehler als Result und Cancellation als Wurf dokumentiert. | [StorageResultTest](../../Shared/src/test/java/de/rogallab/mobile/shared/data/local/io/StorageResultTest.kt#L12) · [Storage-Fakes und Cleanup](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/images/ImageEditProcessingTest.kt#L175) | Ein expliziter Vertragstest für Error und Dispatcher-Abbruch nach Dateioperation. |
| [CameraPickerHandler](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/CameraPickerHandler.kt#L28) · Storage-Aufrufe | Callback / Storage-Result | Dateivorbereitung, URI, Kamera-Launch, Bestätigung und Aufräumen. | Nur bestätigter Pfad wird weitergereicht. | Handler verarbeitet Storage-Result und Teile des Laufzeitfehlers vor dem VM. | Handler-Lifecycle unabhängig von der Editor-Operation. | Folgt Storage-Result und Handlerpfad. | Stabiler Handler mit Pending-Pfad. | Picker-Instrumentierung und Weitergabe in App-Tests | Die V2-VM-Änderung lässt Picker, Pending-State und Cleanup am bisherigen Ort. |
| [EffectDispatcher](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcher.kt#L30) / [EffectDelegate](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDelegate.kt#L18) · emit, showMessage, showError, launchShowError | `Unit` suspendierend bzw. `Job` | String-/Formatfehler, Factory/Logger, gepufferter Send. | Meldung und Navigation sind getrennte Effects. | Gewöhnliche Fehler werden nicht in Result übersetzt. `checkNotNull` für fehlende Message-Factory. | Prüfungen vor Ressourcen, Logging und Send. Ein Cancellation-Throwable wird ausdrücklich geworfen. | Propagiert. | Vertrag beschreibt Scope, Send und Factory. | [Abbruch, Reihenfolge und Providerfehler](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcherTest.kt#L180) | Kein V1-Editor-Test mit geworfener Erfolgsmeldung nach Persistierung. |
| [PersonInputMapping](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonInputMapping.kt#L13) und [PersonValidator.validatePerson](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonValidator.kt#L61) | `PersonForm`, `Person`, `String?` | Beim Mapping/Validieren gültiger Domänenwerte kein vorgesehener I/O. Validator liest Ressourcen bei Konstruktion. | Erste Eingabefehlermeldung oder null. Text wird kopiert/normalisiert. | Kein Result-Wrapper. Save führt Mapping und Validierung synchron vor der Schreib-Coroutine aus. | Keine Suspension. | Propagiert. | Kommentare erläutern Rohwerte, optionale Kontakte und Feldprüfung. | [PersonFormMappingTest](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/PersonFormMappingTest.kt#L12) · Save- und UI-Prüfungen | Konfigurations-/Programmierfehler bleiben von der Persistierungsgrenze getrennt. |

Das ViewModel kann bei produktivem Repository und konkreten
Create-/Update-Use-Cases gewöhnliche Fehler im Result erwarten,
wenn die Aufrufkette im bestehenden Wrapper bleibt. Die Entscheidung
über Result-Payload, Job-Abbruch, aktuell gültigen Modus und
anschließenden Effect ist danach weiterhin Aufgabe des Callers.
`IImageEditDelegate` ist austauschbar und nur teilweise dokumentiert.
Ein Garantieversprechen für beliebige Implementierungen würde
explizite Vertragstests und eine freigegebene Änderung erfordern.
[IImageEditDelegate](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEditDelegate.kt#L6) · [IPersonRepository](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/domain/repositories/IPersonRepository.kt#L5)

## 4. Try, Catch und Finally im V1-ViewModel

| Konstruktion | Welche Operation wirft und was wird verarbeitet? | Result-Umweg und Grenze bei direkter Verarbeitung | Testnachweis | Entwurfsentscheidung |
| --- | --- | --- | --- | --- |
| [loadPerson](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L117) | `delay` und DAO können abbrechen. Repository-Fakes können gewöhnlich werfen. `start`, Mapping und String-Auflösung liegen im selben try. Catch schreibt Failed nur im noch gültigen Loading. | `findById().getOrThrow()` wirft gemeldete Ursachen. Eine direkte Result-Auswertung ohne Fallback würde die getesteten direkten Würfe und Fehler der Erfolgsverarbeitung aus der Ladegrenze herausnehmen. | [thrownLoad](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelImageTest.kt#L88) · [späte Ergebnisse und Cancellation im Result](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L183) | Erwartete Fehler direkt auswerten. Das enge try über Aufruf **und** Erfolgspfad bildet direkte gewöhnliche Würfe auf denselben Fehlerzweig ab. |
| [changeImages](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L175) | Delegate-Aufruf kann suspendieren oder Cancellation werfen. `onFailure` erkennt Cancellation in Result. Ein direkter gewöhnlicher Wurf aus dem Delegate hätte schon in V1 keinen VM-Catch. | Bereits direkte Verarbeitung, ohne `getOrThrow`. Formularübernahme braucht einen gültigen Modus, Teilfehler werden unabhängig von der Auswahl gemeldet. | [Busy und ImageChange](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L317) · [Storage-Wurf und Cleanup](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/images/ImageEditProcessingTest.kt#L175) | Beide Job-Prüfungen nach dem Aufruf zu einer vor der Result-Verzweigung zusammenfassen. `try/finally`, `UNDISPATCHED`, Startprüfung und Modusprüfung unverändert. |
| [save](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L237) | Write und Commit liefern Result oder werfen Cancellation. `showMessage` kann bei Ressourcen, Logger oder Factory scheitern, danach kann der Send abbrechen. Catch behandelt gewöhnliche Ausnahmen weiterhin als Save-Fehler. | `getOrThrow` führt Result-Fehler und geworfene Fehler im bestehenden Catch zusammen. Direkte Verarbeitung allein behandelt gewöhnliche Post-Write-Ausnahmen nicht. Eine weitere innere Fehlergrenze für denselben Meldungsvertrag vergrößert den Code. | [Commit-Würfe und Abbruch](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/domain/usecases/PersonUseCasesTest.kt#L222) · [Snapshot und Reihenfolge](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L213) · [werfender String-Provider](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcherTest.kt#L323) | Den einen Save-Catch und `getOrThrow` beibehalten. Die Job-Prüfung vor `showError` in diesem Catch übernimmt der Dispatcher. |
| [cancel](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L282) | Discard kann als Fehler zurückkehren oder Cancellation werfen. Außerdem ist der Abschluss-Effect suspendierend. Catch stellt Ready nur bei Cancel aus Ready wieder her und meldet den Fehler. | V1 öffnet Discard mit `getOrThrow`. Direkte Auswertung ohne schützende Grenze würde ungewöhnliche direkte Würfe aus Delegate oder erfolgreichem Abschlussversand aus der bisherigen Behandlung nehmen. | [Retry nach Discard-Fehler und beide Abbruchformen](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L473) · [werfende Session hinter dem Delegate](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelImageTest.kt#L284) | Result direkt auswerten. Gewöhnliche direkte Würfe gelangen über denselben Fehlerzweig. Vor einer Ready-Wiederherstellung bleibt die Job-Prüfung. |

In Load und Cancel wirft der Entwurf einen transportierten Abbruch
oder einen Throwable außerhalb von Exception ausdrücklich weiter.
Damit bleibt die V1-Grenze exakt erhalten. Die Bildfehlerbehandlung
darf weiterhin einen vom Delegate transportierten Error melden.
Auch diese unterschiedliche Bestandssemantik bleibt sichtbar.

## 5. Alle elf ensureActive-Prüfungen

`ensureActive()` befragt den **aktuellen Coroutine-Job**. Ein gültiger
Job kann einen CancellationException-Wert aus einem Result empfangen.
Ein `Result.success` kann nach Abbruch eintreffen. Ein aktiver Job
kann zudem zu einem Editor gehören, der bereits Closing ist. Deshalb
haben Jobprüfung, Prüfung der Result-Ursache und Modusprüfung eigene
Aufgaben. Geworfene Cancellation läuft über die Exception-Grenze und
ist von diesen drei Prüfungen zu unterscheiden.

| Funktion und V1-Position | Geschütztes Szenario | Vorhandener Test und Reichweite | Abhängig vom Result-Vertrag | Beibehalten oder entfernen |
| --- | --- | --- | --- | --- |
| [loadPerson: Ergebnis](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L126) | Ein erfolgreicher Abruf liefert nach Abbruch oder Closing; auch vor `_images.start` schützen. | [später Erfolg nach Scope-Abbruch](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L183) und [nach akzeptiertem Cancel](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L421) | Nein. Eine gültige Nutzlast sagt nichts über den Job aus. | Beibehalten; Loading separat prüfen. |
| [loadPerson: Fehler](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L142) | Ein verspäteter Fehler darf keinen LoadFailed-State schreiben. | [verspäteter Result-Fehler und Wurf](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L183) | Nein. Vorher Cancellation im Result und geworfene Cancellation trennen. | Beibehalten vor der Statusmutation. |
| [changeImages: Start](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L181) | UNDISPATCHED betritt finally auch bei Abbruch. Ein schon abgebrochener Job soll den Delegate nicht starten. | [immediateCancellation](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L270) prüft die Kombination aus Start und finally. | Nein. Das ist vor dem ersten Rückgabewert. | Beibehalten. Die Einzelwirkung ist nicht durch einen isolierten Vor-Start-Test belegt. |
| [changeImages: Erfolg](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L184) | Nach einer suspendierenden Operation darf ein abgebrochener Job keine Formularwerte übernehmen. | [Cleanup bei Abbruch](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/images/ImageEditProcessingTest.kt#L194) indirekt. Direkter später Erfolg im VM ist eine Lücke. | Nein. Auch Success kann verspätet sein. | Als gemeinsame Prüfung nach `operation()` beibehalten. Die Modusprüfung bleibt bestehen. |
| [changeImages: Fehler](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L194) | Ein Kindauftrag oder Delegate gibt nach Abbruch einen gewöhnlichen Fehler zurück. | [EditingImage bei Fehler oder Cancellation](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonEditorIntentMatrixTest.kt#L293); spätes gewöhnliches Failure separat absichern. | Nein. Cancellation im Result wird zusätzlich explizit geprüft. | Mit der Prüfung nach Zeile 184 zusammenführen. Zwischen Rückgabe und Branch liegt keine Suspension. |
| [storeCameraImage: Reject-Fehler](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L220) | NonCancellable Cleanup kann nach Ende des Editor-Scopes einen Fehler liefern. Closing unterdrückt die Meldung. | [rejectedCameraFailure_afterCancellation](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L536) | Nein. Ein Failure kann nach abgeschlossenem Cleanup verspätet sein. | Beibehalten, auch wenn Closing gar keinen Dispatcher-Aufruf auslöst. |
| [save: Start](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L257) | Abgebrochene Schreib-Coroutine vor Delay/Write. Delay mit null Dauer ersetzt keine aktive Jobprüfung. | [immediateCancellation](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L270) · Write bleibt aus. | Nein. Vor Persistierung. | Beibehalten. |
| [save: Erfolg](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L264) | Nach Use Case und Commit darf ein abgebrochener Job weder Closing setzen noch Erfolg/Navigation auslösen. | [Snapshot, Effect-Reihenfolge und Cancellation](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L213). Später Erfolg eines NonCancellable-Writes fehlt als gezielter VM-Test. | Nein. Use-Case-Success besagt nur, dass seine Schritte abgeschlossen sind. | Beibehalten vor der Statusänderung. |
| [save: Catch](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L273) | Abgebrochenen Job vor Ressourcenauflösung, Logging und Save-Fehler-Effect stoppen. | [cancelledCaller](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcherTest.kt#L203) · [Save-Logging und Abbruch](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L515) | Nein. Die Äquivalenz hängt am konkreten Dispatcher-Vertrag. | Im VM entfernen. Der folgende `showError(resId, exception)` prüft Abbruch und Job vor jeder Ressource oder Nebenwirkung. Es gibt keine Statusmutation davor. |
| [cancel: Erfolg](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L288) | Discard kann nach Scope-Abbruch Erfolg liefern. Der erfolgreiche Abschluss wird nur bei aktivem Job verarbeitet. | [Discard vor Navigation](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L290) · [System Back mit Discard-Gate](../../A5_01_PeopleRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/PersonEditorClosingTest.kt) · gezielter Late-Success-Test fehlt. | Nein. Gilt auch ohne Discard, vor der Effect-Grenze. | Beibehalten. Der Dispatcher prüft beim Send erneut; diese Abbruchgrenze bleibt im Cancel-Pfad ausdrücklich sichtbar. |
| [cancel: Fehler](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L293) | Kein Ready-Rollback nach Job-Abbruch, auch wenn Discard einen normalen Fehler liefert. | [fehlgeschlagenes Discard und Cancellation-Formen](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L473). Später gewöhnlicher Fehler bei abgebrochenem Job bleibt ein eigenes Prüfziel. | Nein. Nach Einordnung der Fehlerursache noch vor dem State-Update nötig. | Beibehalten. Ein Dispatcher-Check käme nach dem Ready-Rollback zu spät. |

Die beiden `finally`-Blöcke und `CoroutineStart.UNDISPATCHED` bleiben
erhalten. `returnToReadyAfter` prüft den noch aktuellen Operationsmodus.
Ein erfolgreicher Save bleibt in Closing.

## 6. Fehlergrenzen nach erfolgreicher Persistierung

1. **Validierung und Mapping.** `normalized()`, Validator und
   `toPerson()` laufen synchron vor Saving und vor der Save-Fehlergrenze.
   Ein Validierungsfehler liefert Text und setzt Saving nicht. Ein
   Konfigurations- oder Programmierfehler ist kein Write-Result.
   [PersonViewModel.save](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L237)
2. **Persistierung.** Der gewählte Use Case schreibt den unveränderlichen
   Snapshot über denselben Repository-Vertrag. Row-Check und Logging
   laufen im Repository nach dem DAO-Aufruf. Ein gewöhnlicher Fehler
   nach einem bereits wirksamen Write kann daher auch dort noch
   im Result erscheinen.
   [PersonRepository.create/update](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt#L29)
3. **Commit der Bildsession.** Erst nach dem erfolgreichen
   Repository-Result ruft der Use Case `commit()` auf. `ImageEdit`
   berechnet veraltete Originale, versucht sie einzeln zu löschen und
   setzt dann `_originalImages = _images`. Ein gewöhnlicher Löschfehler,
   auch ein Wurf aus dem Storage-Fake, wird unter dem per-Pfad-Wrapper
   protokolliert und macht den produktiven Commit normalerweise nicht
   zum Fehler. Eine Datei kann dabei liegen bleiben. Cancellation kann
   die Liste vor Abschluss unterbrechen; vorherige erfolgreiche
   Löschungen werden nicht zurückgesetzt.
   [ImageEdit.commit und deleteImages](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEdit.kt#L53)
4. **Zustandsübernahme.** Nach erfolgreichem Use-Case-Result und
   aktivem Job setzt der Editor `Closing(Ready)`. Das bedingte Finally
   gibt danach Saving nicht mehr frei. Ein gewöhnlicher Fehler aus
   Write oder Commit tritt davor auf; in diesem Fall endet Saving
   in Ready. Die Use-Case-Schnittstelle enthält keinen Phasencode.
   [Write-Result, Closing und finally](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L263)
5. **Erfolgsmeldung.** String-Auflösung, Factory und Channel-Versand
   finden nach Closing statt. Ein gewöhnlicher Wurf erreicht heute
   den Save-Catch und kann `error_person_save` verursachen, selbst wenn
   die Person bereits gespeichert und die Bildsession übernommen ist.
   Scheitert diese Erfolgsmeldung, wird der folgende NavigateBack-
   Aufruf in derselben Coroutine nicht mehr erreicht.
   [EffectDispatcher.showMessage](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcher.kt#L105) ·
   [providerFailures_propagateWithoutFallbackEffects](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcherTest.kt#L323)
6. **NavigateBack-Effect.** Der Versand erfolgt nach der Erfolgsmeldung.
   Die Rückkehr des Send-Aufrufs bestätigt die Übergabe an den Channel,
   nicht die Verarbeitung durch den Host. Cancellation kann im
   Versand auftreten. Erfolgt ein UI-Fehler erst im Collector nach dem
   Empfang, liegt er außerhalb des Save-Catch.
   [EffectDelegate.emit](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDelegate.kt#L30) ·
   [EffectHandler](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectHandler.kt#L15)

`imageCommitExceptions_becomeFailuresAfterPersistence` und
`imageCommitCancellation_propagatesForCreateAndUpdate` verwenden
absichtlich eine **alternative** `IImageEdit`, deren ganzer Commit
wirft. Sie weisen den Write vor dem Fehler nach. Sie zeigen keinen
gewöhnlichen Löschfehler aus der produktiven Session. Beim Create
startet die produktive Session leer. Der erste Commit hat daher
keine alten Originale zu löschen. Ein normaler Delete-Fehler ist
dort kein erwartbarer Commit-Pfad. Beim Update mit einem Bildwechsel
können ursprüngliche Dateien bereinigt werden. Cancellation an einer
I/O-Grenze ist dann realistisch. Auch bei einer nicht suspendierenden
Commit-Ausführung kann der Job nach dem Write abgebrochen sein.
[Commit-Fakes nach Write](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/domain/usecases/PersonUseCasesTest.kt#L222) ·
[IPersonDao.insert](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/data/IPersonDao.kt#L45) · [ImageEdit.start/commit](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEdit.kt#L22)

Bei bereits persistiertem Create bleibt die ID des Form-Snapshots
gleich. Falls ein anteiliger Erfolg vor Closing als Fehler endet und
der Editor für einen Retry weiter verwendbar ist, verwendet Save
erneut Create. Room mit `OnConflictStrategy.ABORT` weist die
doppelte ID ab. Bei Update kann der bestehende Datensatz erneut
geschrieben werden. Nach einem unterbrochenen Commit können Session-
Ausgangszustand und tatsächlich vorhandene Dateien vorübergehend
auseinanderfallen. Insbesondere geht eine vor Abschluss des Commit
gesetzte Datenbankreferenz durch einen anschließenden Discard nicht
automatisch zurück. Neu übernommene Pfade aus Datenbanksicht können
von der noch unbestätigten Session als verwerfbar betrachtet werden.
Der Entwurf ändert dieses Verhalten oder die Use-Case-Semantik nicht.
[create_existingId_returnsFailureAndKeepsOriginal](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/data/repositories/PersonRepositoryTest.kt#L83) ·
[ImageEdit.commit/discard](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEdit.kt#L53)

## 7. Testverantwortlichkeiten und fehlende Vertragstests

| Prüfziel | Konkrete vorhandene Absicherung | Vertrag und weitere Prüfung |
| --- | --- | --- |
| Geworfener DAO-Fehler und Cancellation | [PersonRepositoryTest.findById_handlesExceptionsAndPropagatesCancellation](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/data/repositories/PersonRepositoryTest.kt#L147) · Write-Cancellation in derselben Klasse | DAO hat keinen Result-Vertrag. Wurf am DAO ist zulässige technische Eingabe für den Repository-Vertragstest. |
| Geworfener gewöhnlicher Repository-Fehler im VM | [thrownLoad_setsRetryableFailureAndReleasesLoading](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelImageTest.kt#L88) · [technicalFailureAndNotFound](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L100) und Late-Outcomes | Der Fake wirft dort direkt aus `IPersonRepository`; das widerspricht der dokumentierten Rückgabe gewöhnlicher Fehler. Die gemessene defensive Robustheit bleibt im Entwurf bestehen. Bei späterer Entfernung müssen der Repository-Vertragstest für den DAO-Wurf und der VM-Test für das entsprechende Failure-Result ausdrücklich erhalten bleiben. |
| Repository-Wurf während Save | [thrownSave_emitsErrorAndReleasesSaving](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelImageTest.kt#L245) · [repositoryExceptions_becomeFailuresWithoutImageChanges](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/domain/usecases/PersonUseCasesTest.kt#L141) | Der Fake wirft unter dem **realen** Use Case. Das VM sieht insoweit `Result.failure`, keinen direkt geworfenen gewöhnlichen Use-Case-Fehler. Die Use-Case-Doppelprüfung mit direktem Wurf und Fehler-Result bleibt wertvoll. |
| Technische Fehler innerhalb eines Result | [imageChange_distinguishesUnchangedReplacementRemovalAndFailure](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L348) · [saveFailure_logsOnce_andCancellationDoesNotLogOrEmit](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L515) | Fehlerinhalt und Folgeeffekt prüfen. Bei Load gilt NotFound als eigener Erfolgswert; bei Bildern bleibt Teilimport ein Erfolg. |
| Kopie und Discard werfen in tieferer Schicht | [thrownGalleryCopy](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelImageTest.kt#L159) · [failedCancel_staysOnFormForCleanupRetry](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelImageTest.kt#L284) | Der Storage-Fake verletzt den dokumentierten Result-Pfad für gewöhnliche I/O-Fehler. Der reale Delegate kapselt den Wurf. `IImageEdit.discard()` gibt Unit zurück und darf im Fake werfen; der Delegate übersetzt ihn. Kein Beleg für einen gewöhnlichen direkten Delegate-Wurf. |
| Geworfene und in Response/Result enthaltene Cancellation | [Cancellation beim Laden](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L202) · [bei Save](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L251) · [bei Discard](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L496) · [Storage-Cancellation im Result](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/images/ImageEditProcessingTest.kt#L220) | Geworfene Cancellation entspricht den Verträgen. In Result verpackte Cancellation ist gezielte, teilweise vertragswidrige Eingabe für die nächste Entpackungsgrenze. Beide Prüfziele bleiben. |
| Spätes Ergebnis und unmittelbarer Coroutine-Abbruch | [lateLoadOutcomes_afterCancellation](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L183) · [immediateCancellation](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L270) · [lateLoadOutcomes_afterAcceptedCancel](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L421) · [late Reject](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L536) | Mit kontrollierten Gates zusätzlich späten Erfolg bei Bild/Save oder späten gewöhnlichen Discard-Fehler unter beendetem Job absichern. Dabei Effekte, Form, Write- bzw. Cleanup-Aufrufe und gültigen Modus beobachten. |
| Fehler nach Persistierung und Bild-Commit | [imageCommitExceptions_becomeFailuresAfterPersistence](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/domain/usecases/PersonUseCasesTest.kt#L222) · [imageCommitCancellation_propagatesForCreateAndUpdate](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/domain/usecases/PersonUseCasesTest.kt#L236) · [doppelter Schlüssel](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/data/repositories/PersonRepositoryTest.kt#L83) | Reale Session mit fehlschlagendem Delete prüfen; Commit bleibt bei gewöhnlichem Einzelfehler erfolgreich. Zusätzlich Room/Use Case mit künstlichem Post-Write-Commit-Fehler verbinden und festen Create-Schlüssel nachweisen. Keine Kompensation einführen. |
| Success-Effects nach Write | [save_freezesSnapshot_blocksDuplicatesAndNavigation_untilEffectsAreHandled](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt#L213) · [Full Buffer, Reihenfolge, Providerfehler](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcherTest.kt#L287) | Gezielter VM-Test: Anbieter wirft nur beim Auflösen der Erfolgsmeldung. Write/Commit sind erfolgt, Closing bleibt aktiv, Save-Fehler wird einmal gemeldet, kein NavigateBack und kein weiterer Write. |
| Busy, Closing und System Back | [Intent-Matrix und Übergänge](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonEditorIntentMatrixTest.kt) · [Closing-Gerätetests](../../A5_01_PeopleRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/PersonEditorClosingTest.kt) · [Navigations- und Predictive-Back-Tests](../../A5_01_PeopleRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/AppNavigationTest.kt) | Die vollständige Matrix sowie die 24 Gerätetests bleiben gültig. Für V2 gibt es hier keine neue Fachregel. |

Die V1-Abnahme zählt 238 Unit- und 24 Android-Tests. Diese Analyse
hat die relevanten Prüfziele im Quellcode zugeordnet. Neue direkte
Wrapper-Tests und die oben genannten Gates sollen die bestehende
Abdeckung ergänzen. Ein bestandener historischer Lauf ersetzt die
V2-Abnahme nicht.
[Testergebnisse des Referenzstands](PersonEditorStateImplementation10_2j2_ger.md#10-vollständige-technische-testergebnisse)

## 8. Vollständiger bevorzugter V2-Entwurf

**Entwurf. Nicht kompiliert und nicht ausgeführt.** Der folgende
Quellcode enthält ausschließlich die geplanten Änderungen am
`PersonViewModel`. Load und Cancel verarbeiten gemeldete Fehler
direkt und behalten die funktionale Absicherung für gewöhnliche
Würfe. Die bewusst beibehaltene Save-Grenze verknüpft unverändert
Write-/Commit-Fehler und nachgelagerte Effect-Fehler mit der
bisherigen Meldung. Die tatsächliche Implementierung bleibt V1.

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

   private val _personId = personId?.toNullableInput()
   private val _stateFlow = MutableStateFlow(
      if (_personId == null) PersonUiState()
      else PersonUiState(isNew = false, mode = EditorMode.Loading),
   )
   val stateFlow: StateFlow<PersonUiState> = _stateFlow.asStateFlow()

   init {
      if (_personId == null) _images.start(emptyList())
      else loadPerson(_personId)
   }

   // Eingaben der UI und Ergebnisse der Picker laufen über denselben Einstieg.
   fun onIntent(intent: PersonIntent) {
      val mode = _stateFlow.value.mode
      if (!isAllowed(intent, mode)) return

      when (intent) {
         is PersonIntent.FirstNameChange ->
            updateForm { it.copy(firstName = intent.firstName) }
         is PersonIntent.LastNameChange ->
            updateForm { it.copy(lastName = intent.lastName) }
         is PersonIntent.EmailChange ->
            updateForm { it.copy(email = intent.email) }
         is PersonIntent.PhoneChange ->
            updateForm { it.copy(phone = intent.phone) }
         is PersonIntent.GalleryImageSelected -> storeGalleryImage(intent.sourceUri)
         is PersonIntent.CameraImageTaken -> storeCameraImage(intent.imagePath, mode)
         is PersonIntent.RemoveImage -> removeImage(intent.imagePath)
         is PersonIntent.ImageFailed -> _effects.launchShowError(intent.message)
         PersonIntent.RetryLoad -> loadPerson(checkNotNull(_personId))
         PersonIntent.Save -> save()
         PersonIntent.Cancel -> cancel(mode as EditorMode.Closable)
      }
   }

   private fun isAllowed(
      intent: PersonIntent,
      mode: EditorMode,
   ): Boolean = when (intent) {
      is PersonIntent.FirstNameChange,
      is PersonIntent.LastNameChange,
      is PersonIntent.EmailChange,
      is PersonIntent.PhoneChange -> mode == EditorMode.Ready ||
         mode == EditorMode.EditingImage

      is PersonIntent.GalleryImageSelected,
      is PersonIntent.RemoveImage,
      PersonIntent.Save -> mode == EditorMode.Ready

      // Auch abgelehnte Kameraergebnisse müssen das Delegate erreichen.
      is PersonIntent.CameraImageTaken -> true
      is PersonIntent.ImageFailed -> mode !is EditorMode.Closing
      PersonIntent.RetryLoad -> mode is EditorMode.LoadFailed &&
         mode.failure is PersonLoadFailure.Failed
      PersonIntent.Cancel -> mode is EditorMode.Closable
   }

   // Loading wird vor dem Start gesetzt und sperrt überlappende Retries.
   private fun loadPerson(id: String) {
      setMode(EditorMode.Loading)

      viewModelScope.launch {
         val result = try {
            delay(_timing.delayRead)
            _repository.findById(id).onSuccess { person ->
               // Ein inzwischen geschlossener Editor übernimmt kein Ergebnis.
               currentCoroutineContext().ensureActive()
               if (_stateFlow.value.mode != EditorMode.Loading) return@launch
               if (person == null) {
                  val failure = PersonLoadFailure.NotFound(
                     _stringProvider.getString(R.string.error_person_not_found),
                  )
                  setMode(EditorMode.LoadFailed(failure))
               } else {
                  _images.start(listOfNotNull(person.imagePath))
                  _stateFlow.update {
                     it.copy(form = person.toPersonForm(), mode = EditorMode.Ready)
                  }
               }
            }
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            Result.failure(exception)
         }
         result.onFailure { failure ->
            if (failure is CancellationException || failure !is Exception) throw failure
            currentCoroutineContext().ensureActive()
            if (_stateFlow.value.mode != EditorMode.Loading) return@launch
            val loadFailure = PersonLoadFailure.Failed(
               _stringProvider.getString(R.string.error_person_load),
            )
            setMode(EditorMode.LoadFailed(loadFailure))
         }
      }
   }

   private fun updateForm(
      change: (PersonForm) -> PersonForm,
   ) {
      _stateFlow.update { state ->
         state.copy(form = change(state.form))
      }
   }

   private fun setMode(mode: EditorMode) {
      _stateFlow.update { it.copy(mode = mode) }
   }

   private fun returnToReadyAfter(operationMode: EditorMode) {
      _stateFlow.update { state ->
         if (state.mode == operationMode) state.copy(mode = EditorMode.Ready)
         else state
      }
   }

   // Das Delegate verwaltet die Auswahl. Das ViewModel übernimmt
   // die zurückgegebenen Pfade.
   // UNDISPATCHED beginnt den try-Block vor der ersten Suspension.
   // finally gibt den Modus EditingImage wieder frei.
   private fun changeImages(
      operation: suspend () -> Result<ImageChange>,
   ) {
      setMode(EditorMode.EditingImage)
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
            currentCoroutineContext().ensureActive()
            val result = operation()
            currentCoroutineContext().ensureActive()
            result
               .onSuccess { change ->
                  if (_stateFlow.value.mode != EditorMode.EditingImage) return@onSuccess
                  change.paths?.let { paths ->
                     updateForm { it.copy(imagePath = paths.firstOrNull()) }
                  }
                  if (change.failedImports > 0) {
                     _effects.showError(SharedR.string.error_image_save)
                  }
               }
               .onFailure { error ->
                  if (error is CancellationException) throw error
                  _effects.showError(SharedR.string.error_image_save, error)
               }
         }
         finally {
            returnToReadyAfter(EditorMode.EditingImage)
         }
      }
   }

   private fun storeGalleryImage(uri: Uri) =
      changeImages { _images.importGallery(listOf(uri)) }

   // Ein Kameraergebnis kann eintreffen, während ein Save,
   // Cancel oder eine Bildaktion läuft.
   // Das Delegate versucht dann, die nicht übernommene Datei zu löschen.
   // Das Formular bleibt unverändert.
   private fun storeCameraImage(
      path: String,
      mode: EditorMode,
   ) {
      if (mode != EditorMode.Ready) {
         viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            _images.rejectCamera(path).onFailure { error ->
               if (error is CancellationException) throw error
               currentCoroutineContext().ensureActive()
               // Shared protokolliert den Fehler des Löschversuchs bereits.
               if (_stateFlow.value.mode !is EditorMode.Closing) {
                  _effects.showError(SharedR.string.error_image_save)
               }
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

      // Die normalisierte Kopie gelangt in den UiState und wird vor dem
      // Domain-Mapping validiert.
      // Der Schreibvorgang verwendet anschließend genau diesen Formularwert.
      val form = state.form.normalized()
      updateForm { form }
      val error = _validator.validatePerson(form)
      if (error != null) {
         _effects.launchShowError(error)
         return
      }
      val person: Person = form.toPerson()

      setMode(EditorMode.Saving)
      // UNDISPATCHED betritt den try-Block sofort. finally gibt Saving auch
      // bei Abbruch frei.
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
            currentCoroutineContext().ensureActive()
            delay(_timing.delayWrite)
            val result =
               if (state.isNew) _personUcCreate(person)
               else _personUcUpdate(person)

            result.getOrThrow()
            currentCoroutineContext().ensureActive()
            setMode(EditorMode.Closing(from = EditorMode.Ready))
            // Die Speicher-Coroutine sendet die Meldung vor
            // dem Navigations-Effect.
            _effects.showMessage(R.string.message_person_saved, person.fullName)
            _effects.emit(PersonEffect.NavigateBack(BackReason.Save))
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            // Der Dispatcher prüft Cancellation vor Ressourcen und Logging.
            _effects.showError(R.string.error_person_save, exception)
         }
         finally {
            returnToReadyAfter(EditorMode.Saving)
         }
      }
   }

   private fun cancel(from: EditorMode.Closable) {
      setMode(EditorMode.Closing(from = from))
      viewModelScope.launch {
         val result = try {
            // Die bereits initialisierte Session verwirft neu gewählte Bilder.
            val discard = if (from == EditorMode.Ready) _images.discard()
               else Result.success(Unit)

            discard.onSuccess {
               currentCoroutineContext().ensureActive()
               _effects.emit(PersonEffect.NavigateBack(BackReason.Cancel))
            }
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            Result.failure(exception)
         }
         result.onFailure { failure ->
            if (failure is CancellationException || failure !is Exception) throw failure
            currentCoroutineContext().ensureActive()
            if (from == EditorMode.Ready) setMode(EditorMode.Ready)
            _effects.showError(SharedR.string.error_image_save, failure)
         }
      }
   }

   companion object { private const val TAG = "<-PersonViewModel" }
}

/*
 * Didaktik und Lernziele
 *
 * Der Editor-Zustandsautomat speichert genau einen Ablaufmodus. Die zentrale
 * Intent-Regel entscheidet vor dem Start einer Operation. Der Kamera-Intent
 * durchläuft diese Regel immer, damit das Delegate verspätete Dateien
 * ablehnen und bereinigen kann.
 *
 * Closable typisiert die Ausgangsmodi für Cancel. Closing trägt den zuletzt
 * darstellbaren Zustand. Abgeleitete UiState-Properties zeigen Loading oder
 * den Ladefehler weiterhin an, während der Ablauf bereits geschlossen wird.
 *
 * Rohwerte bleiben bis Save erhalten. Die normalisierte Kopie wird im
 * UiState veröffentlicht, validiert und als Domain-Snapshot persistiert.
 * Der Use Case übernimmt anschließend die Bildsession. Save sendet die
 * Erfolgsmeldung vor der Rücknavigation.
 *
 * Erwartete Fehler werden direkt aus dem Result verarbeitet. Eine geworfene
 * CancellationException und ein als Fehler transportierter Abbruch bleiben
 * Cancellation. An Ergebnisgrenzen schützen der aktuelle Coroutine-Kontext
 * und der Modus jeweils vor Änderungen durch verspätete Ergebnisse.
 *
 * Laden und Cancel führen gemeldete Fehler und gewöhnliche geworfene
 * Fehler am selben Auswertungspunkt zusammen. Bei Save umfasst der Catch
 * weiterhin Persistierung und den Versand der Effects. finally gibt nur
 * die noch laufende Operation frei. Ein erfolgreicher Save bleibt in Closing.
 */
~~~


## 9. Quantitativer Vergleich V0, V1 und V2

Die physischen Zeilen, nichtleeren Textzeilen und Kotlin-Zeilen wurden
mit derselben Methode wie in AP 10.2j.1/j.2 bestimmt. Der
KotlinLexer 2.5.0 zählt eine Zeile, wenn sie einen Token außerhalb von
Kommentaren oder Whitespace enthält. V1 wurde gegengemessen und
entspricht den Referenzwerten. Der V2-Text wurde nur lexikalisch
vermessen. Die Versuchsfassung enthält keinen neuen Kotlin-Code
außerhalb des ViewModels. Für den Gesamtwert bleibt der V1-Bestand aus
EditorMode, PersonUiState, Adapter und Screen enthalten.

| Messgröße | V0 | V1 | V2-Entwurf | Delta zu V0 | Delta zu V1 |
| --- | ---: | ---: | ---: | ---: | ---: |
| PersonViewModel physisch | 349 | 324 | 341 | -8 (-2,3 %) | +17 (+5,2 %) |
| PersonViewModel nichtleer | 320 | 297 | 314 | -6 (-1,9 %) | +17 (+5,7 %) |
| PersonViewModel Kotlin-Zeilen | 242 | 245 | 256 | +14 (+5,8 %) | +11 (+4,5 %) |
| Betroffener Produktionscode physisch | 814 | 841 | 858 | +44 (+5,4 %) | +17 (+2,0 %) |
| Betroffener Produktionscode Kotlin-Zeilen | 587 | 626 | 637 | +50 (+8,5 %) | +11 (+1,8 %) |
| try | 4 | 4 | 4 | 0 (0,0 %) | 0 (0,0 %) |
| catch | 6 | 6 | 6 | 0 (0,0 %) | 0 (0,0 %) |
| finally | 2 | 2 | 2 | 0 (0,0 %) | 0 (0,0 %) |
| ensureActive | 11 | 11 | 9 | -2 (-18,2 %) | -2 (-18,2 %) |

Außerhalb des ViewModels sind **0 zusätzliche produktive Shared-
Zeilen** und **0 produktive Vertragsänderungen** Bestandteil des
bevorzugten Entwurfs. Die vorgeschlagenen Vertragstests sind
zusätzlicher Test-Code und gehören nicht in die Produktionssumme.
Schnittstellen-KDoc kann nach Freigabe präzisiert werden; eine
Term-, Signatur- oder Verhaltensänderung an Shared ist für den
Entwurf keine Voraussetzung.

## 10. Didaktische Bewertung

Bei Load und Cancel kann man den regulären Fehlerpfad direkt am
Result lesen und die Fallbacks für gewöhnliche Würfe gesondert
erkennen. Nach einer suspendierenden Bildoperation wird der Job
an einer gemeinsamen Grenze geprüft. Die Modusprüfung entscheidet
anschließend über die Gültigkeit für den konkreten Editor. Damit
bleiben die drei Rollen von Result, Coroutine und EditorMode
lehrbar.

Der Entwurf spart gegenüber V1 zwei Job-Prüfstellen im ViewModel
und zwei Result-zu-Exception-Umwege. Die Zahl der Catch- und
Finally-Konstruktionen bleibt gleich. Die explizite Behandlung
von Cancellation und Error vergrößert den Code um 17
physische und 11 Kotlin-Zeilen. Die Vereinfachung liegt in
der nachvollziehbaren Fehlergrenze, der Entwurf erreicht keine
substanzielle Verringerung des Quellcodeumfangs gegenüber V1.
Ein weitergehender Abbau der Fallbacks setzt eine Entscheidung
über die weiterhin zu garantierenden Fehlerfälle voraus.

## 11. Umsetzungsempfehlung für AP 10.2j.4

1. Die vorhandenen 238 Unit- und 24 Android-Prüfziele beibehalten.
   Die neuen Tests für verspätete Ergebnisse und einen Fehler der
   Erfolgsmeldung nach Persistierung gezielt ergänzen. Direkte
   Shared-Helper-Vertragstests vor einer globalen Vertragsänderung
   separat freigeben.
2. Die gemeinsame Job-Prüfung nach der Bildoperation und die
   Dispatcher-eigene Absicherung im Save-Fehlerpfad umsetzen.
   Für Load und Cancel den vorliegenden direkten Result-Pfad mit
   beibehaltenem Fallback erproben. Den Nutzen an Lesbarkeit und
   stabilen Prüfverträgen messen. Ein Ziel ausschließlich kürzerer
   Quellcode erfordert eine erneute Entscheidung vor der Übernahme.
3. Save mit der vorhandenen Fehlerklassifikation, bedingtem
   `finally` und `UNDISPATCHED` abnehmen. Die Reihenfolge
   Persistierung, Commit, Closing, Erfolgsmeldung und Navigation
   bleibt gleich. Keine Use-Case-Semantik oder Shared-API im Zuge
   der lokalen Vereinfachung ändern.

## 12. Noch erforderliche Architekturentscheidungen

- Vor einer Verengung von `resultOf` auf Exception entscheiden,
  welche Error-Fälle die direkten und indirekten Verbraucher
  zukünftig melden sollen. Dazu gehören die Mapper-/Finally-
  Regeln und das Zusammenspiel mit `storageResult`.
- Den strengeren Result-Vertrag für alternative Repository- und
  Bild-Delegate-Implementierungen bei Bedarf verbindlich machen.
  Dafür festlegen, wo direkte gewöhnliche Würfe und ein als Result
  transportierter Abbruch durch Vertragstests geprüft werden.
  Erst danach einzelne VM-Fallbacks erneut bewerten.
- Falls Persistierung, Commit und Effect-Versand zukünftig
  verschiedene Fehlermeldungen oder Retry-Entscheidungen erhalten
  sollen, die Use-Case-Semantik separat freigeben. Die aktuelle
  Person-ID bleibt beim Retry stabil. Dieser Entwurf führt keine
  Transaktions-, Rollback- oder Kompensationsarchitektur ein.

## 13. Git-Abschlusskontrolle

`develop/navigation3`, HEAD und der V1-Abnahme-Tag entsprechen dem
Ausgangsstand. Index und alle vorbestehenden Dateiinhalte sind
unverändert, einschließlich der Navigationsfolien und beider SVG-
Dateien. Der einzige neue Pfad ist dieser Analysebericht. Produktion,
Tests, Shared, A4_01 und die übrigen Lehrprojekte wurden nicht
geändert. Es gab keinen Build, Testlauf, Commit, Push, Tag oder
Branchwechsel. V2 wurde nicht implementiert.
