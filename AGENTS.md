# Verbindliche Arbeitsregeln für MobileSystems

Diese Regeln gelten für weitere Arbeitspakete im Projektbaum. Änderungen erfolgen ausschließlich im jeweils freigegebenen Umfang. Bestehende Abweichungen in anderen Lehrprojekten rechtfertigen keine ungefragten Änderungen.

## AGENTS.md lesen und pflegen

Vor Beginn jedes Arbeitspakets diese zentrale AGENTS.md lesen und sämtliche Regeln berücksichtigen. Nach Abschluss prüfen, ob neue, allgemein gültige und freigegebene Architekturentscheidungen oder Coding Conventions vorliegen.

Nur freigegebene, projektübergreifend relevante Regeln aufnehmen. Bestehende Regeln bei Bedarf präzisieren oder aktualisieren; widersprüchliche und obsolete Festlegungen entfernen. Redundante Einträge vermeiden und die Datei kompakt, eindeutig und widerspruchsfrei halten.

Keine vorläufigen Architekturentwürfe, temporären Aufgaben oder projektspezifischen Implementierungsdetails aufnehmen. Änderungen an AGENTS.md im Abschlussbericht dokumentieren.

## Persistenz und Zustandsverarbeitung

- Keine künstlichen `delayRead`- oder `delayWrite`-Verzögerungen bei REST-Lese- oder Schreiboperationen. Laufende Requests werden in Tests durch kontrollierte Gates dargestellt. Konfigurierbare Animationsdauern bleiben davon unabhängig.
- Room-ReadModels liefern reaktive Flows.
- Retrofit-ReadModels verwenden grundsätzlich suspendierende One-Shot Reads. Paging bleibt eine eigenständige Variante.
- Keine Simulation einer reaktiven Room-Datenquelle mittels SnapshotStores.
- Relationale Leseprojektionen gehören auf den Server; keine Nachbildung relationaler Abfragen durch vollständige Client-Bestände.
- Immutable UiStates und StateFlow im ViewModel verwenden. Veränderbare StateFlows bleiben privat.
- Keine redundanten privaten `isLoading`- oder `isSaving`-Variablen neben dem UiState.
- CancellationException muss weitergegeben werden, auch wenn sie in einem Result enthalten ist. Abbruch ist kein fachlicher Fehler.

## Navigation

- Navigationstechnik bleibt persistenzunabhängig und kennt keine Repositories, ReadModels oder fachlichen ViewModels.
- Single- und Multiple-Backstack-Navigation bleiben getrennte Varianten. Keine gemeinsame generische Basisklasse erzwingen.
- Gemeinsame Single- und Multiple-Navigation wird zentral in Shared gepflegt. Keine lokalen Kopien gemeinsamer Navigationstechnik oder Kompatibilitäts-Wrapper; noch nicht migrierte Projekte nur im freigegebenen Umfang ändern.
- Konkrete serialisierbare NavKeys, fachliche Parameter, Icons und Labels bleiben in NavigationKeys der Anwendungen; EntryProvider, ViewModels und fachliche Callbacks bleiben in AppNavigation.
- Eindeutige Klassennamen verwenden: SingleNavigationState/SingleNavigator/SingleNavDisplay beziehungsweise MultiNavigationState/MultiNavigator/MultiNavDisplay. Die Anwendung übergibt StartKey beziehungsweise statische geordnete TopLevelKeys sowie die Animationsdauer explizit.
- Backstacks sind öffentlich nur lesbar; Mutation und PopReason-Setter bleiben modulintern. Fachliche Navigation wird über App-Callbacks mit der technischen Navigation verbunden.
- Technische Navigationstests liegen in Shared; fachliche Integration und Restoration mit echten App-Keys bleiben in den Anwendungen.
- Shared-Gradle-Tasks über einen bestehenden Anwendungs-Build ausführen, beispielsweise ./gradlew -p A5_01_PeopleRoom3 :Shared:testDebugUnitTest; Shared ist kein eigenständiger Gradle-Build.

## Kotlin-Konventionen

