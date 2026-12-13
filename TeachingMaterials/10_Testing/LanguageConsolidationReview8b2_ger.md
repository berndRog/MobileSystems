# AP 8b.2 – Fachsprachliche Prüfung und KDoc-Konsolidierung in Shared

## Ausgangszustand

`develop/teaching` und `origin/develop/teaching` standen auf `31869ef3`. Der aufgelöste Referenz-Tag `teaching-baseline-2026-12-13` zeigte auf denselben Commit. Im Arbeitsbaum lagen 96 bereits vorhandene Änderungs- und neue Dokumentationspfade aus AP 8b.1. `git diff --check` war erfolgreich. Der vorgefundene Stand einschließlich der unversionierten Dokumente wurde für den Vergleich gesichert. [AGENTS.md](../../AGENTS.md) · [AP 8b.1](LanguageConsolidationValidation8b1_ger.md) · [Shared-Navigationsarchitektur](../03_Navigation3/SharedNavigationDesign.md)

## Prüfung und Befunde

Die fachsprachliche Prüfung setzte beim tatsächlichen AP-8b.1-Stand an. Der Bestand umfasst 130 Kotlin-Dateien und 566 vorhandene Kommentartokens in Produktion, Unit-Tests und Android-Tests. Für die Vertragsprüfung wurden die öffentlichen Deklarationen mit ihrer Implementierung und den zugehörigen Tests abgeglichen. Der Dateivergleich in diesem Bericht verwendet immer den AP-8b.1-Stand zu Beginn des Reviews. Codeänderungen gegenüber dem technischen Referenzstand wurden separat geprüft.

| Bereich | Präzisierte Aussage |
|---|---|
| Navigation | Ein Visit ist aktiv, wenn sein Key oben im ausgewählten Backstack liegt. Ein verdeckter oder ausgeblendeter Entry kann weiterhin einen ViewModelStore besitzen. State Restoration speichert ausgewählte Werte. Sie speichert keine ViewModel-Instanz über einen Prozessneustart hinweg. |
| Effects und Snackbar | Der Delegate transportiert den Effect. Der Handler sammelt und verarbeitet ihn. Die Anfrage an SnackbarHostState braucht für die sichtbare Anzeige einen SnackbarHost mit diesem Zustand. Ein beendeter Send-Aufruf bestätigt noch keine Anzeige. |
| Bilddateien | Abwahl, Bereinigungsversuch und erfolgreiches Löschen haben unterschiedliche Bedeutungen. Die Bestätigung einer Kameraaufnahme prüft Pfad und Dateigröße. Beim Löschen garantiert der Aufrufer die Herkunft des Pfads. |
| Netzwerk und Cancellation | ConnectionPolicy prüft Eigenschaften des Standardnetzes. Die Erreichbarkeit des konkreten Servers ergibt sich erst aus dem Request. Coroutine-Abbruch wird separat vom technischen Fehler behandelt. |
| Tests | Die Kommentare beschreiben die jeweilige Assertion. Der Aufruf eines Providers belegt dessen Zuordnung, während Vergleiche der ViewModel-Instanz und des Composition-Tokens unterschiedliche Eigenschaften belegen. |

Der offene Hinweis aus AP 8b.1 war ein veralteter Bezeichner in der Ablaufskizze von CameraPickerHandler. Die Skizze verwendet jetzt `launcher.launch(cameraImageFile.contentUri)` wie die Implementierung. Die Beschreibung unterscheidet den Versuch einer Bereinigung vom erfolgreichen Löschen.

## Statistik

| Bestand oder Änderung | Anzahl |
|---|---:|
| Kotlin-Dateien geprüft | 130 |
| Kotlin-Dateien mit dokumentarischen Änderungen gegenüber AP 8b.1 | 75 |
| KDocs aus AP 8b.1 | 27 |
| Davon im Review präzisiert | 18 |
| Davon unverändert übernommen | 9 |
| KDocs an bisher undokumentierten Deklarationen ergänzt | 49 |
| KDocs aus bisherigen Vertragskommentaren entwickelt | 61 |
| KDocs im Ergebnis | 137 |
| Sonstige überarbeitete Kommentartokens | 58 |
| In KDoc überführte //-Tokens einschließlich zwei leerer Trennzeilen | 89 |
| Kommentartokens vor und nach dem Review | 566 → 587 |
| Geschützte auskommentierte Codefragmente, Referenzen und literale Bezeichner | 8 |
| Unbegründete englische Erklärungssätze | 0 |
| XML-Dateien geprüft, Kommentare geprüft, AP-8b.2-Änderungen | 5, 3, 0 |

