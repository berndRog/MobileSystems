# Architekturentwurf AP 7a: Navigation 3 in Shared

**AP 7b.3: gemeinsame Helfer sowie Single- und Multiple-Variante sind implementiert. Aktuelle Modulprüfungen und offene Befunde stehen in SharedNavigationValidation7b3.md.**

## Entscheidung und Ausgangszustand

Navigationstechnik wird zentralisiert, anwendungsspezifische Navigation bleibt lokal. Single und Multiple sind eigenständige Varianten ohne BaseNavigator, BaseNavigationState, INavigator oder gemeinsame generische Zustandsverwaltung.

Git-Ausgangspunkt: `develop/navigation3`, HEAD `c458552e` („Simplify A5_10 REST architecture with one-shot reads and establish teaching materials“). AP 6f.2b.1 einschließlich Ergänzung ist committed. Arbeitsbaum war clean, Branch laut lokalem Git-Tracking synchron mit origin/develop/navigation3. Keine noch offenen AP-6-Änderungen wurden übernommen, überschrieben oder zurückgesetzt. AGENTS.md wurde gelesen und wird eingehalten.

AP 7a verändert ausschließlich diese Entwurfsdokumente, Navigation3/README.md und TeachingMaterials/SourceIndex.md. Keine Builds, Testläufe oder produktiven Änderungen. Die frühere Ausführung von Tests in AP 6 bleibt historischer Nachweis und wird nicht als aktueller Testlauf dieses Entwurfs dargestellt.

## Vorhandene Technik: tatsächliche Bytevergleiche

Basis aller Vergleiche ist der Arbeitsbaum zu c458552e, einschließlich Packages, Imports, Kommentaren und Formatierung. Alle verglichenen Dateien besitzen bereits dieselben lokalen Package-Namen. Das Ergebnis ist echte Byteidentität, keine Normalisierung.

| Datei | Referenzprojekt | Weitere Projekte | Byteidentisch | Erforderliche Anpassung |
|---|---|---|---|---|
| Gemeinsam: BackStackOperations.kt | [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperations.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperations.kt) | A5_10_PeopleRetrofit, A5_02_UsedCarsRoom3, A5_11_NewsApiRetrofit, A5_12_NewsApiPagingRetrofit | Ja, 5 Kopien | Nur Package; add/remove/log bleiben internal. Übergangsregel AP 7b.1 beachten. |
| Gemeinsam: NavigationAnimations.kt | [Shared (Referenz zuvor A5_01_PeopleRoom3)](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/NavigationAnimations.kt) | A5_10_PeopleRetrofit, A5_02_UsedCarsRoom3, A5_11_NewsApiRetrofit, A5_12_NewsApiPagingRetrofit | Ja, 5 Kopien | Nur Package; bestehender Dauerparameter und sämtliche SAVE/CANCEL-/Predictive-Transitionen bleiben. |
| Gemeinsam: PopReason.kt | [Shared (Referenz zuvor A5_01_PeopleRoom3)](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/PopReason.kt) | A5_10_PeopleRetrofit, A5_02_UsedCarsRoom3, A5_11_NewsApiRetrofit, A5_12_NewsApiPagingRetrofit | Ja, 5 Kopien | Nur Package; öffentliche enum-Werte unverändert. |
| Single: NavigationState.kt | [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationState.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationState.kt) | A5_10_PeopleRetrofit | Ja, 2 Kopien | Umbenennen; PeopleKey durch startKey ersetzen; Factory umbenennen. |
| Single: Navigator.kt | [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigator.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigator.kt) | A5_10_PeopleRetrofit | Ja, 2 Kopien | Umbenennen und Shared-Imports; Operationen unverändert. |
| Single: comp/AppNavDisplay.kt | [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplay.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplay.kt) | A5_10_PeopleRetrofit | Ja, 2 Kopien | Umbenennen; explizite animationDuration; AppTiming/Koin entfernen; LocalActivity behalten. |
| Multiple: NavigationState.kt | [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationState.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationState.kt) | A5_11_NewsApiRetrofit, A5_12_NewsApiPagingRetrofit | Ja, 3 Kopien | Umbenennen; geordnete TopLevel-Konfiguration als Parameter/Zustand; statische Konfiguration prüfen. |
| Multiple: Navigator.kt | [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigator.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigator.kt) | A5_11_NewsApiRetrofit, A5_12_NewsApiPagingRetrofit | Ja, 3 Kopien | Umbenennen und Shared-Imports; Owner-, Root- und System-Back-Regeln unverändert. |
| Multiple: comp/AppNavDisplay.kt | [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavDisplay.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavDisplay.kt) | A5_11_NewsApiRetrofit, A5_12_NewsApiPagingRetrofit | Ja, 3 Kopien | Umbenennen; animationDuration explizit; AppTiming/Koin entfernen. |
| Multiple: NavigationEntries.kt | [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntries.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntries.kt) | A5_11_NewsApiRetrofit, A5_12_NewsApiPagingRetrofit | Ja, 3 Kopien | MultiNavigationState und dessen topLevelKeys statt globaler App-Liste. |
| Multiple: RememberNavKey.kt | [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKey.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKey.kt) | A5_11_NewsApiRetrofit, A5_12_NewsApiPagingRetrofit | Ja, 3 Kopien | Konfiguration als Parameter; gebundene Serializer-Instanz statt globalem object. |
| Multiple: TopLevelKey.kt | [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/TopLevelKey.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/TopLevelKey.kt) | A5_11_NewsApiRetrofit, A5_12_NewsApiPagingRetrofit | Ja, 3 Kopien | Offene statt versiegelter Schnittstelle; icon/labelRes als technische Verträge erhalten. |
| Multiple: comp/AppBottomNavigation.kt | [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigation.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigation.kt) | A5_11_NewsApiRetrofit, A5_12_NewsApiPagingRetrofit | Ja, 3 Kopien | TopLevel-Liste explizit übergeben; App-Import entfernen. |

