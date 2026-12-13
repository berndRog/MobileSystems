# Shared Navigation: Migrations- und Prüfplan AP 7b

**AP 7b.3: gemeinsame Helfer sowie Single- und Multiple-Variante sind implementiert. Aktuelle Modulprüfungen und offene Befunde stehen in SharedNavigationValidation7b3.md.**

Basis: c458552e, develop/navigation3. AP 6f.2b.1 ist committed, der Ausgangsarbeitsbaum war clean. Dieser Plan verschiebt keine Dateien und führt keine Tests aus.

## Umfang und Reihenfolge

Die vier Arbeitspakete sind sinnvoll. Eine konkrete Modulgrenzenabhängigkeit erfordert eine befristete Ausnahme bei den internen Backstack-Helfern. Keine neue öffentliche Test-API und keine temporäre generische Navigationsabstraktion einführen.

### AP 7b.1 – Gemeinsame Komponenten

1. Shared-Package ui/navigation anlegen. NavigationAnimations und PopReason mit Package-Anpassung übernehmen. Bestehende Animationen unverändert lassen.
2. Gemeinsamen BackStackOperations-Helfer als internal in Shared anlegen, technische Tests mit serialisierbaren FakeKeys zentralisieren.
3. Runtime als api sowie Compose-UI/Animation und BOM als api gemäß Design exportieren. Vorhandene Bibliotheksversionen beibehalten; kein Convention-Plugin-Umbau.
4. In allen fünf Anwendungen NavigationAnimations und PopReason lokal entfernen und alle produktiven/testseitigen Imports anpassen. AppTiming bleibt app-lokal; lokale Displays verwenden vorläufig noch ihre bestehende Injection.
5. Die fünf bestehenden BackStackOperations.kt bleiben vorübergehend lokal, weil lokale Navigatoren keine Shared-internal-Funktionen sehen. Diese Kopien werden bei AP 7b.2 bzw. AP 7b.3 vollständig entfernt. Kein Public-Mutable-Stack-Helfer allein für diese Zwischenphase.
6. Gemeinsamen BackStackOperationsTest nach Shared übernehmen: Union der bestehenden Root-, Besuchs-, Wiederherstellungs- und Logging-Assertions, keine app-spezifischen Models.
7. Shared sowie die fünf Anwendungen aufbauen und passende Unit-Tests ausführen. Direkte Helper-Tests der Übergangskopien erst bei ihrer Variantenmigration entfernen.
8. Bereits jetzt betroffene READMEs, aktuelle Codekopien, Diagramme, Referenzen und Prüfsummen aktualisieren. AP 7b.4 ist Konsolidierung, kein Aufschub der laufenden Dokumentationspflege.

Abnahme: gemeinsame Transitionen/PopReason bereits aus Shared, zentrale Helper-Tests vorhanden, Übergangsliste der fünf lokalen Helper explizit dokumentiert. Keine Aussage, dass zu diesem Zeitpunkt sämtliche Helper-Kopien schon entfernt seien.

### AP 7b.2 – Single-Backstack-Variante

1. SingleNavigationState, SingleNavigator und SingleNavDisplay nach dem vollständigen Entwurf implementieren. startKey und animationDuration explizit; interne Mutationsgrenze erhalten.
2. Technische State-/Navigator-/Display-/Restoration-Tests mit Shared-TestKeys übertragen.
3. A5_01 und A5_10 zusammenhängend migrieren: AppNavigation neue Imports/Factory/Display/Dauer, technische Dateien und jeweilige BackStackOperations-Kopie entfernen. NavigationKeys bleiben app-lokal.
4. Koin-Auflösung von AppTiming aus dem Display in AppNavigation verschieben. Keine fachlichen ViewModels oder Adapter-Schnittstellen umbauen.
5. App-Test-Harnesses auf die öffentliche Factory und SingleNavigator umstellen. Kein Zugriff mehr auf interne Shared-Konstruktoren, Mutable Stacks, PopReason-Setter oder BackStackOperations.
6. In beiden Anwendungen einen tatsächlichen Restoration-Test mit ihren PeopleKey/PersonKey-Implementierungen behalten. Fachliche Navigation, Snackbar, IME/FAB, Save/Cancel und A5_10-One-Shot-Read-Aktivierung prüfen.
7. Vollständige Modulprüfungen für Shared, A5_01 und A5_10 durchführen; Dokumentation aktualisieren.

Technisch müssen Shared-Variante, AppNavigation-Imports und Harness-Anpassungen je Anwendung gemeinsam wirksam werden. Ein alter lokaler State kann nicht an ein neues Shared-Display übergeben werden.