## Repräsentative Vorher-Nachher-Beispiele

### 1. [MultiNavigationState.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationState.kt#L61)

AP 8b.1

```kotlin
// Die Konfiguration und ihre Reihenfolge bleiben für diese Composition fest.
```

AP 8b.2

```kotlin
/**
 * Erzeugt einen stabilen Navigationszustand mit Saveable State für die Auswahl und für jeden Backstack.
 * @param topLevelKeys Geordnete, statische Konfiguration. Der erste Key ist die Startdestination.
 * @throws IllegalArgumentException Bei leerer Liste, doppelten Keys oder geänderter Konfiguration.
 */
```

Die öffentliche Factory nennt die drei überprüften Konfigurationsbedingungen und die getrennt gespeicherten Zustände.

### 2. [MultiNavigator.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigator.kt#L9)

AP 8b.1

```kotlin
// Wendet die Navigationsregeln an. Fachliche Aktionen und Persistenz bleiben beim Aufrufer.
```

AP 8b.2

```kotlin
/**
 * Ändert die Tab-Auswahl oder den Backstack der aktiven Destination.
 * Die Anwendung übergibt die fachlichen Ziele und führt Speicher- oder Abbruchaktionen selbst aus.
 */
```

Die Verantwortung für Backstacks und Tab-Auswahl bleibt getrennt von fachlichen Speicheroperationen. Die einzelnen Methoden beschreiben Owner, Visit und Rückgabewert.

### 3. [RememberNavKey.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKey.kt#L15)

AP 8b.1

```kotlin
// Speichert die Auswahl als typisierten Key. Die App legt die zulässigen Keys fest.
```

AP 8b.2

```kotlin
/**
 * Speichert die Top-Level-Auswahl als konkreten serialisierbaren NavKey.
 * Die Wiederherstellung fällt bei einem lesbaren, unzulässigen Key auf den ersten konfigurierten Key zurück. Fehler beim Deserialisieren werden weitergegeben.
 * @param initialKey Konfigurierter Key für den ersten Zustand ohne gespeicherte Auswahl.
 * @param topLevelKeys Nicht leere Liste verschiedener Keys. Der Aufrufer schreibt nur konfigurierte Keys in den zurückgegebenen Zustand.
 */
```

Lesbare, unzulässige Keys fallen auf den Start-Key zurück. Eine fehlerhafte Deserialisierung behält ihren Fehlerpfad.

### 4. [NavigationEntries.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntries.kt#L20)

AP 8b.1

```kotlin
// Auch ein verdeckter Backstack behält seinen eigenen Saveable State und seine ViewModelStores.
```

AP 8b.2

```kotlin
// Die feste Reihenfolge der Owner hält die Positionen der Decorators in der Composition stabil.
```

Der Inline-Kommentar erklärt die feste Reihenfolge der Decorators. Der KDoc beschreibt separat die Owner-bezogenen EntryProvider und die zurückgegebenen Entries.

### 5. [EffectDelegate.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDelegate.kt#L8)

AP 8b.1

```kotlin
/**
 * Sendet einmalige UI-Effects über einen gepufferten Channel.
 * [E] ist der konkrete Effect-Typ des ViewModels.
 */
```

AP 8b.2

```kotlin
/**
 * Transportiert UI-Effects des Typs [E] über einen gepufferten Channel.
 * Jeder empfangene Effect geht an einen Collector. Gleichzeitige Collector teilen
 * sich die Effects, weshalb ein Feature normalerweise nur einen UI-Collector verwendet.
 */
```

Der Vertrag unterscheidet einen gepufferten Channel von einem Broadcast an alle Collector.

### 6. [EffectHandler.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectHandler.kt#L8)

AP 8b.1

```kotlin
/**
 * Sammelt den Effect-Flow in der Composition und ruft für jeden Effect den Handler auf. Ändert sich der Flow, startet die Sammlung neu.
 */
```

AP 8b.2

```kotlin
/**
 * Sammelt [effects] in einer Coroutine der Composition und ruft [onEffect]
 * für jeden empfangenen Effect auf. Der Handler läuft nacheinander für die empfangenen Werte.
 * Beim Wechsel des Flow startet die Sammlung mit dem zu diesem Zeitpunkt übergebenen Handler neu.
 */
```

