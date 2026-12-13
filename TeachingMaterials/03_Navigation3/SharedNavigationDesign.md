# Shared Navigation 3 – endgültige Architektur

Sprachstand AP 8b: Deutsche Quellcodekommentare und aktualisierte vollständige Beispiele; Architektur und fachliches Verhalten unverändert. [Prüfbericht](../10_Testing/LanguageConsolidationValidation_ger.md).

Stand AP 7b.4, Basis `61f1feb3`. Dies ist die implementierte Architektur. Historische Vergleiche und Laufzahlen stehen ausschließlich in den jeweiligen Prüfberichten; aktuelle Ergebnisse in [Validation7b4](SharedNavigationValidation7b4.md).

## Modulgrenzen und Bestand

Navigationstechnik liegt zentral in Shared. Konkrete NavKeys, fachliche Parameter, Besuchsidentitäten, Icons und Labels bleiben in den Anwendungen. AppNavigation verbindet EntryProvider, ViewModels, Adapter und fachliche Callbacks; dort leben auch SnackbarHostState und langlebiger SnackbarController.

| Package unter de.rogallab.mobile.shared.ui.navigation | Komponenten |
|---|---|
| gemeinsam | BackStackOperations, NavigationAnimations, PopReason |
| single | SingleNavigationState, SingleNavigator, SingleNavDisplay |
| multiple | MultiNavigationState, MultiNavigator, MultiNavDisplay, NavigationEntries, RememberNavKey, TopLevelKey, AppBottomNavigation |

Genau 13 technische Kotlin-Dateien. Die fünf migrierten Referenzen enthalten unter ui/navigation nur NavigationKeys.kt und comp/AppNavigation.kt. A5_13 ist nicht migriert und wird hier nicht verändert.

Single und Multiple bleiben getrennte Varianten. Es gibt keine generische State-/Navigator-Basisklasse, kein künstliches INavigator, keine Aliases und keine lokalen Kompatibilitäts-Wrapper.

## Single: öffentlicher Vertrag

- rememberSingleNavigationState(startKey: NavKey) verwendet rememberNavBackStack und behält die State-Identität während einer Komposition.
- SingleNavigationState liefert eine stabile unveränderbare Live-Ansicht und isActive(key). Wertgleiche restaurierte Keys identifizieren denselben Besuch; dieselbe Fach-ID mit neuer entryId identifiziert einen neuen Besuch.
- SingleNavigator akzeptiert navigateTo(from, destination) und navigateBack(from, reason) nur vom aktiven Visit. Root und PopReason bleiben bei abgewiesenen Pops unverändert.
- onSystemBack poppt mit CANCEL und liefert am Root false, ohne den PopReason zu verändern.
- SingleNavDisplay erhält navState, onSystemBack, animationDuration, modifier und entryProvider explizit.

Die Anwendung liefert einen statischen StartKey. Shared kennt PeopleKey und PersonKey nicht. Read/CancelRead und sämtliche fachliche Datenbeschaffung bleiben außerhalb der technischen Navigation.

## Multiple: öffentlicher Vertrag

- rememberMultiNavigationState(topLevelKeys) erhält eine statische geordnete Liste. Sie darf weder leer sein noch doppelte Keys enthalten oder nachträglich geändert werden.
- MultiNavigationState liefert topLevelKeys, selectedTopLevel, startTopLevel, stackFor, backStack und isActive(owner, key). Die erste konfigurierte Wurzel ist die Startdestination.
- MultiNavigator erhält bei Push/Pop sowohl den ursprünglichen Owner als auch den auslösenden Visit. Die Zielklasse bestimmt den Owner nicht.
- Tabwechsel und Reselect erhalten alle Historien. System Back poppt zuerst im ausgewählten Stack, wechselt an einer fremden Tab-Wurzel zum erhaltenen Start-Stack und liefert erst an dessen Root false.
- Die Multiple-System-Back-Regel setzt wie bisher CANCEL auch am Start-Root. Sie wird bewusst nicht an die Single-Regel angeglichen.
- MultiNavDisplay erhält Konfiguration und entryProviderFor(owner) explizit. AppBottomNavigation erhält nur topLevelKeys, Auswahl und Callback.

TopLevelKey ist eine offene NavKey-Schnittstelle mit icon und labelRes. Konkrete Implementierungen bleiben in separaten App-Modulen. Shared enthält keine konkreten App-Resources.

## Sichtbarkeit und Guards