### AP 7b.3 – Multiple-Backstack-Variante

1. MultiNavigationState, MultiNavigator, MultiNavDisplay, NavigationEntries, RememberNavKey, TopLevelKey und AppBottomNavigation implementieren.
2. Offenen TopLevelKey-Vertrag und expliziten NavKeySerializer-Wrapper gemeinsam einführen. Keine Zwischenphase mit allgemeiner polymorpher TopLevelKey-Serialisierung.
3. Vorhandenen UI-JUnit4-Alias als testImplementation in Shared ergänzen, sobald die Robolectric-Compose-Tests übernommen werden.
4. A5_02 als Drei-Owner-Referenz und A5_11 als Zwei-Owner-Referenz migrieren, anschließend A5_12. Für jede Anwendung State/Display/Serializer/Key-Import/AppNavigation und BottomNavigation-Aufrufe zusammenhängend umstellen.
5. App-NavigationKeys behalten alle konkreten Namen, Resource-Getter, Reihenfolge und Visit-IDs; lediglich TopLevelKey neu importieren. AppNavigation erhält topLevelKeys und explizite Dauer.
6. Listenadapter benötigen ausschließlich neue Shared-Imports und topLevelKeys als Argument für AppBottomNavigation. Keine Detail-BottomNavigation, kein Scaffold-Refactoring.
7. Alle lokalen technischen Navigationsdateien und die letzten drei BackStackOperations-Kopien entfernen. In ui/navigation bleiben NavigationKeys.kt und comp/AppNavigation.kt.
8. Technische Tests zentralisieren, während app-spezifische Pfade, Labels/Icons und Modulgrenzen-Restoration lokal bleiben.
9. Insbesondere A5_12-Paging-Requestzähler, geladene Seiten, Query-Generation, Cache und Scrollposition unverändert nachweisen. Keine zweite Collection/kein neuer Pager.
10. Vollständige Modulprüfungen für Shared und alle drei migrierten Multiple-Anwendungen durchführen; Materialien synchron aktualisieren.

Die statische Top-Level-Konfiguration ist keine dynamische Tab-Infrastruktur. State und Decorators dürfen nicht erst beim ausgewählten Tab erzeugt werden.

### AP 7b.4 – Konsolidierung und Abnahme

1. Shared und alle fünf Anwendungen mit assembleDebug, testDebugUnitTest und connectedDebugAndroidTest vollständig prüfen. Vorhandene API-/Live-Testvoraussetzungen und AI-Ausschlussregeln beibehalten.
2. Tatsächliche Testausführung von UP-TO-DATE und Cache unterscheiden. Laufdauer, Exit, Fehler, Skips und zuverlässig ermittelbare aktuelle Testzahlen dokumentieren.
3. Fehlende technische Kopien und alte Imports per Dateiinventar prüfen; nur die 13 zentralen technischen Dateien und je zwei lokale Integrationsdateien verbleiben.
4. Technische Assertions vollständig konsolidieren; app-spezifische Tests und Modulgrenzen-Restoration nicht durch FakeKeys ersetzen.
5. Alle betroffenen READMEs, AGENTS.md, SourceIndex, aktuelle Codebeispiele, Diagramme, Quellenreferenzen und Prüfsummen auf den tatsächlich getesteten Stand aktualisieren.
6. AP-7a-Entwürfe abschnittsweise durch implementierte Referenzen ersetzen; nicht dauerhaft widersprüchliche Draft-/Referenzvarianten pflegen. Die Git-Historie bewahrt den Entwurfsstand.
7. Gemessene Endbilanz gegen die untenstehende Prognose erstellen. Test-Fixtures, Lehrmaterialien und produktive Technik getrennt zählen.
8. Vollständige Git-Abschlusskontrolle und Scope-Prüfung. Commit-/Merge-/Push-Freigaben werden separat erteilt.

AP 6f.4 migriert A5_13 erst später direkt auf die geprüfte Shared-Multiple-Variante. Eine weitere lokale Kopie der Referenztechnik in A5_13 entfällt. Seine REST-/Bild-/Scaffold-Arbeitspakete werden nicht in die Shared-Auslagerung vermischt.

## Testzuordnung aus AP 7a mit aktualisierten Nachfolger-Verweisen

Die folgenden Pfade wurden tatsächlich inventarisiert. S = Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation, A = Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation. Die Common- und Single-Testorte sind inzwischen implementiert; Multiple-Testorte bleiben zukünftig. Links auf entfernte lokale Tests führen zu ihren aktuellen zentralen Nachfolgern; die Prüfziele der historischen Zuordnung bleiben erhalten.