Die Sammlung läuft in der Composition und wechselt erst mit dem Flow. Der KDoc beschreibt den beim Start übernommenen Handler.

### 7. [SnackbarController.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/SnackbarController.kt#L12)

AP 8b.1

```kotlin
/**
 * Bündelt die Snackbar-Varianten und startet ihre Anzeige im übergebenen Scope.
 */
```

AP 8b.2

```kotlin
/**
 * Fordert Snackbars im übergebenen CoroutineScope an. SnackbarHostState koordiniert
 * wartende Meldungen. Sichtbar werden sie in einem SnackbarHost, der diesen Zustand verwendet.
 */
```

Eine Anzeigeanforderung und ihre sichtbare Darstellung benötigen verschiedene Komponenten.

### 8. [SnackbarController.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/SnackbarController.kt#L46)

AP 8b.1

```kotlin
// Die Snackbar bietet eine Aktion an, etwa eine Löschbestätigung oder Undo.
```

AP 8b.2

```kotlin
/**
    * Fordert eine Meldung mit Aktion an. Der Callback richtet sich nach dem Ergebnis,
    * das SnackbarHostState meldet. Bei Cancellation der Anzeige können beide Callbacks ausbleiben.
    * @param onAction Wird bei ausgeführter Aktion aufgerufen.
    * @param onDismiss Wird bei SnackbarResult.Dismissed aufgerufen.
    */
```

Der KDoc nennt die beiden Ergebnis-Callbacks und ihre Grenze bei Coroutine-Abbruch.

### 9. [ImageFileStorage.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/io/ImageFileStorage.kt#L23)

AP 8b.1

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

AP 8b.2

```kotlin
/**
 * Verwaltet Bilddateien in einem Unterverzeichnis von Context.filesDir. Beim Bestätigen
 * einer Kameraaufnahme prüft die Klasse den kanonischen Pfad und die Dateigröße.
 * Löschaufrufe arbeiten direkt mit dem vom Aufrufer übergebenen Pfad.
 *
 * @param context Android-Context, von dem nur der Application Context gehalten wird.
 * @param directoryName Unterverzeichnis von Context.filesDir.
 * @param ioDispatcher Dispatcher für blockierende Dateioperationen.
 * @param fileProviderAuthority Authority des registrierten FileProviders für die Kamera-URI.
 */
```

Die Pfadprüfung gilt beim Bestätigen der Kameraaufnahme. Die Löschmethode greift auf den ihr übergebenen Pfad zu.

### 10. [CameraPickerHandler.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/CameraPickerHandler.kt#L134)

AP 8b.1

```kotlin
// Ohne gestartete Kamera gibt es kein Ergebnis. Pfad und Datei werden bereinigt.
```

AP 8b.2

```kotlin
// Ist der Start fehlgeschlagen, verwerfen wir den Pfad und versuchen, die Datei zu löschen.
```

Der Kommentar unterscheidet das sichere Zurücksetzen des Pfads vom potenziell fehlschlagenden Löschversuch.

### 11. [CameraPickerHandler.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/CameraPickerHandler.kt#L160)

AP 8b.1

```kotlin
*          -> cameraLauncher.launch(contentUri)
```

AP 8b.2

```kotlin
*          -> launcher.launch(cameraImageFile.contentUri)
```

Die Ablaufskizze folgt dem aktuellen Launcher-Aufruf, ohne einen ausführbaren Bezeichner zu ändern.

### 12. [IImageEdit.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEdit.kt#L31)

AP 8b.1

```kotlin
// Schließt die Bildbearbeitung nach erfolgreichem Speichern ab.
```

AP 8b.2

```kotlin
/**
    * Übernimmt die aktuelle Auswahl als neuen Ausgangszustand. Der Aufrufer ruft
    * diese Funktion erst nach erfolgreichem Speichern auf. Abgewählte Originale
    * können jetzt gelöscht werden.
    */
```

Der Vertrag nennt den richtigen Zeitpunkt für den Commit und beschreibt die Rolle der gespeicherten Pfade.

### 13. [ImageEdit.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEdit.kt#L71)

AP 8b.1

```kotlin
// Fehler beim Löschen werden protokolliert. Der Aufrufer erhält weiterhin die geänderte Auswahl.
```

AP 8b.2

```kotlin
// Fehlgeschlagene Löschversuche werden protokolliert. Ein Coroutine-Abbruch läuft weiter zum Aufrufer.
```

Ein gewöhnlicher Löschfehler wird protokolliert. Cancellation kann den Aufruf unterbrechen.