Kein technischer Algorithmus muss für Room, Retrofit oder Paging variieren. Keine Datei kann im wörtlichen Sinn unverändert verschoben werden, weil mindestens das Package wechselt. Bei den drei gemeinsamen Dateien ist nur diese Package-Zeile erforderlich; Alog wird bereits aus Shared importiert. Die Navigatoren ändern zusätzlich Namen/Imports, aber keine Operationsregeln.

## Zielstruktur und Modulgrenze

Die tatsächlichen Pfade beginnen mit `Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/`:

```text
BackStackOperations.kt
NavigationAnimations.kt
PopReason.kt
single/
   SingleNavigationState.kt
   SingleNavigator.kt
   SingleNavDisplay.kt
multiple/
   MultiNavigationState.kt
   MultiNavigator.kt
   MultiNavDisplay.kt
   NavigationEntries.kt
   RememberNavKey.kt
   TopLevelKey.kt
   AppBottomNavigation.kt
```

Packages: de.rogallab.mobile.shared.ui.navigation, .single und .multiple.

| Verantwortung | Ort |
|---|---|
| NavKeys, Geschäftsparameter, entryId/UUID, Icons, Resource-Werte, Tab-Reihenfolge | NavigationKeys.kt der Anwendung |
| EntryProvider, Koin-Auflösung, Listen-ViewModels, Detail-ViewModels, fachliche Effects und Callbacks | AppNavigation.kt der Anwendung |
| SnackbarHostState, langlebiger SnackbarController-Scope und Actions mit ursprünglicher ID | AppNavigation.kt und lokale Adapter |
| Zustandsbesitz, reaktive Abfragen und modulinterne Mutable Stacks | SingleNavigationState bzw. MultiNavigationState |
| Push, Pop, Owner-/Visit-/Root-Guards, System Back, Logging | SingleNavigator bzw. MultiNavigator |
| Decorators, Entries und Transitionen | Shared-Displays und NavigationEntries |
| Scaffolds, FAB, IME, Insets und BottomNavigation-Slot | bestehende Adapter |
| Read/CancelRead und One-Shot-Abrufe in A5_10 | PeopleAdapter/PeopleViewModel, niemals Navigator |

In jedem Anwendungs-Navigationsverzeichnis bleiben zwei Dateien. Für deren Quellcode wird keine Identität gefordert. Bei den Multiple-Listenadaptern sind darüber hinaus Imports des Shared-TopLevelKey/AppBottomNavigation und ein explizites topLevelKeys-Argument nötig. Das ist keine neue Adapter- oder Scaffold-Architektur.

## Öffentliche Schnittstellen

Vollständige, zusammenhängende Quellen: [SharedNavigationCodeExamples.md](SharedNavigationCodeExamples.md).