| Bestehender Test | Zukünftiger Ort | Zukünftiger Name | Anpassung erforderlich |
|---|---|---|---|
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperationsTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperationsTest.kt) | S/BackStackOperationsTest.kt | BackStackOperationsTest | Union aller Root-/Visit-/Logging-Assertions; technische FakeKeys. Lokale Übergangskopie bis Variantenmigration. |
| [A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/navigation/NavigationEffectTest.kt](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/navigation/NavigationEffectTest.kt) | Anwendung, bisheriger Testzweck bleibt | NavigationEffectTest | Nur Shared-Imports/öffentliche Factories und Display-Dauer anpassen; fachliche Assertions nicht zentralisieren. |
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationStateTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationStateTest.kt) | S/single/SingleNavigationStateTest.kt | SingleNavigationStateTest | Neue Namen/Imports und explizite Konfiguration; internal-Konstruktorzugriffe bleiben innerhalb Shared-Testmodul. |
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigatorTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigatorTest.kt) | S/single/SingleNavigatorTest.kt | SingleNavigatorTest | Neue Namen/Imports und explizite Konfiguration; internal-Konstruktorzugriffe bleiben innerhalb Shared-Testmodul. |
| [A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/navigation/PersonBackEffectTest.kt](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/navigation/PersonBackEffectTest.kt) | Anwendung, bisheriger Testzweck bleibt | PersonBackEffectTest | Nur Shared-Imports/öffentliche Factories und Display-Dauer anpassen; fachliche Assertions nicht zentralisieren. |
| [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplayTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplayTest.kt) | A/single/SingleNavDisplayTest.kt | SingleNavDisplayTest | FakeKeys statt Person; animationDuration explizit; Koin-AppTiming-Testmodul entfernen. Alle Store-/Saveable-/Scroll-/Pop-Assertions erhalten. |
| [A5_01_PeopleRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/AppNavigationTest.kt](../../A5_01_PeopleRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/AppNavigationTest.kt) | Anwendung, bisheriger Testzweck bleibt | AppNavigationTest | Produktive Shared-Factories/Displays statt interner Konstruktoren. Snackbar/IME/FAB/Effects, Business-Pfade und ggf. echte Paging-Requestzähler vollständig lokal erhalten. |
| [A5_01_PeopleRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt](../../A5_01_PeopleRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt) | A/single/SingleNavigationRestorationTest.kt + App/androidTest | SingleNavigationRestorationTest + SharedSingleNavigationRestorationIntegrationTest | Technische Fälle mit FakeKeys zentralisieren; PeopleKey/PersonKey-Restoration im App-Modul behalten, nur öffentliche Factory verwenden. |
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperationsTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperationsTest.kt) | S/BackStackOperationsTest.kt | BackStackOperationsTest | Union aller Root-/Visit-/Logging-Assertions; technische FakeKeys. Lokale Übergangskopie bis Variantenmigration. |
| [A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/ui/navigation/NavigationEffectTest.kt](../../A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/ui/navigation/NavigationEffectTest.kt) | Anwendung, bisheriger Testzweck bleibt | NavigationEffectTest | Nur Shared-Imports/öffentliche Factories und Display-Dauer anpassen; fachliche Assertions nicht zentralisieren. |
| [A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/ui/navigation/NavigationKeysTest.kt](../../A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/ui/navigation/NavigationKeysTest.kt) | Anwendung, bisheriger Testzweck bleibt | NavigationKeysTest | Konkrete Serializer, Geschäftsparameter, Icons/Labels und Visit-Identität bleiben lokal. Technische Konstruktor-/Factory-Annahmen auf Shared-Tests bzw. App-Restoration abbilden. |
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationStateTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationStateTest.kt) | S/single/SingleNavigationStateTest.kt | SingleNavigationStateTest | Neue Namen/Imports und explizite Konfiguration; internal-Konstruktorzugriffe bleiben innerhalb Shared-Testmodul. |
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigatorTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigatorTest.kt) | S/single/SingleNavigatorTest.kt | SingleNavigatorTest | Neue Namen/Imports und explizite Konfiguration; internal-Konstruktorzugriffe bleiben innerhalb Shared-Testmodul. |
| [A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/ui/navigation/PersonBackEffectTest.kt](../../A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/ui/navigation/PersonBackEffectTest.kt) | Anwendung, bisheriger Testzweck bleibt | PersonBackEffectTest | Nur Shared-Imports/öffentliche Factories und Display-Dauer anpassen; fachliche Assertions nicht zentralisieren. |
| [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplayTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplayTest.kt) | A/single/SingleNavDisplayTest.kt | SingleNavDisplayTest | FakeKeys statt Person; animationDuration explizit; Koin-AppTiming-Testmodul entfernen. Alle Store-/Saveable-/Scroll-/Pop-Assertions erhalten. |
| [A5_10_PeopleRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/AppNavigationTest.kt](../../A5_10_PeopleRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/AppNavigationTest.kt) | Anwendung, bisheriger Testzweck bleibt | AppNavigationTest | Produktive Shared-Factories/Displays statt interner Konstruktoren. Snackbar/IME/FAB/Effects, Business-Pfade und ggf. echte Paging-Requestzähler vollständig lokal erhalten. |
| [A5_10_PeopleRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt](../../A5_10_PeopleRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt) | A/single/SingleNavigationRestorationTest.kt + App/androidTest | SingleNavigationRestorationTest + SharedSingleNavigationRestorationIntegrationTest | Technische Fälle mit FakeKeys zentralisieren; PeopleKey/PersonKey-Restoration im App-Modul behalten, nur öffentliche Factory verwenden. |
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperationsTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperationsTest.kt) | S/BackStackOperationsTest.kt | BackStackOperationsTest | Union aller Root-/Visit-/Logging-Assertions; technische FakeKeys. Lokale Übergangskopie bis Variantenmigration. |
| [A5_02_UsedCarsRoom3/src/test/java/de/rogallab/mobile/ui/navigation/NavigationKeysTest.kt](../../A5_02_UsedCarsRoom3/src/test/java/de/rogallab/mobile/ui/navigation/NavigationKeysTest.kt) | Anwendung, bisheriger Testzweck bleibt | NavigationKeysTest | Konkrete Serializer, Geschäftsparameter, Icons/Labels und Visit-Identität bleiben lokal. Technische Konstruktor-/Factory-Annahmen auf Shared-Tests bzw. App-Restoration abbilden. |
| [A5_02_UsedCarsRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationPathsTest.kt](../../A5_02_UsedCarsRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationPathsTest.kt) | A5_02/src/androidTest, public Factory-Harness | NavigationPathsTest | Interne State-Konstruktion durch Compose-Factory ersetzen; alle Create/Edit/Save/Cancel/Person→Car-/Owner-Assertions bleiben app-spezifisch. |
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationStateTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationStateTest.kt) | S/multiple/MultiNavigationStateTest.kt | MultiNavigationStateTest | Neue Namen/Imports und explizite Konfiguration; internal-Konstruktorzugriffe bleiben innerhalb Shared-Testmodul. |
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigatorTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigatorTest.kt) | S/multiple/MultiNavigatorTest.kt | MultiNavigatorTest | Neue Namen/Imports und explizite Konfiguration; internal-Konstruktorzugriffe bleiben innerhalb Shared-Testmodul. |
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/TopLevelKeyTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/TopLevelKeyTest.kt) | S/multiple/TopLevelKeyTest.kt + App/test | TopLevelKeyTest + bestehender NavigationKeysTest | Generischen Vertrag/Start-Key zentral prüfen; konkrete Mindestanzahl, Label-/Icon-/Reihenfolgenassertions im App-NavigationKeysTest erhalten. |
| [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigationTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigationTest.kt) | S/multiple/AppBottomNavigationTest.kt | AppBottomNavigationTest | Geordnete FakeKeys explizit; Auswahl/Reihenfolge/ein Icon/Callback/Re-Select aus allen Varianten erhalten. App-Resourcewerte bleiben App-Key-Tests. |
| [A5_02_UsedCarsRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/AppNavigationLayoutTest.kt](../../A5_02_UsedCarsRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/AppNavigationLayoutTest.kt) | Anwendung, bisheriger Testzweck bleibt | AppNavigationLayoutTest | Produktive Shared-Factories/Displays statt interner Konstruktoren. Snackbar/IME/FAB/Effects, Business-Pfade und ggf. echte Paging-Requestzähler vollständig lokal erhalten. |
| [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntriesTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntriesTest.kt) | A/multiple/NavigationEntriesTest.kt | NavigationEntriesTest | Assertions aus Zwei- und Drei-Owner-Tests vereinigen; konkrete Article/Car/Person-Keys durch TestVisit ersetzen. Stores/Saveable/Scroll/Dispose vollständig erhalten. |
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKeyTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKeyTest.kt) | S/multiple/RememberNavKeyTest.kt + A/multiple/MultiNavigationRestorationTest.kt + App/androidTest | RememberNavKeyTest + MultiNavigationRestorationTest + SharedMultiNavigationRestorationIntegrationTest | Serializer-Wrapper mit Konfiguration instanziieren; technische Roundtrips/Fallback zentral, echte App-Keys/Owner und Historien-Restoration lokal behalten. |
| [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigationTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigationTest.kt) | S/multiple/AppBottomNavigationTest.kt | AppBottomNavigationTest | Geordnete FakeKeys explizit; Auswahl/Reihenfolge/ein Icon/Callback/Re-Select aus allen Varianten erhalten. App-Resourcewerte bleiben App-Key-Tests. |
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperationsTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperationsTest.kt) | S/BackStackOperationsTest.kt | BackStackOperationsTest | Union aller Root-/Visit-/Logging-Assertions; technische FakeKeys. Lokale Übergangskopie bis Variantenmigration. |
| [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntriesTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntriesTest.kt) | A/multiple/NavigationEntriesTest.kt | NavigationEntriesTest | Assertions aus Zwei- und Drei-Owner-Tests vereinigen; konkrete Article/Car/Person-Keys durch TestVisit ersetzen. Stores/Saveable/Scroll/Dispose vollständig erhalten. |
| [A5_11_NewsApiRetrofit/src/test/java/de/rogallab/mobile/ui/navigation/NavigationKeysTest.kt](../../A5_11_NewsApiRetrofit/src/test/java/de/rogallab/mobile/ui/navigation/NavigationKeysTest.kt) | Anwendung, bisheriger Testzweck bleibt | NavigationKeysTest | Konkrete Serializer, Geschäftsparameter, Icons/Labels und Visit-Identität bleiben lokal. Technische Konstruktor-/Factory-Annahmen auf Shared-Tests bzw. App-Restoration abbilden. |
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationStateTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationStateTest.kt) | S/multiple/MultiNavigationStateTest.kt | MultiNavigationStateTest | Neue Namen/Imports und explizite Konfiguration; internal-Konstruktorzugriffe bleiben innerhalb Shared-Testmodul. |
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigatorTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigatorTest.kt) | S/multiple/MultiNavigatorTest.kt | MultiNavigatorTest | Neue Namen/Imports und explizite Konfiguration; internal-Konstruktorzugriffe bleiben innerhalb Shared-Testmodul. |
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKeyTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKeyTest.kt) | S/multiple/RememberNavKeyTest.kt + A/multiple/MultiNavigationRestorationTest.kt + App/androidTest | RememberNavKeyTest + MultiNavigationRestorationTest + SharedMultiNavigationRestorationIntegrationTest | Serializer-Wrapper mit Konfiguration instanziieren; technische Roundtrips/Fallback zentral, echte App-Keys/Owner und Historien-Restoration lokal behalten. |
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/TopLevelKeyTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/TopLevelKeyTest.kt) | S/multiple/TopLevelKeyTest.kt + App/test | TopLevelKeyTest + bestehender NavigationKeysTest | Generischen Vertrag/Start-Key zentral prüfen; konkrete Mindestanzahl, Label-/Icon-/Reihenfolgenassertions im App-NavigationKeysTest erhalten. |
| [A5_11_NewsApiRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/AppNavigationLayoutTest.kt](../../A5_11_NewsApiRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/AppNavigationLayoutTest.kt) | Anwendung, bisheriger Testzweck bleibt | AppNavigationLayoutTest | Produktive Shared-Factories/Displays statt interner Konstruktoren. Snackbar/IME/FAB/Effects, Business-Pfade und ggf. echte Paging-Requestzähler vollständig lokal erhalten. |
| [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigationTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigationTest.kt) | S/multiple/AppBottomNavigationTest.kt | AppBottomNavigationTest | Geordnete FakeKeys explizit; Auswahl/Reihenfolge/ein Icon/Callback/Re-Select aus allen Varianten erhalten. App-Resourcewerte bleiben App-Key-Tests. |
| [A5_12_NewsApiPagingRetrofit/src/test/java/de/rogallab/mobile/ui/navigation/AppNavigationTest.kt](../../A5_12_NewsApiPagingRetrofit/src/test/java/de/rogallab/mobile/ui/navigation/AppNavigationTest.kt) | Anwendung, bisheriger Testzweck bleibt | AppNavigationTest | Produktive Shared-Factories/Displays statt interner Konstruktoren. Snackbar/IME/FAB/Effects, Business-Pfade und ggf. echte Paging-Requestzähler vollständig lokal erhalten. |
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperationsTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperationsTest.kt) | S/BackStackOperationsTest.kt | BackStackOperationsTest | Union aller Root-/Visit-/Logging-Assertions; technische FakeKeys. Lokale Übergangskopie bis Variantenmigration. |
| [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntriesTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntriesTest.kt) | A/multiple/NavigationEntriesTest.kt | NavigationEntriesTest | Assertions aus Zwei- und Drei-Owner-Tests vereinigen; konkrete Article/Car/Person-Keys durch TestVisit ersetzen. Stores/Saveable/Scroll/Dispose vollständig erhalten. |
| [A5_12_NewsApiPagingRetrofit/src/test/java/de/rogallab/mobile/ui/navigation/NavigationKeysTest.kt](../../A5_12_NewsApiPagingRetrofit/src/test/java/de/rogallab/mobile/ui/navigation/NavigationKeysTest.kt) | Anwendung, bisheriger Testzweck bleibt | NavigationKeysTest | Konkrete Serializer, Geschäftsparameter, Icons/Labels und Visit-Identität bleiben lokal. Technische Konstruktor-/Factory-Annahmen auf Shared-Tests bzw. App-Restoration abbilden. |
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationStateTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationStateTest.kt) | S/multiple/MultiNavigationStateTest.kt | MultiNavigationStateTest | Neue Namen/Imports und explizite Konfiguration; internal-Konstruktorzugriffe bleiben innerhalb Shared-Testmodul. |
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigatorTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigatorTest.kt) | S/multiple/MultiNavigatorTest.kt | MultiNavigatorTest | Neue Namen/Imports und explizite Konfiguration; internal-Konstruktorzugriffe bleiben innerhalb Shared-Testmodul. |
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKeyTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKeyTest.kt) | S/multiple/RememberNavKeyTest.kt + A/multiple/MultiNavigationRestorationTest.kt + App/androidTest | RememberNavKeyTest + MultiNavigationRestorationTest + SharedMultiNavigationRestorationIntegrationTest | Serializer-Wrapper mit Konfiguration instanziieren; technische Roundtrips/Fallback zentral, echte App-Keys/Owner und Historien-Restoration lokal behalten. |
| [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/TopLevelKeyTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/TopLevelKeyTest.kt) | S/multiple/TopLevelKeyTest.kt + App/test | TopLevelKeyTest + bestehender NavigationKeysTest | Generischen Vertrag/Start-Key zentral prüfen; konkrete Mindestanzahl, Label-/Icon-/Reihenfolgenassertions im App-NavigationKeysTest erhalten. |
| [A5_12_NewsApiPagingRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/AppNavigationLayoutTest.kt](../../A5_12_NewsApiPagingRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/AppNavigationLayoutTest.kt) | Anwendung, bisheriger Testzweck bleibt | AppNavigationLayoutTest | Produktive Shared-Factories/Displays statt interner Konstruktoren. Snackbar/IME/FAB/Effects, Business-Pfade und ggf. echte Paging-Requestzähler vollständig lokal erhalten. |