### 14. [BearerTokenInterceptor.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/BearerTokenInterceptor.kt#L6)

AP 8b.1

```kotlin
/**
 * Ergänzt Requests dieses Clients um das aktuelle Access Token.
 * Die übergebene Funktion muss das Token threadsicher und ohne blockierenden Zugriff liefern.
 * Die Sitzungsverwaltung beschafft und erneuert das Token außerhalb des Interceptors.
 */
```

AP 8b.2

```kotlin
/**
 * Setzt den Authorization-Header mit dem aktuellen Access Token, falls der Request
 * keinen eigenen Header enthält und ein nicht leeres Token vorliegt.
 * @param _accessToken Threadsichere, nicht blockierende Abfrage des Tokens ohne Bearer-Präfix.
 *   Die Anwendung beschafft und erneuert das Token außerhalb des Interceptors.
 */
```

Der Vertrag benennt die Priorität eines gesetzten Authorization-Headers und die Vorbedingungen der Token-Abfrage.

### 15. [ConnectionChecker.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/ConnectionChecker.kt#L73)

AP 8b.1

```kotlin
// Private IPv4-Adressen und lokale Hostnamen benötigen nur ein lokales Netzwerk.
```

AP 8b.2

```kotlin
// Für private IPv4-Adressen und .local-Hosts wählt die Voreinstellung LOCAL_NETWORK.
```

Die Bedingung bestimmt die voreingestellte Policy anhand des Hosts. Sie macht keine Aussage über die Erreichbarkeit des Servers.

### 16. [resultOf.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/resultOf.kt#L26)

AP 8b.1

```kotlin
// Andere Exceptions werden nach der Zuordnung als Result.failure zurückgegeben.
```

AP 8b.2

```kotlin
// Nur Exceptions aus block gelangen in diesen catch-Zweig. Der Mapper läuft außerhalb des try-Blocks.
```

Der Kommentar bezieht sich auf den tatsächlichen catch-Zweig. Der ergänzte KDoc dokumentiert Fehler im Mapper und in onFinally separat.

### 17. [NavigationEntriesTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntriesTest.kt#L137)

AP 8b.1

```kotlin
// Schon vor seiner ersten Auswahl besitzt der inaktive Backstack dekorierte Entries.
```

AP 8b.2

```kotlin
// Der Owner-spezifische Provider wurde bereits vor der Auswahl des zweiten Tabs aufgerufen.
```

Die Assertion prüft den Aufruf des Providers. Sie prüft an dieser Stelle noch keine ViewModel-Instanz.

### 18. [EffectDispatcherTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcherTest.kt#L288)

AP 8b.1

```kotlin
// Eine Folge von Effects füllt den Puffer unabhängig von seiner genauen Kapazität.
```

AP 8b.2

```kotlin
// Die Anzahl genügt für den Puffer dieser Testkonfiguration. Geprüft wird die Suspension, die genaue Kapazität bleibt offen.
```

Die Kapazität wird nicht festgeschrieben. Die Assertions prüfen Suspension und den Erhalt bereits gepufferter Effects.

### 19. [VisualRemovalDelegateTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/removal/VisualRemovalDelegateTest.kt#L76)

AP 8b.1

```kotlin
// Die aktualisierte Quellliste kann schon vor dem Abschluss des Löschaufrufs im Repository eintreffen.
```

AP 8b.2

```kotlin
// Der Test liefert die neue Quellliste, bevor commit die Löschung bestätigt.
```

Die Test-Fixture liefert die Liste kontrolliert vor commit. Damit ist die geprüfte Reihenfolge ausdrücklich beschrieben.

## Abdeckung der öffentlichen Verträge

KDoc steht am Vertrag, auch wenn eine Implementierung den Vertrag einer Schnittstelle erbt. Die implementierenden Overrides erhalten daher keine zweite Fassung der Schnittstellendokumentation. Methoden, die nur einen bereits dokumentierten Effekt-Aufruf in einem Job starten, stehen unter dem Klassenvertrag des Dispatchers. Lesbare Eigenschaften wie die Icon-Referenz und einzelne triviale Logger-Methoden benötigen kein eigenes KDoc.