```kotlin
@Composable
fun rememberSingleNavigationState(
   startKey: NavKey,
): SingleNavigationState

@Composable
fun SingleNavDisplay(
   navState: SingleNavigationState,
   onSystemBack: () -> Boolean,
   animationDuration: Int,
   modifier: Modifier = Modifier.fillMaxSize(),
   entryProvider: (NavKey) -> NavEntry<NavKey>,
)

@Composable
fun rememberMultiNavigationState(
   topLevelKeys: List<TopLevelKey>,
): MultiNavigationState

@Composable
fun MultiNavDisplay(
   navState: MultiNavigationState,
   onSystemBack: () -> Boolean,
   animationDuration: Int,
   modifier: Modifier = Modifier.fillMaxSize(),
   entryProviderFor: (owner: TopLevelKey) -> (NavKey) -> NavEntry<NavKey>,
)

@Composable
fun AppBottomNavigation(
   topLevelKeys: List<TopLevelKey>,
   selectedTopLevel: TopLevelKey,
   onTopLevelSelected: (TopLevelKey) -> Unit,
)
```

Diese Signaturübersicht ist kein separat kompilierbarer Quellcode. Die vollständigen Funktionskörper stehen in CodeExamples.

SingleNavigator behält navigateTo(from, destination): Boolean, navigateBack(from, reason): Boolean, onSystemBack(): Boolean und logStack. MultiNavigator behält selectTab(key): Unit, navigateTo(owner, from, destination): Boolean, navigateBack(owner, from, reason): Boolean, onSystemBack(): Boolean und logStacks. Die Zustandskonstruktoren, Mutable Stacks, ausgewählte MutableState-Referenz und Setter bleiben internal.

Single: startKey ist der statische Initial-/Root-Key der Anwendung. rememberNavBackStack(startKey) und remember(backStack) bleiben erhalten. Initialelemente sind kein Auftrag, eine wiederhergestellte Historie bei Recomposition zurückzusetzen.

Multiple: die Anwendung liefert eine statische geordnete Liste. Erster Key = Startdestination. Leere Listen und wertgleiche doppelte Keys werden vor Erzeugung der Stacks abgewiesen. Eine Kopie der anfänglichen Konfiguration wird festgehalten; spätere Änderungen werden ausdrücklich abgewiesen. Die Reihenfolge muss auch zwischen Save und Restore stabil bleiben; der Guard innerhalb einer Komposition ist keine Versionsmigration alter Slot-Zuordnungen. Es gibt keine dynamische Tab-Infrastruktur. Öffentlich sind Konfiguration und live Stack-Ansichten unveränderbar; Snapshot-Lesezugriffe bleiben reaktiv.

## Verhalten bleibt erhalten

| Fall | Single | Multiple |
|---|---|---|
| Akzeptierter navigateBack | Pop über Root, Grund erst nach Guard setzen | nur aktiver Owner/Visit; identische Regel |
| Abgewiesener fachlicher Pop | Stack und PopReason unverändert | Stack und PopReason unverändert |
| System Back am Start-Root | false; PopReason unverändert | false; bestehendes Zurücksetzen auf CANCEL bleibt |
| System Back am anderen Tab-Root | nicht vorhanden | zum Start-Tab, alle Historien erhalten |
| Erneute Tab-Auswahl | nicht vorhanden | Historie und PopReason bleiben erhalten |
| Predictive-Back-Abbruch | kein Stack-/Fachzustandswechsel | kein Stack-/Tab-/Fachzustandswechsel |
| Save/Cancel im Editor | erst fachliches Closing, danach Effect/Callback | gleiche Zuständigkeitsgrenze |

Die unterschiedliche System-Back-Regel für PopReason an der Root ist bewusst keine zu vereinheitlichende Abweichung. MultiNavigator bleibt beim vorhandenen Regelwerk; eine unbekannte, nicht konfigurierte Owner-Auswahl gehört nicht zum gültigen Aufrufvertrag. Die bereits vorhandene fehlende Validierung fremder selectTab-Aufrufe wird separat als Risiko dokumentiert, nicht als neues Feature behoben. Auch stackFor und navigateBack verwenden für den Besitzer zunächst getValue: ein nicht konfigurierter Owner kann deshalb werfen. Gültige UI-Callbacks erhalten ihren Owner aus der konfigurierten Provider-Schleife; diese Vorbedingung bleibt erhalten.