### Zusätzlicher technischer Display-Test

MultiNavDisplayTest ist derzeit keine eigenständige Klasse. Sie wird in Shared/androidTest aus den bestehenden technischen Display-/Back-/Transition-Prüfzielen abgeleitet und um die parametrisierte Host-Anbindung ergänzt. Fachliche Root-Exit-/Predictive-/Layoutfälle verbleiben zusätzlich in den Anwendungen. Das ist keine Löschung dieser App-Prüfziele.

Vorgesehene zentrale Struktur:

```text
src/test/.../ui/navigation/
   BackStackOperationsTest.kt
   single/SingleNavigationStateTest.kt
   single/SingleNavigatorTest.kt
   multiple/MultiNavigationStateTest.kt
   multiple/MultiNavigatorTest.kt
   multiple/RememberNavKeyTest.kt
   multiple/TopLevelKeyTest.kt
   multiple/AppBottomNavigationTest.kt

src/androidTest/.../ui/navigation/
   single/SingleNavDisplayTest.kt
   single/SingleNavigationRestorationTest.kt
   multiple/MultiNavDisplayTest.kt
   multiple/MultiNavigationRestorationTest.kt
   multiple/NavigationEntriesTest.kt
```

13 zentrale technische Testklassen. UI-Restoration und Decorator-Lebensdauer werden auf Android gesichert; bestehende Robolectric-Compose-Tests für Auswahl/BottomNavigation können in Shared weiter als Unit-Tests laufen. Die bisherige Shared-Infrastruktur reicht mit dem zusätzlichen vorhandenen UI-JUnit4-Alias aus.