| Kategorie | Repräsentative Komponenten und Entscheidung |
|---|---|
| Ausreichend aus AP 8b.1 übernommen | ImageFileFormat und CameraImageFile erklären die Abbildung von Format beziehungsweise Pfad und URI. StorageResult beschreibt seine Behandlung von Cancellation. |
| Überarbeitet | ImageFileStorage, BearerTokenInterceptor, InputValueString, EffectDelegate, EffectDispatcher, EffectHandler, SnackbarController, CameraPickerHandler, GalleryPickerHandlerMultiple, ImageEdit, ScrollToItemIfNotVisible, userMessageOr, VisualRemovalDelegate. |
| Neu dokumentiert | Die folgenden Deklarationen haben jetzt erstmals KDoc. Überführungen ersetzen die bisher davorstehenden //-Verträge. |
| Einfache Deklarationen ohne Zusatz-KDoc | PersonDto bleibt als Room-Entität mit klaren Properties lesbar. createPersonDao, count, newUuid und leere oder rein delegierende Hilfstypen wie checkRows erhalten keinen zusätzlichen Vertrag. Testmethoden wie die UUID- und Ressourcenprüfungen erläutern das erwartete Verhalten bereits im Namen und in der Assertion. |

<details>
<summary>Inventar der erstmals mit KDoc dokumentierten Deklarationen</summary>