Person → Car in A5_02 behält den ursprünglichen Owner PeopleKey. Derselbe fachliche Car-Typ im Cars-Stack besitzt einen anderen Besuch; der Key-Typ bestimmt nicht automatisch den Besitzer. Die vorhandenen Entry-IDs bleiben maßgeblich; keine neue Content-Key- oder Owner-ID-Strategie.

## Display, Root-Exit und Activity

Empfehlung: LocalActivity.current und das bestehende `if (!onSystemBack()) activity?.finish()` bleiben in den zwei Android-Displays. Shared ist bereits ein Android-UI-Modul mit Activity-Compose-Abhängigkeit. Ein zusätzlicher Root-Exit-Callback würde fünf Hosts erweitern, ohne derzeit anderes Host-Verhalten zu benötigen. Navigatoren kennen weiterhin keine Activity.

Die Bibliothek ruft bei einer einzelnen Root-Szene den Back-Callback nicht zwingend auf: der interne Handler ist nur mit nicht leeren previousEntries aktiviert. Reguläres Activity-Back und die vorhandenen Exit-Aktionen bleiben deshalb relevant. Es wird kein neuer BackHandler eingeführt, der eine Root-Szene künstlich konsumiert. Die bestehenden App-Root-/Predictive-Tests müssen dieses sichtbare Verhalten erhalten.

AppTiming und Koin entfallen vollständig aus Shared-Navigation. Der Host löst sein AppTiming auf und übergibt animationDuration. Die bestehenden Tween-, SAVE-, CANCEL- und Predictive-Transitionen bleiben unverändert.

## Decorators und Lebensdauer

SingleNavDisplay verwendet direkt den schreibgeschützten Backstack mit explizitem onBack, SaveableStateHolder-Decorator und ViewModelStore-Decorator.

NavigationEntries iteriert immer über alle statisch geordneten Top-Level-Keys und dekoriert jeden Stack am festen Kompositionsort. Es werden nicht nur die gerade sichtbaren Historien dekoriert. Jeder Provider bleibt an seinen Owner gebunden. Die Entry-Liste besteht entweder aus dem Start-Stack oder aus dem vollständigen Start-Stack plus ausgewähltem Stack. Dieses Präfix stellt die vorige Szene beim Back an einem anderen Tab-Root bereit.

Inaktive/überdeckte Entries behalten ihre Stores und Saveable States. Nicht sichtbare Inhalte müssen dafür nicht dauerhaft als Screen komponiert sein. Nach einem Pop wird der Store freigegeben, sobald der ausgehende Entry nach der Transition nicht mehr verwendet wird; nicht pauschal synchron im remove-Aufruf. Neue Besuche mit neuer entryId erzeugen neue Stores.

Listen-ViewModels bleiben oberhalb der Entries in AppNavigation. Detail-ViewModels entstehen weiterhin innerhalb des dekorierten Entries. Shared führt weder Koin noch fachliche ViewModel-Typen ein. Paging-Generationen/cachedIn und explizite REST-Reads sind damit unverändert außerhalb dieser Technik.

## TopLevelKey und Serialisierung über die Modulgrenze

TopLevelKey muss von sealed interface auf interface wechseln: konkrete Implementierungen liegen künftig in einem anderen Modul/Package. Die Schnittstelle behält NavKey, icon: ImageVector und @get:StringRes labelRes: Int. Shared enthält keine konkreten App-Icons, Texte oder R-Werte. Die Resource-ID ist nur der technische Vertrag; die Anwendung liefert den tatsächlichen Wert.

Der Bibliotheksvertrag wurde direkt in den lokal vorhandenen Quellen geprüft:

| Artefakt | Quellpfad im Sources-JAR | Gesicherte Aussage |
|---|---|---|
| navigation3-runtime-android 1.2.2 | androidMain/androidx/navigation3/runtime/RememberNavBackStack.android.kt, ab Zeile 30 | Android-Overload nutzt den NavBackStackSerializer mit NavKeySerializer; offene konkrete NavKey-Implementierungen werden unterstützt |
| navigation3-runtime-android 1.2.2 | androidMain/androidx/navigation3/runtime/serialization/NavKeySerializer.android.kt, Zeilen 75–94 | konkreter Klassenname und generierter Laufzeitserializer, ohne manuelle Subtypregistrierung |
| runtime-saveable-android 1.13.0 | commonMain/androidx/compose/runtime/saveable/RememberSerializable.kt, Zeilen 248–256 | expliziter stateSerializer wird in einen Saved-State-Saver eingebunden |
| navigation3-ui-android 1.2.2 | commonMain/androidx/navigation3/scene/NavigationEventHandler.kt, Zeile 46; ui/NavDisplay.kt, Zeile 551 | Back nur bei vorhandener Vorgängerszene; onBackCompleted ist die Callback-Grenze |