### Vollständige technische Prüfziele

- State: Root-Initialisierung, stabile State-Identität über Recomposition, unveränderbare und Snapshot-reaktive Views; Multiple zusätzlich Konfigurationskopie, Reihenfolge, leere/duplizierte Konfiguration und abgewiesene dynamische Änderungen.
- Navigator: Push/Pop, SAVE/CANCEL, verdeckte/entfernte/alte Visits, wertgleiche restaurierte Keys, Owner-Schutz, Root-Schutz, Boolean-Rückgaben und Logging.
- System Back: Single-Root lässt PopReason unverändert; Multi-Root setzt weiterhin CANCEL. Multi poppt erst eigenen Stack und kehrt erst an seiner Root zum Start zurück. Re-Select setzt keine Historie zurück.
- RememberNavKey: explizite Android-NavKeySerializer-Roundtrips, nicht numerische Auswahl, lesbarer unzulässiger Root/Detail-Key → erster Root; beschädigte Payloads und fehlende Key-Klassen werfen weiter.
- Restoration: beide/drei Historien, ausgewählter konkreter Key, entryId, Owner, alte/verdeckte Callbacks und PopReason-Transientenz.
- Decorators: überdeckte und inaktive Stores, Saveable State, Scrollposition, neue Instanz bei neuem Visit, Freigabe nach Pop/ausgehender Transition.
- Displays: explizite Dauer, EntryProvider-Aufruf, Back-Callback, Root-Exit-Verhalten im Android-Host, Enter/Pop/Predictive-Transitionen und Abbruch ohne Navigation.
- BottomNavigation: geordnete Liste, ausgewählter Zustand, ein Icon, Labels, einmaliger Callback und Re-Select ohne Historiensprung.
- App-Integration: fachliches Save/Cancel und Busy-/Image-Closing, Person → Car im ursprünglichen Owner, Snackbar/Action-Kontext, IME/FAB/Insets; A5_10 Read/CancelRead-Aktivierung; A5_12 tatsächlicher Pager/PagingSource/Fake-Webservice, Seiten, Scrollposition und Requestzähler.