Mutable Backstacks, der State-Konstruktor und PopReason-Setter sind internal. add, remove und logNavigationOperation sind interne Shared-Helfer. Öffentliche Stack-Ansichten bleiben unveränderbar und erhalten Compose-Snapshot-Lesezugriffe; es werden keine veralteten Listenkopien als UI-Ansicht veröffentlicht.

Ein Callback wird zum Ausführungszeitpunkt geprüft. Verdeckte Entries, inaktive Owner, entfernte Visits und alte Besuchsidentitäten dürfen nicht navigieren. PopReason wird bei fachlichem Back erst nach akzeptiertem Pop gesetzt. Navigatoren führen keine fachlichen Save-/Cancel-/Lösch- oder Bildoperationen aus.

Öffentliche rememberNavKey-Auswahlzustände dienen der eigenständigen typisierten Auswahl-Speicherung. Sie veröffentlichen nicht den internen Auswahlzustand einer vorhandenen MultiNavigationState-Instanz.

## Serialisierung über Modulgrenzen

Navigation-3-Runtime 1.2.2 verwendet unter Android NavKeySerializer mit konkretem Klassennamen und generiertem Serializer. Shared kennt die konkreten Key-Klassen nicht. Es gibt keine eigene Reflection, Serializer-Registry oder numerische Tab-Indizes.

rememberSerializable speichert die typisierte Top-Level-Auswahl über TopLevelKeyStateSerializer. Ein lesbarer, aber nicht konfigurierter TopLevelKey oder Detail-Key fällt auf die erste konfigurierte Wurzel zurück. Beschädigte Daten beziehungsweise fehlende konkrete Key-Klassen werden nicht pauschal verschluckt.

rememberNavBackStack speichert jede Historie unabhängig. Shared-TestKeys prüfen die Technik; zusätzlich prüfen alle fünf Anwendungen mit echten App-Keys die öffentliche Factory und Navigatoren über die Modulgrenze.

StateRestorationTester weist Saveable-State-Restore nach, keinen vollständigen Process Death. Wiederhergestellte Backstacks persistieren weder ViewModel-Instanzen noch sämtliche zuvor im Speicher befindlichen Paging-Seiten.

## Decorators und ViewModel-Lebensdauer

SingleNavDisplay erhält beide Decorators an einer dauerhaften Kompositionsstelle. NavigationEntries dekoriert bei Multiple dauerhaft jeden Backstack mit eigenem SaveableStateHolder und ViewModelStore, auch wenn dieser inaktiv ist. Die Zuordnung folgt dem ursprünglichen Owner.

Bei einer fremden Tab-Auswahl wird der gesamte Start-Stack vor den ausgewählten Stack gesetzt. Das Präfix liefert die Vorgängerszene für System Back und Predictive Back. Die dritte inaktive Historie bleibt trotzdem dekoriert.

Ein verdeckter Entry kann seine Komposition verlieren, behält aber Saveable State, Formular-/Scrollzustand und ViewModelStore. Erst ein endgültiger Pop räumt den Store auf. Ein neuer Visit erhält eine neue entryId und einen frischen Store.

Listen-ViewModels bleiben oberhalb des Displays; Detail-ViewModels werden innerhalb ihrer dekorierten Entries aufgelöst. Die Technik kennt weder Koin noch fachliche ViewModel-Klassen.

## Back, Animationen und Scaffold

Beide Displays verwenden LocalActivity und den bisherigen expliziten Back-Callback. Liefert der Navigator false, kann der Callback die Activity beenden. Bei einer einzigen Root-Szene kann der interne NavDisplay-Back-Handler inaktiv sein; dann bleibt die reguläre Activity-Back-Verarbeitung zuständig. Es wurde keine zusätzliche BackHandler-Infrastruktur eingeführt.

NavigationAnimations erhält die Animationsdauer explizit. Vorwärts-, SAVE-, CANCEL- und Predictive-Transitionen bleiben erhalten. Die Animation führt keine Persistenz und kein fachliches Closing aus.

Eine abgebrochene Predictive-Geste verändert weder Auswahl noch Stack. Der lediglich als Vorschau sichtbare Entry ist noch nicht aktiv. Fachliche BackHandler und Closing-/Busy-Guards bleiben bei den Adaptern.

Lokale Scaffolds, Toolbar, BottomNavigation-Slot, FAB, Insets und IME bleiben in den Anwendungen. Nur der aktive Entry komponiert einen SnackbarHost für den oberhalb der Ziele gehaltenen gemeinsamen Snackbar-Zustand. Nachrichten und Actions behalten ihren fachlichen Kontext.

## Abhängigkeiten