Artefakte liegen unter `~/.gradle/caches/modules-2/files-2.1/`. Verwendete Versionen stammen aus [libs.versions.toml](../../gradle/libs.versions.toml); es wurden keine Bibliotheken aktualisiert oder nachgeladen.

Folgerung für Android: rememberNavBackStack bleibt ohne zusätzliche App-Registrierung nutzbar. TopLevelKeyStateSerializer wird von einem globalen object zu einer an die übergebene Konfiguration gebundenen internal Klasse. Er delegiert weiterhin ausdrücklich an NavKeySerializer<NavKey>. Er serialisiert nicht mit einem allgemeinen polymorphen Standardserializer des offenen TopLevelKey-Interfaces. Ein solches allgemeines Verfahren könnte eine SerializersModule-Konfiguration benötigen und ist hier nicht vorgesehen.

Die Library verwendet intern Reflection; Shared implementiert selbst keine Reflection. Konkrete App-Key-Klassen und ihre @Serializable-Serializer bleiben im Anwendungs-APK. Ihre Klassennamen ändern sich nicht. icon/labelRes bleiben Getter ohne serialisierte Backing Fields. Es werden weder numerische Indizes noch UI-Metadaten gespeichert.

Readable, aber nicht konfigurierte TopLevelKeys oder Detail-Keys fallen auf die erste konfigurierte Wurzel zurück. Beschädigte Daten bzw. nicht auffindbare Klassen bleiben Deserialisierungsfehler; kein pauschales Catch/Fallback. Stack-Restoration validiert nicht nachträglich beliebige Geschäftsobjekte. Alle Backstacks behalten die bisherigen Key-Payloads einschließlich entryId.

Durch Quellcode abgesichert ist das Serializer-Verfahren, nicht bereits die neue Verdrahtung. AP 7b muss echte modulübergreifende Saveable-State-Restoration mit App-Keys nachweisen. Außerdem Wire-Format-Kompatibilität bestehender Key-Payloads testen. Ein vollständiger Process Death, die Übernahme beliebiger alter Compose-Slot-IDs über App-Updates, persistierte ViewModels oder Wiederherstellung aller Paging-Seiten werden nicht zugesichert. Das Android-Verfahren ist kein neuer plattformunabhängiger Serializer.

## Shared-Abhängigkeiten: minimaler Gradle-Entwurf

Shared hat Navigation 3 Runtime/UI und Lifecycle ViewModel Navigation 3 bereits als implementation. Der Convention-Plugin liefert Compose, Animation, Material 3, UI/Graphics, Lifecycle, Coroutines, UI-Test-Manifest und Android-Test-Infrastruktur. Serialization-Plugin, JSON und Activity Compose sind ebenfalls vorhanden.

| Abhängigkeit | Aktueller Stand | Zukünftige Sichtbarkeit / Maßnahme |
|---|---|---|
| navigation3-runtime 1.2.2 | implementation in Shared | api: NavKey/NavEntry in öffentlichen Signaturen |
| navigation3-ui 1.2.2 | implementation in Shared | unverändert; NavDisplay ist internes Implementierungsdetail der Wrapper |
| lifecycle-viewmodel-navigation3 2.11.1 | implementation in Shared | unverändert; Decorator ist kein öffentlicher Parametertyp |
| Compose UI / Modifier / ImageVector | Convention implementation | api(UI); UI exportiert Graphics bereits transitiv |
| Compose Animation / ContentTransform | Convention implementation | api(Animation), da NavigationAnimations öffentliche Transitionstypen liefert |
| Compose Runtime / MutableState / Composable | vorhanden | bereits über die api-Abhängigkeiten erreichbar |
| runtime-saveable / rememberSerializable / Decorators | vorhanden | Nav Runtime exportiert Runtime-Saveable; kein neuer Katalogeintrag |
| Material 3 | Convention implementation | unverändert; öffentliche Shared-Signaturen enthalten keinen Material-3-Typ |
| Activity Compose 1.13.0 | implementation in Shared | unverändert wegen LocalActivity; kein Activity-Typ in öffentlicher Signatur |
| Kotlin Serialization JSON 1.11.0 | implementation + Plugin vorhanden | unverändert; KSerializer-Implementierung bleibt internal |
| UI JUnit4 für Robolectric | bisher nur androidTest über Convention | testImplementation vorhandener Alias für RememberNavKey-/BottomNavigation-Tests |
| Compose BOM 2026.11.01 | Convention implementation platform | zusätzlich api platform für exportierte Compose-Typen |