Keine künstlichen Delays oder pauschalen Timeout-Erhöhungen. Zeitliche Konkurrenz mit Gates, Coroutine-Testdispatchern und vorhandener Compose-Testuhr kontrollieren; Animationsdauer explizit im Test setzen.

### Modulgrenze statt öffentlicher Testzustände

Die App-Harnesses von A5_01/A5_10 verwenden bisher teilweise direkte State-Konstruktion und Mutable Backstacks. Nach der Auslagerung wird der Harness innerhalb setContent über rememberSingleNavigationState erzeugt; spätere Testaktionen verwenden ausschließlich SingleNavigator und die lesende backStack-Ansicht. Analog gilt dies für Multiple-Harnesses.

Ein Shared-Test darf die internal-Konstruktoren als Test-Friend des Shared-Moduls nutzen. Ein App-Test darf das nicht. Weder State-Konstruktoren noch Mutable Stacks oder Serializer werden dafür öffentlich gemacht. AppNavigation erhält keine öffentlichen Testparameter.

In jedem der fünf App-Module bleibt mindestens eine tatsächliche Android-StateRestorationTester-Klasse mit App-Keys bestehen. Der [vollständige Beispieltest](SharedNavigationCodeExamples.md) verwendet A5_11-Keys und die Shared-Factory. A5_02 behält drei Historien inklusive Person→Car; A5_12 prüft seine eigenen News/Articles-Keys; beide Single-Apps ihre Person-Visit-IDs. Shared-FakeKeys prüfen die Technik, diese Tests prüfen zusätzlich das reale Modul-/Serializer-Zusammenspiel.