| Shared-Datei | Neu ergänzt | Aus //-Vertrag überführt |
|---|---|---|
| [IPersonDao.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/IPersonDao.kt) | [`IPersonDao`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/IPersonDao.kt#L12), [`observeAll`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/IPersonDao.kt#L19), [`insert`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/IPersonDao.kt#L33) | – |
| [AppDatabasePerson.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/database/AppDatabasePerson.kt) | [`AppDatabasePerson`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/database/AppDatabasePerson.kt#L9) | – |
| [Converters.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/database/Converters.kt) | [`InstantIsoStringConverters`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/database/Converters.kt#L6), [`InstantEpochConverters`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/database/Converters.kt#L20) | – |
| [ApiKeyInterceptor.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/ApiKeyInterceptor.kt) | [`ApiKeyInterceptor`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/ApiKeyInterceptor.kt#L6) | – |
| [ConnectionChecker.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/ConnectionChecker.kt) | [`ConnectionChecker`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/ConnectionChecker.kt#L9), [`checkConnection`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/ConnectionChecker.kt#L20) | [`policyFor`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/ConnectionChecker.kt#L58) |
| [ConnectionInterceptor.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/ConnectionInterceptor.kt) | [`ConnectionInterceptor`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/ConnectionInterceptor.kt#L6) | – |
| [ConnectionPolicy.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/ConnectionPolicy.kt) | [`ConnectionPolicy`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/ConnectionPolicy.kt#L3) | – |
| [NetworkExceptionMapper.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/NetworkExceptionMapper.kt) | [`NetworkExceptionMapper`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/NetworkExceptionMapper.kt#L11), [`map`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/NetworkExceptionMapper.kt#L17) | – |
| [NetworkExceptions.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/NetworkExceptions.kt) | – | [`NetworkException`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/NetworkExceptions.kt#L5), [`NoLocalNetworkException`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/NetworkExceptions.kt#L14), [`NoNetworkConnectionException`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/NetworkExceptions.kt#L22), [`NoInternetConnectionException`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/NetworkExceptions.kt#L29), [`NetworkTimeoutException`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/NetworkExceptions.kt#L36), [`ServerUnreachableException`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/NetworkExceptions.kt#L44), [`HttpRequestException`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/NetworkExceptions.kt#L52), [`NetworkRequestException`](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/NetworkExceptions.kt#L62) |
| [databaseModule.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/di/databaseModule.kt) | [`databaseModule`](../../Shared/src/main/java/de/rogallab/mobile/shared/di/databaseModule.kt#L12) | – |
| [databaseModulePerson.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/di/databaseModulePerson.kt) | [`databaseModulePerson`](../../Shared/src/main/java/de/rogallab/mobile/shared/di/databaseModulePerson.kt#L14) | – |
| [networkModule.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/di/networkModule.kt) | [`networkModule`](../../Shared/src/main/java/de/rogallab/mobile/shared/di/networkModule.kt#L21) | – |
| [IStringProvider.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/IStringProvider.kt) | [`IStringProvider`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/IStringProvider.kt#L5) | – |
| [IVisualRemoval.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/IVisualRemoval.kt) | – | [`update`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/IVisualRemoval.kt#L10), [`remove`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/IVisualRemoval.kt#L15), [`undo`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/IVisualRemoval.kt#L21), [`pending`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/IVisualRemoval.kt#L27), [`commit`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/IVisualRemoval.kt#L32), [`restore`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/IVisualRemoval.kt#L38) |
| [IImageEdit.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEdit.kt) | [`IImageEdit`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEdit.kt#L3) | [`start`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEdit.kt#L9), [`replace`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEdit.kt#L14), [`add`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEdit.kt#L20), [`remove`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEdit.kt#L25), [`commit`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEdit.kt#L31), [`discard`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEdit.kt#L38) |
| [IImageEditDelegate.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEditDelegate.kt) | [`importGallery`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEditDelegate.kt#L11), [`acceptCamera`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEditDelegate.kt#L17), [`rejectCamera`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEditDelegate.kt#L22) | [`IImageEditDelegate`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageEditDelegate.kt#L5) |
| [IImageFileStorage.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageFileStorage.kt) | – | [`copyImageToAppStorage`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageFileStorage.kt#L12), [`createCameraImageFile`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageFileStorage.kt#L18), [`createPrivateImageFile`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageFileStorage.kt#L24), [`confirmCameraImageFile`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageFileStorage.kt#L30), [`saveDrawableToAppStorage`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageFileStorage.kt#L36), [`deleteImageFromAppStorage`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageFileStorage.kt#L48) |
| [IImageMediaStore.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageMediaStore.kt) | – | [`exportImageToMediaStore`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageMediaStore.kt#L13), [`deleteImageFromMediaStore`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IImageMediaStore.kt#L27) |
| [IVideoMediaStore.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IVideoMediaStore.kt) | – | [`createPendingVideo`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IVideoMediaStore.kt#L33), [`publishVideo`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IVideoMediaStore.kt#L45), [`deleteVideoFromMediaStore`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/IVideoMediaStore.kt#L51) |
| [ImageChange.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/ImageChange.kt) | [`ImageChange`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/ImageChange.kt#L3) | – |
| [ImageSelectionMode.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/ImageSelectionMode.kt) | [`ImageSelectionMode`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/images/ImageSelectionMode.kt#L3) | – |
| [Loggers.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/Loggers.kt) | – | [`Alog`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/Loggers.kt#L5), [`set`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/Loggers.kt#L24), [`disable`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/Loggers.kt#L50) |
| [StringProvider.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/StringProvider.kt) | [`StringProvider`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/StringProvider.kt#L7) | – |
| [resultOf.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/resultOf.kt) | [`resultOf`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/resultOf.kt#L5) | – |
| [sanitizeEmailInput.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/sanitizeEmailInput.kt) | – | [`sanitizeEmailInput`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/sanitizeEmailInput.kt#L5) |
| [sanitizePhoneInput.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/sanitizePhoneInput.kt) | – | [`sanitizePhoneInput`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/sanitizePhoneInput.kt#L3) |
| [toImageModel.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/toImageModel.kt) | – | [`String.toImageModel`](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/toImageModel.kt#L6) |
| [BaseActivity.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/BaseActivity.kt) | [`BaseActivity`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/BaseActivity.kt#L7) | – |
| [toImageModel.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/common/toImageModel.kt) | – | [`String.toImageModel`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/common/toImageModel.kt#L6) |
| [SwipeCard.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/components/SwipeCard.kt) | [`SwipeCard`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/components/SwipeCard.kt#L28) | – |
| [EffectDelegate.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDelegate.kt) | – | [`emit`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDelegate.kt#L22) |
| [EffectDispatcher.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcher.kt) | [`emit`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcher.kt#L26), [`showError`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcher.kt#L39), [`showMessage`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcher.kt#L79) | – |
| [SnackbarController.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/SnackbarController.kt) | – | [`showMessage`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/SnackbarController.kt#L21), [`showError`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/SnackbarController.kt#L33), [`showAction`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/SnackbarController.kt#L46) |
| [GalleryPickerHandlerSingle.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/GalleryPickerHandlerSingle.kt) | – | [`GalleryPickerHandlerSingle`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/GalleryPickerHandlerSingle.kt#L11) |
| [ImageEditDelegate.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEditDelegate.kt) | [`ImageEditDelegate`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageEditDelegate.kt#L17) | – |
| [ImageRenderer.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageRenderer.kt) | [`ImageRenderer`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageRenderer.kt#L19) | – |
| [ImageSelectionButtons.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageSelectionButtons.kt) | [`ImageSelectionButtons`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/ImageSelectionButtons.kt#L22) | – |
| [VideoPickerHandlerSingle.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/VideoPickerHandlerSingle.kt) | – | [`VideoPickerHandlerSingle`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/VideoPickerHandlerSingle.kt#L12) |
| [VideoPlayer.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/VideoPlayer.kt) | [`VideoPlayer`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/VideoPlayer.kt#L38) | – |
| [NavigationAnimations.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/NavigationAnimations.kt) | [`popTransitionSpec`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/NavigationAnimations.kt#L37) | [`NavigationAnimations`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/NavigationAnimations.kt#L16) |
| [PopReason.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/PopReason.kt) | – | [`PopReason`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/PopReason.kt#L3) |
| [AppBottomNavigation.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigation.kt) | – | [`AppBottomNavigation`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigation.kt#L12) |
| [MultiNavDisplay.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavDisplay.kt) | – | [`MultiNavDisplay`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavDisplay.kt#L13) |
| [MultiNavigationState.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationState.kt) | [`stackFor`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationState.kt#L44) | [`MultiNavigationState`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationState.kt#L16), [`isActive`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationState.kt#L50), [`rememberMultiNavigationState`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationState.kt#L61) |
| [MultiNavigator.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigator.kt) | [`selectTab`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigator.kt#L16), [`navigateTo`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigator.kt#L26), [`navigateBack`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigator.kt#L45), [`onSystemBack`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigator.kt#L66) | [`MultiNavigator`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigator.kt#L9) |
| [NavigationEntries.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntries.kt) | – | [`MultiNavigationState.toDecoratedEntries`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntries.kt#L10) |
| [RememberNavKey.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKey.kt) | – | [`rememberNavKey`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKey.kt#L15) |
| [TopLevelKey.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/TopLevelKey.kt) | – | [`TopLevelKey`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/TopLevelKey.kt#L7) |
| [SingleNavDisplay.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplay.kt) | [`SingleNavDisplay`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplay.kt#L15) | – |
| [SingleNavigationState.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationState.kt) | [`rememberSingleNavigationState`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationState.kt#L37) | [`SingleNavigationState`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationState.kt#L14), [`isActive`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationState.kt#L29) |
| [SingleNavigator.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigator.kt) | [`navigateTo`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigator.kt#L16), [`navigateBack`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigator.kt#L34), [`onSystemBack`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigator.kt#L56) | [`SingleNavigator`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigator.kt#L9) |
| [ButtonStepPermission.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/permissions/ButtonStepPermission.kt) | [`StepPermissionButton`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/permissions/ButtonStepPermission.kt#L14) | – |
| [CameraPermissionHandler.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/permissions/CameraPermissionHandler.kt) | [`CameraPermissionHandler`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/permissions/CameraPermissionHandler.kt#L28) | [`Context.findActivity`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/permissions/CameraPermissionHandler.kt#L104) |
| [PermissionReport.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/permissions/PermissionReport.kt) | [`Context.createPermissionsReport`](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/permissions/PermissionReport.kt#L15) | – |
| [ImageEditProcessingTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/images/ImageEditProcessingTest.kt) | [`Storage`](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/images/ImageEditProcessingTest.kt#L32) | – |
</details>

## Sprach- und Dokumentationsregeln

[AGENTS.md](../../AGENTS.md) unterscheidet jetzt den öffentlichen Vertrag im KDoc, die Begründung einer Implementierungsentscheidung im Inline-Kommentar und den übergeordneten Zusammenhang im Lernzielblock. Für Tests gilt weiterhin Deutsch in erklärenden Kommentaren. Testnamen und Given-, When- und Then-Markierungen behalten ihre technische Schreibweise.

Das [Glossar](../00_Architecture/TechnicalGlossary_ger.md) präzisiert die Begriffe Owner und Visit, Effect-Versand, ViewModelStore und Saveable State. Editor-Session ist als tatsächlich benötigter Begriff ergänzt. Die fachlichen Architektur- und Kotlin-Regeln blieben erhalten.

## Technische Absicherung

- Der tatsächliche Kotlin-Lexer aus `kotlin-compiler-embeddable:2.4.21` verglich 130 Dateien mit `31869ef3`. Typ, Text und Reihenfolge aller **55.989 Nicht-Kommentar- und Nicht-Whitespace-Tokens** stimmen exakt überein.
- Für den vorgefundenen Stand aus AP 8b.1 bestätigte derselbe Lexer zusätzlich **78.088 Tokens** einschließlich Whitespace gegenüber dem Referenzcommit. Diese Prüfung umfasst 22.099 Whitespace-Tokens.
- Ein zweiter Vergleich prüfte jede geänderte Spanne anhand der Kommentarpositionen des Lexers. Neue KDocs an zuvor undokumentierten Deklarationen fügten jeweils ganze Kommentarzeilen unmittelbar vor der Deklaration oder ihren Annotationen ein. Weiterentwickelte //-Blöcke enthielten neben ihren Kommentartokens ausschließlich die zugehörigen Trennzeichen. Der inverse Vergleich stellte den Eintrittsstand bytegenau wieder her. So blieben Einrückung, Leerzeichen und syntaktisch relevante Zeilenumbrüche an den ausführbaren Stellen nachweislich erhalten.
- Vorhandene KDoc-Tags und Links wurden gegen den Eintrittsstand geprüft. Technische Literale, Logging, Assertions und auskommentierte Codefragmente blieben erhalten. Die fünf XML-Dateien stimmen mit ihrem Eintrittsstand überein. Expat bestätigt zum Referenzcommit identische XML-Ereignisse und Bytes außerhalb der drei übersetzten XML-Kommentare aus AP 8b.1.

## Lehrbeispiele

31 komplette Shared-Codekopien samt SHA-256 wurden geprüft. 19 Kopien enthalten jetzt den geprüften KDoc- und Kommentarstand. Davon liegen 16 in den [Navigationsbeispielen](../03_Navigation3/SharedNavigationCodeExamples.md) und 3 in den [Retrofit-Beispielen](../05_Retrofit/CodeExamples.md). Die Quellpfade bleiben gültig. [Retrofit-Quellenreferenzen](../05_Retrofit/SourceReferences.md)

## Aktuelle Build- und Testergebnisse

Die Prüfungen liefen mit Corretto 21.0.12.1 über A5_01. Die Android-Tests liefen auf dem AVD `Pixel_10`, `emulator-5554`, Android 17 (API 37). Die Angaben stammen aus den aktuellen Gradle-Logs und den in dieser Ausführung erzeugten Test-XML-Dateien.


```bash
./gradlew -p A5_01_PeopleRoom3 :Shared:assembleDebug --console=plain
./gradlew -p A5_01_PeopleRoom3 :Shared:testDebugUnitTest --rerun --console=plain
./gradlew -p A5_01_PeopleRoom3 :Shared:connectedDebugAndroidTest --rerun --console=plain
```

| Task | Start mit Zeitzone | Laufzeit | Exit-Code | Status | Bestanden | Fehler | Skips | Frische XML-Dateien |
|---|---|---:|---:|---|---:|---:|---:|---:|
| :Shared:assembleDebug | 2026-12-13T16:15:11+01:00 | 3,032 s | 0 | Ausgeführt | – | – | – | 0 |
| :Shared:testDebugUnitTest | 2026-12-13T16:15:14+01:00 | 5,918 s | 0 | Ausgeführt | 203 | 0 | 0 | 32 |
| :Shared:connectedDebugAndroidTest | 2026-12-13T16:15:20+01:00 | 54,192 s | 0 | Ausgeführt | 55 | 0 | 0 | 1 |

Alle drei Zieltasks wurden ausgeführt. Die Test-Tasks wurden mit `--rerun` gestartet. Die lokalen Logs und XML-Nachweise sind in `/tmp/ap8b2-shared-k66rseef` gesichert. Summe der gemessenen Laufzeiten **63,142 s**.

## Abschluss und Empfehlung

Shared ist als fachsprachlicher und didaktischer Referenzbestand freigabefähig. Die geprüften Verträge beschreiben die Grenzen der bestehenden Implementierung. Ob ein Betriebssystemteil etwa eine zurückgelassene Datei bereinigt, ein lokales Netzwerk den Server erreicht oder ein Host eine Meldung sichtbar darstellt, ist weiterhin vom jeweiligen Ablauf abhängig. Aus diesem Review ergeben sich keine offenen fachsprachlichen Abnahmehindernisse.

Die Abschlusskontrolle umfasst `git status`, `git diff --stat`, `git diff --check`, `git diff --name-only` und `git log -3 --oneline` sowie unversionierte Pfade, Dateimodi und Symlinks. Der ausführbare Stand und alle 17 Lehrprojekte entsprechen `31869ef3`. Die Nachweise aus AP 8b.1 blieben erhalten. Der Arbeitsstand befindet sich ohne Commit auf `develop/teaching`.