Die api-Transitivität wurde in den lokal vorhandenen Gradle-Modulmetadaten geprüft: navigation3-runtime-android androidApiElements exportiert Runtime, Runtime-Saveable und Serialization-Core; ui-android androidApiElements exportiert unter anderem UI-Graphics. Keine neue Bibliothek oder Version nötig.

**Gradle-Entwurf, noch nicht umgesetzt:** In Shared/build.gradle.kts ausschließlich Runtime von implementation auf api umstellen und die folgenden api-/Test-Zeilen ergänzen. Keine Änderung der Convention-Plugins erforderlich; identische vorhandene implementation-Dependencies werden dadurch nicht zu einer zweiten Bibliotheksversion.

```kotlin
dependencies {
   api(platform(libs.androidx.compose.bom))
   api(libs.androidx.navigation3.runtime)
   api(libs.androidx.ui)
   api(libs.androidx.animation)

   // Already present; keep these implementation details.
   implementation(libs.androidx.navigation3.ui)
   implementation(libs.androidx.lifecycle.viewmodel.navigation3)

   // Add when centralizing the existing Robolectric Compose tests.
   testImplementation(libs.androidx.ui.test.junit4)
}
```

Der Block ist der relevante endgültige Ausschnitt, nicht ein Ersatz für die übrigen Shared-Abhängigkeiten. Anwendungen behalten zunächst ihre benötigten eigenen Compose-/Serialization-Abhängigkeiten. Navigation3-Runtime wird dort wegen eigener Keys/EntryProvider direkt verwendet; kein pauschales Entfernen aller App-Dependencies. Das Koin-AppTiming-Binding bleibt für die Host-Auflösung erhalten.

Shared-Testinfrastruktur ist vorhanden: AndroidJUnitRunner, Compose, JUnit, Robolectric, Ressourcen für Unit-Tests, Coroutine-Testdispatcher, Turbine, instrumentiertes Compose-JUnit4 und Debug-Test-Manifest. Shared besitzt aktuell keine instrumentierten Testklassen. AP 7b legt die entsprechenden Klassen an; keine eigene Test-Application- oder Framework-Schicht erforderlich.

## Risiken und gezielte Nachweise in AP 7b

1. Offene TopLevelKey-Schnittstelle plus App-Key-Serializer über Modulgrenze: tatsächliche Android-Restoration in Anwendungen beibehalten, nicht nur Shared-FakeKeys testen.
2. App-Tests verwenden teilweise bisher modulinterne Konstruktoren/Setter oder BackStackOperations. Nach der Migration dürfen sie diese nicht mehr importieren. App-Harnesses auf die öffentlichen remember-Factories und Navigatoren umstellen, technische Mutationstests nach Shared.
3. Konfiguration darf weder leer/dupliziert sein noch nachträglich umgeordnet werden. Factory-Guards, stabile State-Identität, reaktive Views und Auswahlfallback deterministisch absichern.
4. Alle Stacks müssen dauerhaft dekoriert bleiben. ViewModel-/Saveable-/Scroll-/Pop-Disposal-Assertions aus zwei und drei Bereichen zusammenführen.
5. Root-Exit und Back-Handler-Priorität gegenüber fachlichem Closing auf echtem Android prüfen. Der Navigator darf Cancel-/Image-/Busy-Guards nicht umgehen.
6. R8/Umbenennung von reflektiv geladenen App-Keys bleibt bei einem späteren minifizierten Release relevant. Der aktuelle Application-Convention-Plugin hat isMinifyEnabled=false, Shared/consumer-rules.keep enthält nur einen Hinweis. Keine neue Keep-Strategie oder Release-Zusage in AP 7a.
7. Globale Entwürfe dürfen die beiden Root-PopReason-Regeln nicht angleichen. Unbekannte selectTab-Keys bleiben ein bestehender Aufrufvertragsfehler, kein neues Reparaturziel.
8. Die vorhandene Visit-Identität schützt regulär neu erzeugte Besuche. Absichtliches Wiederverwenden desselben vollständigen Entry-Keys für mehrere angezeigte Einträge wird nicht durch eine neue technische ID-Schicht „repariert“.
9. Verschieben/Umbenennen kann Saveable-Kompositionsorte verändern. AP 7b prüft Restoration der tatsächlich ausgelagerten Factories; keine Aussage über beliebige gespeicherte Hierarchien früherer App-Versionen.