- Drei Leerzeichen Einrückung.
- `try`, `catch` und `finally` auf eigenen Zeilen beginnen. Bei `return try` die Bindung des Rückgabewerts erhalten. Catch-Parameter `cancelled` für `CancellationException`, `exception` für `Exception` und `throwable` für `Throwable` nennen. Einen Catch-Block, der ausschließlich die `CancellationException` unverändert weiterwirft, einzeilig schreiben. Andere Catch-Blöcke mehrzeilig schreiben.
- Funktionsdeklarationen ab zwei Parametern mehrzeilig: ein Parameter pro Zeile, mit Trailing Comma. Mehrzeilige Argumentlisten ebenfalls mit Trailing Comma.
- Sinnvolle Named Arguments verwenden, besonders bei gleichartigen Parametertypen oder unklarer Bedeutung.
- Keine unnötigen generischen Abstraktionen, Basisklassen, Frameworks oder DSLs.

## Sprachkonventionen

- Inline-, Block- und KDoc-Kommentare sowie Didaktik- und Lernzielblöcke auf Deutsch verfassen. Das gilt grundsätzlich auch für Erläuterungen in Tests. Für die im Rahmen von AP 10 bearbeiteten App-Projekte sind menschlich formulierte Kommentare in `src/test` und `src/androidTest` auf Englisch zu verfassen. Technische Given-, When- und Then-Markierungen beibehalten.
- Etablierte englische Fachbegriffe nach dem [technischen Glossar](TeachingMaterials/00_Architecture/TechnicalGlossary_ger.md) verwenden. Technische Bezeichner und Testmethodennamen sind englisch.
- Kommentare aus dem Quellcodekontext fachsprachlich neu formulieren. Bei sprachlichen Überarbeitungen bleiben ausführbarer Code, Logging-Texte, String-Literale, technische Direktiven, Referenzen und auskommentierter Code unverändert.

## Quellcodedokumentation

- Öffentliche Interfaces und Klassen in Shared mit eigener Verantwortung sowie öffentliche Funktionen mit nicht trivialem Verhalten dokumentieren ihren Vertrag in einem KDoc. Einfache Properties, triviale Funktionen und private Implementierungsdetails erhalten KDoc nur bei erklärungsbedürftiger Semantik.
- Inline-Kommentare erläutern konkrete Implementierungsentscheidungen unmittelbar vor der betreffenden Stelle. Didaktik- und Lernzielblöcke am Dateiende vermitteln die übergeordneten Zusammenhänge. Wiederholungen zwischen den drei Ebenen vermeiden.
- In Tests KDoc auf erklärungsbedürftige Fixtures, Testhosts und Prüfkonzepte beschränken. Kommentare an den tatsächlichen Assertions und kontrollierten Abläufen orientieren.
- Menschlich formulierte Quellcodekommentare auf höchstens 80 Zeichen pro Zeile einschließlich Einrückung und Kommentarzeichen begrenzen. An sprachlich sinnvollen Grenzen umbrechen, damit Kommentare bei großer Schrift in Android Studio für die Live-Lehre lesbar bleiben. Die Regel gilt auch für neue Kommentare und Übersetzungen in andere Sprachen. Nicht sinnvoll trennbare technische Inhalte sind als begründete Ausnahmen zulässig.

## Lehrmaterialien und Abschluss

Bei Quellcodeänderungen betroffene Lehrmaterialien in TeachingMaterials aktualisieren: vollständige Codebeispiele, Diagramme, didaktische Erläuterungen, Folientexte, Quellenreferenzen, Prüfsummen und Bearbeitungsstatus. Keine veralteten Beispiele als aktuelle Referenz belassen.

Navigationsmaterialien referenzieren die implementierte Shared-Struktur und lokale App-Integration. Die ausführliche themenübergreifende Konsolidierung erfolgt separat im freigegebenen Umfang.

Vorhandene AI-Ausschlussregeln beachten. Testergebnisse ausschließlich aus aktuellen, tatsächlich zugänglichen Laufdaten berichten; ausgeführte Tests von UP-TO-DATE- und Cache-Ergebnissen unterscheiden. Keine Assertions abschwächen oder künstliche Testverzögerungen bzw. pauschale Timeout-Erhöhungen zur Herstellung erfolgreicher Läufe einführen.

Keine Commits, Merges, Pushes oder Branchwechsel ohne entsprechende ausdrückliche Freigabe.