Shared exportiert die bereits vorhandenen Compose-BOM-, UI-, Animation- und Navigation-3-Runtime-Typen über api. Navigation-3-UI, Lifecycle-ViewModel-Navigation-3 und Activity Compose bleiben bestehende Implementierungsabhängigkeiten. Die vorhandene Serialization-/Compose-/Material-Infrastruktur genügt.

Robolectric-Compose-Tests verwenden den vorhandenen UI-JUnit4-Alias als testImplementation. Versionen, Convention-Plugins und projektübergreifende Skripte wurden nicht für die Konsolidierung geändert.

Shared ist kein eigenständiger Gradle-Build. Seine Tasks werden über einen vorhandenen Anwendungs-Build mit :Shared: aufgerufen.

## Teststrategie und bestehende API-Voraussetzungen

[Die vollständige Zuordnung der 46 ursprünglichen Testdateien](SharedNavigationMigrationPlan.md) dokumentiert zentrale Nachfolger und verbleibende Anwendungstests. Gemeinsame Helfer, State-/Navigator-/Display-/Restoration-Technik und BottomNavigation werden in Shared geprüft. Fachliche Pfade, echte App-Key-Restoration, Effects, Snackbar/Scaffold/IME und Paging bleiben in den Anwendungen.

Caller müssen konfigurierte TopLevelKeys verwenden. MultiNavigator führt für unbekannte Auswahl-/Owner-Keys keine zusätzliche Eingabevalidierung ein; ein ungültiger Key kann am getValue-Zugriff scheitern. Die vorhandenen Anwendungen liefern ausschließlich ihre statischen konfigurierten Keys. Diese bestehende API-Voraussetzung wurde nicht funktional geändert.

Wertgleiche Keys in unterschiedlichen Ownern behalten getrennte Provider und Stores. Das Rendern derselben vollständigen Content-/Visit-Identität gleichzeitig als zwei sichtbare Szenen ist keine Zusicherung; Anwendungen erzeugen neue Visit-IDs. Der entsprechende technische Test prüft bewusst die dekorierte Entry-Liste.

## Didaktik und Folientexte

### Folie 1 – Eine Technik, verschiedene Datenquellen

Room, Retrofit und Paging verwenden dieselbe passende Navigationsvariante. Shared kennt keine Datenquelle und startet keine fachlichen Reads. Reaktivität der Datenquelle und Navigation sind getrennte Verantwortlichkeiten.

### Folie 2 – Owner und Visit

Owner bezeichnet die Historie, entryId den Besuch. Eine fachlich andere Destination kann im ursprünglichen Stack bleiben. Nur ausgewählter Owner und aktiver vollständiger Visit dürfen navigieren.

### Folie 3 – Tabwechsel beendet keinen Besuch

Jeder Stack behält dauerhaft eigene Decorators. Verdeckte Entries behalten Stores und Saveable State. Pop beendet einen Besuch; ein neuer Visit beginnt mit einem frischen Store.

### Folie 4 – Modulgrenzen tatsächlich testen

TestKeys prüfen technische Regeln. Sie ersetzen nicht Restoration mit konkreten App-Keys, deren generierte Serializer in einem anderen Modul liegen. Gespeichert wird ein Key, niemals dessen Tab-Index.

### Folie 5 – Closing vor Navigation

Validierung, Save/Cancel und Bildsession-Abschluss laufen beim Feature. Der Navigator prüft anschließend den Callback und verändert den Stack. PopReason steuert ausschließlich die Darstellung.

### Folie 6 – Kleine öffentliche API, klare interne Mutation

Öffentlich sind konfigurierte Factories, lesende Abfragen und bewachte Operationen. Veränderbare Stacks bleiben intern. Single und Multiple benötigen keine gemeinsame Basisklasse.

## Historische Entscheidungen

AP 7a hat die vorhandene Technik als Grundlage freigegeben. AP 7b.1 zentralisierte gemeinsame Helfer, AP 7b.2 die Single-Variante und AP 7b.3 die Multiple-Variante. Vorübergehende lokale Helfer-Kopien sind vollständig entfernt.

[Quellcode mit Prüfsummen](SharedNavigationCodeExamples.md), [Diagramme](SharedNavigationDiagrams.md), [AP 7b.2 historisch](SharedNavigationValidation7b2.md), [AP 7b.3 historisch](SharedNavigationValidation7b3.md), [aktuelle Abschlussprüfung](SharedNavigationValidation7b4.md). A5_13 migriert später direkt auf diese implementierte Shared-Technik.