## Empfehlung

AP 7b.1 freigeben mit der im [Migrationsplan](SharedNavigationMigrationPlan.md) beschriebenen Sichtbarkeits-/Übergangsregel: Animationen und PopReason können sofort zentral verwendet werden. BackStackOperations bleibt als Shared-interner Helfer; die noch lokalen Navigatoren behalten ihre identischen lokalen Helfer nur bis AP 7b.2 bzw. AP 7b.3. Kein öffentliches Mutable-Stack-API allein für die Zwischenphase.

Architektur und Funktionsumfang bleiben bestehen. Die notwendige Parametrisierung ersetzt App-Abhängigkeiten, nicht die existierende Navigationstechnik. Die abschließende Abnahme bleibt an die vollständigen Modul- und Integrationstests von AP 7b gebunden.

## Git-Abschlusskontrolle AP 7a (historischer Ausgang)

Die Ausgangsdateien wurden vor den Dokumentationsänderungen per SHA-256 erfasst. Der Vergleich der bestehenden versionierten Dateien ergibt Änderungen ausschließlich an:

- TeachingMaterials/03_Navigation3/README.md
- TeachingMaterials/SourceIndex.md

Neu sind ausschließlich die vier vereinbarten SharedNavigation-Markdown-Dateien im selben Themenverzeichnis. Alle produktiven Dateien, Tests, Gradle-Dateien, AGENTS.md und die übrigen bestehenden Lehrmaterialien bleiben bytegenau auf dem Ausgangsstand. HEAD bleibt c458552e; kein Branchwechsel, Commit, Merge oder Push.

Die Abschlussprüfung umfasst git status, git diff --stat, git diff --check, git log -1 --oneline und die unversionierten Dokumentationsdateien. Relative Quellenlinks, Codeblock-Paare, 13 vollständige Shared-Quellcodeentwürfe, fünf vollständige AppNavigation-Entwürfe und elf Mermaid-Blöcke wurden statisch geprüft. Dies ist eine Dokumentations-/Scope-Prüfung, kein Kotlin-Compile-, Build-, Instrumentierungs- oder Unit-Testlauf.

## Umsetzungsstand AP 7b.1 (historischer Schritt)

NavigationAnimations, PopReason und der internal-BackStackOperations-Helfer sind jetzt in Shared implementiert. Die fünf Anwendungen verwenden die Shared-Animationen und PopReason. Ihre identischen lokalen BackStackOperations-Helfer bleiben samt Tests nur bis AP 7b.2 bzw. AP 7b.3 bestehen. Die Single-/Multiple-State-, Navigator-, Display- und Serializer-Entwürfe sind weiterhin nicht implementiert.

Die AP-7a-Bytevergleichsmatrix und Abschlussangaben beschreiben den historischen Ausgang c458552e, nicht eine weiterhin vorhandene lokale Animations-/PopReason-Kopie. Aktuelle Source-Links dieser beiden Typen zeigen auf Shared. Gemeinsame Quellen werden nun produktiv in CodeExamples dokumentiert; übrige Quellcodeblöcke bleiben ausdrücklich Entwürfe.

[Implementierung, Übergangsliste, Messbilanz und tatsächliche Prüfungen](SharedNavigationValidation7b1.md). Bestehende AP-7a-Inhalte wurden erhalten und nur dort aktualisiert, wo aktuelle Pfade oder Quell-Prüfsummen betroffen sind.

## Umsetzungsstand AP 7b.2 (historischer Schritt)

SingleNavigationState, SingleNavigator und SingleNavDisplay sind in Shared implementiert. A5_01 und A5_10 enthalten lokal nur NavigationKeys.kt und comp/AppNavigation.kt. Die lokale Single-Technik und beide lokalen BackStackOperations-Kopien sind entfernt; drei Multiple-Kopien bleiben bis AP 7b.3.

StartKey und Animationsdauer sind explizite App-Konfiguration. Der State-Konstruktor, der mutable Backstack und der PopReason-Setter bleiben internal. App-Harnesses verwenden die öffentliche remember-Factory und SingleNavigator; für wertgleiche restaurierte Keys sind keine internen Mutationen erforderlich.