## Erwartete Vereinfachungsbilanz

Dateien wurden am Ausgangsstand c458552e gezählt. Die nachfolgenden Zahlen sind eine **Prognose des Entwurfs**, keine bereits gemessene Implementierungseinsparung.

### Produktive Navigationstechnik: fünf migrierte Projekte

| Komponente | Bisherige Dateikopien | Zukünftige Shared-Dateien | Einsparung |
|---|---:|---:|---:|
| Gemeinsame Helfer: 3 Dateien × 5 Projekte | 15 | 3 | 12 |
| Single-Technik: 3 Dateien × 2 Projekte | 6 | 3 | 3 |
| Multiple-Technik: 7 Dateien × 3 Projekte | 21 | 7 | 14 |
| Technische Dateien insgesamt | 42 | 13 | 29 |
| Anwendungsspezifische NavigationKeys/AppNavigation | 10 | 0 in Shared; 10 lokal | 0 |

52 aktuelle Navigationsdateien der fünf Anwendungen werden somit voraussichtlich zu 13 Shared-Dateien plus 10 lokalen Integrationsdateien: 23 statt 52, netto 29 weniger. Das ist eine Dateibilanz, keine behauptete Zeilen- oder Laufzeitersparnis. Zusätzliche Konfigurationsparameter und Tests werden getrennt erfasst.