Technische State-/Navigator-/Display-/Restoration-Tests liegen in Shared. App-Restoration mit echten PeopleKey/PersonKey bleibt in beiden Anwendungen, ebenso fachliche Effects, Save/Cancel, Snackbar, Geometrie, Gesten und REST-Aktivierung. Es waren keine zusätzlichen Gradle-Abhängigkeiten erforderlich: Die vorhandene Shared-Testinfrastruktur genügt. Shared wird über den bestehenden App-Build mit :Shared:-Tasks geprüft, da Shared kein unabhängiges settings.gradle.kts besitzt.

[Implementierte vollständige Quellen und Tests](SharedNavigationCodeExamples.md), [aktuelle Prüfungen, Testzuordnung und Bilanz](SharedNavigationValidation7b2.md). Die AP-7a-Bytevergleichsmatrix beschreibt weiterhin den historischen Ausgang; aktuelle Hyperlinks führen zu den zentralisierten Nachfolgern.

## Umsetzungsstand AP 7b.3

Die sieben Multiple-Komponenten sind nach dem freigegebenen Entwurf implementiert. In A5_02, A5_11 und A5_12 verbleiben nur NavigationKeys.kt und comp/AppNavigation.kt. Die letzten drei lokalen BackStackOperations-Kopien sind entfernt, der zentrale Helfer bleibt internal. Es existieren jetzt 13 technische Shared-Dateien und keine lokalen technischen Kopien in den fünf migrierten Referenzanwendungen. A5_13 folgt erst in AP 6f.4.

Die Anwendung liefert statische geordnete TopLevelKeys und Animationsdauer. Offener TopLevelKey und expliziter NavKeySerializer-Wrapper werden gemeinsam eingesetzt. Es war nur der vorhandene Compose-UI-JUnit4-Alias als testImplementation in Shared zu ergänzen; keine Versionen oder Convention-Plugins ändern sich. Alle acht vorgesehenen technischen Multiple-Testsuiten sind zentral vorhanden; echte App-Key-Restoration bleibt in jeder der drei Anwendungen und wird instrumentiert ausgeführt.

[Implementierte vollständige Quellen und Tests](SharedNavigationCodeExamples.md), [aktuelle Prüfläufe, Befunde und Bilanz](SharedNavigationValidation7b3.md). Die AP-7a-Bytevergleichsmatrix bleibt ein historischer Ausgangsbeleg; Links auf entfernte lokale Dateien führen zu ihren aktuellen Nachfolgern. Die spätere Konsolidierung bleibt AP 7b.4/AP 9.

## Didaktik und Folientexte: zentrale Technik, lokale Fachlichkeit

### Folie 1 – Eine Technik, drei Persistenzvarianten

Room, Retrofit und Paging verwenden denselben MultiNavigator. Die Technik kennt weder Datenquelle noch fachliche ViewModels. A5_02, A5_11 und A5_12 konfigurieren ihre konkreten Keys und EntryProvider lokal.

### Folie 2 – Owner und Visit erfüllen verschiedene Aufgaben

Der Owner bezeichnet die Historie, die entryId den konkreten Besuch. Eine Car-Destination kann im People-Stack liegen. Nur der aktuell ausgewählte Owner und dessen oberster wertgleicher Visit dürfen navigieren.

### Folie 3 – Alle Historien behalten ihre Decorators

Jeder Backstack erhält eigene SaveableStateHolder- und ViewModelStore-Decorators, auch wenn er gerade unsichtbar ist. Pop beendet einen Besuch; Tabwechsel beendet ihn nicht. Ein neuer Visit erhält einen neuen Store.

### Folie 4 – Typisierte Auswahl über Modulgrenzen

Shared speichert konkrete NavKeys über den bestehenden Android-NavKeySerializer. Die Keys und generierten Serializer bleiben im App-Modul. Keine numerischen Tab-Indizes und keine eigene Registry. Tests mit Shared-TestKeys ersetzen keine Tests mit echten App-Keys.

### Folie 5 – Navigation aktualisiert keine Datenquelle

Room invalidiert fachliche Abfragen, REST-Adapter veranlassen One-Shot Reads, Paging hält seine Generation im ViewModel. Navigation bewahrt Entries und Stores. Sie erzeugt keinen Pager und startet keinen fachlichen Read.