Die befristete AP-7b.1-Zwischenbilanz lautet 35 technische Dateien: 42 − 8 durch Zusammenführen der Animation-/PopReason-Kopien + 1 neue interne Shared-Helperdatei. Nach Single-Migration: 30; nach Multiple-Migration: 13. Die fünf lokalen Helper sind also bewusst nur ein Migrationszwischenstand.

### Technische Tests und app-spezifische Checks

| Kategorie | Aktuelle Testdateien | Ziel Shared | Lokal erhaltene Modulgrenzenklassen | Netto-Dateigewinn |
|---|---:|---:|---:|---:|
| Gemeinsame Helper-Tests | 5 | 1 | 0 | 4 |
| Single-State/Navigator/Display/Restoration | 8 | 4 | 2 | 2 |
| Multiple-State/Navigator/Entries/Remember/TopLevel/BottomNavigation | 18 | 8 | 3 | 7 |
| Technische Kandidaten insgesamt | 31 | 13 | 5 | 13 |

Die fünf lokalen Restoration-Klassen sind keine versehentlich verbliebene technische Duplikation: sie sichern unterschiedliche App-Key-Implementierungen über die Modulgrenze. Konkrete Label-/Icon-Assertions aus TopLevelKeyTest werden in bestehende NavigationKeysTest-Klassen integriert. MultiNavDisplayTest und die getrennte Multi-Restoration-Klasse erklären, warum aus sechs Multiple-Kandidatenkategorien acht zentrale Klassen werden.

Die inventarisierten Navigations-Testdateien umfassen insgesamt 46 Dateien: 31 technische Kandidaten und 15 verbleibende app-spezifische Klassen. Geplanter Endstand: 13 Shared-Technikklassen + 5 App-Modulgrenzenklassen + 15 app-spezifische Klassen = 33 statt 46. TestKey-Fixtures und sonstige Hilfsdateien sind nicht als Testklassen mitgezählt. Es werden keine ausgeführten Testfälle oder Assertion-Einsparungen behauptet; alle relevanten Prüfziele bleiben erhalten.

### Späterer Zustand einschließlich A5_13

Bei einer hypothetischen sechsten lokalen Referenzkopie wären es 3 gemeinsame Dateien × 6, 3 Single-Dateien × 2 und 7 Multiple-Dateien × 4: **52 technische Kopien statt 13**, also 39 vermeidbare technische Kopien. Die zwölf app-spezifischen Dateien bleiben lokal.

Das ist nicht die tatsächliche heutige A5_13-Struktur: dort existieren acht Legacy-Navigationsdateien (NavKeys, ITopLevelNavItem, PopReason, NavigationAnimations, TopLevelNavItems, AppNavigator, AppNavigation und AppNavigationState), keine zwölf Dateien der freigegebenen Referenz. Die fünf heutigen Referenzprojekte haben 52 Dateien, A5_13 weitere 8: tatsächlich 60. Ziel nach AP 6f.4: 13 Shared-Dateien + 12 lokale Dateien = 25. Gegenüber diesem realen Ausgangsinventar wären es **35 Dateien weniger**; zusätzlich wird die Herstellung von vier nur vorübergehenden lokalen Referenzdateien in A5_13 vermieden.

A5_13 benötigt keine weitere Shared-Variante und keine zusätzliche technische Shared-Testklasse. Hinzu kommt seine eigene Modulgrenzen-Restoration-Prüfung: dann sechs App-Modulgrenzenklassen neben denselben 13 technischen Shared-Klassen. Eine Zahl zu entfernender Legacy-A5_13-Testdateien wird ohne die spätere konkrete Migration nicht erfunden.

## Dokumentations- und Abnahmeregel

Nach jeder Migration Codebeispiele, Imports, Pfade, Diagramme und Prüfsummen gegen die tatsächlich implementierte Version aktualisieren. Aktuelle Quellenverweise dürfen erst nach erfolgter Verschiebung auf existierende Shared-Dateien zeigen. Die AP-7a-Dateien sind bis dahin ausschließlich Entwürfe; aktuelle AP-6-Referenzen bleiben gültig.

Für AP 7b.1 wird die Freigabe empfohlen. Bindende Abhängigkeiten: BackStackOperations wegen internal-Sichtbarkeit nicht voreilig aus Anwendungen entfernen; offene TopLevelKey-Schnittstelle, konfigurierter Serializer, Factory und App-Keys gemeinsam in AP 7b.3 verdrahten. Die Funktionsabnahme erfolgt erst nach tatsächlichen Build-/Testläufen.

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
