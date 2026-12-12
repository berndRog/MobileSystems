# AP 7b.1 – Umsetzung und Prüfung

Stand: 12.12.2026, nicht committierter Arbeitsstand auf Basis `c458552e`, Branch `develop/navigation3`.

## Ergebnis und Umfang

Die drei gemeinsamen Komponenten liegen produktiv unter `Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/`:

- `BackStackOperations.kt`
- `NavigationAnimations.kt`
- `PopReason.kt`

Gegenüber der byteidentischen A5_11-Ausgangsreferenz wurde jeweils ausschließlich die Package-Deklaration geändert. Algorithmen, interne Sichtbarkeit, Logging, Animationen und Kommentare bleiben erhalten.

Die fünf Anwendungen verwenden die Shared-Animationen und den Shared-PopReason. Zehn lokale Dateien wurden entfernt. Ihre State-, Navigator- und Display-Implementierungen bleiben lokal; AppTiming, Owner-/Visit-Prüfungen, Root-Schutz, Predictive Back, Entry-Decorators, Snackbar und Persistenz wurden nicht umgestaltet. In bestehenden Kotlin-Dateien wurden ausschließlich die erforderlichen Imports angepasst. Fachliche Testassertions bleiben unverändert.

Die fünf lokalen BackStackOperations-Dateien und ihre Tests bleiben bewusst erhalten: Ihre Navigatoren können Shared-interne Funktionen noch nicht aufrufen. Diese temporären Kopien entfallen gemeinsam mit den Navigator-Migrationen in AP 7b.2 und AP 7b.3. Es wurde keine öffentliche mutable Hilfsschnittstelle eingeführt.

Shared exportiert die bereits vorhandenen Compose-BOM-, Compose-UI-, Animation- und Navigation-3-Runtime-Abhängigkeiten über `api`. Keine neuen Bibliotheken oder Versionsänderungen; keine Änderungen an Convention-Plugins.

## Ausgangszustand

HEAD und Tracking-Branch waren `c458552e`. Die vorhandenen Änderungen an AGENTS.md, Navigation3-README, SourceIndex und den vier AP-7a-Entwurfsdateien waren erwartet und wurden erhalten und fortgeschrieben. Die bisherigen Entwurfs-Codeblöcke und elf Ziel-Diagramme bleiben erhalten. Nur die gemeinsamen Komponenten sind jetzt als produktiv gekennzeichnet; die Varianten bleiben Entwürfe.

## Aktuelle Prüfungen

Alle Befehle wurden im MobileSystems-Hauptverzeichnis ausgeführt. Dauer ist die gemessene Prozesslaufzeit; die Testzahlen stammen aus den aktuellen JUnit-XML-Ergebnissen. OK = Tests minus Fehler und übersprungene Tests.

| Modul | Befehle | Dauer | Tests | OK | Fehler | Skipped | Exit |
|---|---|---:|---:|---:|---:|---:|---:|
| Shared | `./gradlew -p A5_01_PeopleRoom3 :Shared:assembleDebug :Shared:testDebugUnitTest` | 8,642 s | 149 | 149 | 0 | 0 | 0 |
| A5_01 | `./gradlew -p A5_01_PeopleRoom3 :assembleDebug :testDebugUnitTest :assembleDebugAndroidTest` | 8,251 s | 127 | 127 | 0 | 0 | 0 |
| A5_02 | `./gradlew -p A5_02_UsedCarsRoom3 :assembleDebug :testDebugUnitTest :assembleDebugAndroidTest` | 10,805 s | 273 | 273 | 0 | 0 | 0 |
| A5_10 | `./gradlew -p A5_10_PeopleRetrofit :assembleDebug :testDebugUnitTest :assembleDebugAndroidTest` | 8,378 s | 148 | 148 | 0 | 0 | 0 |
| A5_11 | `./gradlew -p A5_11_NewsApiRetrofit :assembleDebug :testDebugUnitTest :assembleDebugAndroidTest` | 10,661 s | 103 | 103 | 0 | 0 | 0 |
| A5_12 | `./gradlew -p A5_12_NewsApiPagingRetrofit :assembleDebug :testDebugUnitTest :assembleDebugAndroidTest` | 17,312 s | 126 | 126 | 0 | 0 | 0 |
| Gesamt | Unit-Tests, keine Gerätetests | | 926 | 926 | 0 | 0 | |

Die Unit-Test-Tasks wurden tatsächlich ausgeführt, nicht aus UP-TO-DATE oder Cache übernommen. Andere Build-Tasks waren teilweise UP-TO-DATE. Gradle meldete beim finalen Shared-Lauf 4 ausgeführte und 40 aktuelle Tasks; bei A5_01 17/95, A5_02 23/89, A5_10 22/89, A5_11 20/92 und A5_12 20/92.

Die Android-Test-APKs der fünf Anwendungen wurden kompiliert und gebaut. **Es wurden keine connectedDebugAndroidTest-Läufe durchgeführt.** Daraus werden keine Aussagen über aktuelle Geräte-, IME-, Gesten- oder Layout-Testresultate abgeleitet. Die vollständigen Geräteprüfungen der Varianten bleiben Teil der weiteren Migration und Konsolidierung.

Ein erster erfolgreicher Shared-Lauf ging dem finalen Lauf voraus. Für diese Tabelle zählt ausschließlich der abschließende Lauf nach Präzisierung des Root-Tests.

## Zentraler technischer Test

`Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperationsTest.kt` enthält sechs ausgeführte Tests mit serialisierbaren technischen TestKeys:

1. Wiederholte Pops erhalten jeden Root.
2. Push/Pop verändern nur die angesprochene History.
3. Verschachtelte Visits werden in umgekehrter Reihenfolge gepoppt.
4. Besuche derselben Entität in getrennten Histories bleiben unabhängig.
5. Serialisierung erhält Visit-Wert und Entry-Identität.
6. Logging enthält Operation, Visit, resultierenden Stack und abgewiesenen Root-Pop.

Keine fachlichen Modelle, Koin-Auflösungen oder Compose-Harnesses im gemeinsamen Helper-Test. Die bestehenden lokalen Helper-Tests bleiben bis zur jeweiligen Navigator-Auslagerung erhalten.

## Gemessene Vereinfachungsbilanz

Gezählt wurden Kotlin-Dateien und physische Zeilen einschließlich Kommentaren und Leerzeilen innerhalb der Navigations-Packages. Produktionscode, Tests und Lehrmaterialien sind getrennt zu bewerten.

| Bereich | Vorher | Nachher | Änderung |
|---|---:|---:|---:|
| Gemeinsame technische Dateikopien | 15 | 8 (3 Shared + 5 temporär lokal) | −7 |
| Alle technischen Navigationsdateien | 42 | 35 | −7 |
| Anwendungsspezifische Keys/AppNavigation | 10 | 10 | 0 |
| Alle produktiven Navigationsdateien | 52 | 45 | −7 |
| Navigation-Produktionszeilen inkl. Integrationsdateien | 3.347 | 2.971 | −376 |
| Gemeinsame Helper-Zeilen | 870 | 484 | −386 |
| Neuer Shared-Test | 0 Dateien / 0 Zeilen | 1 Datei / 182 Zeilen | +182 |
| Entfernte lokale Tests | 0 | 0 | 0 |

Die Differenz zwischen −386 Helper-Zeilen und −376 Gesamtzeilen entsteht durch erforderliche zusätzliche Shared-Imports. Die zusätzlichen Lehrmaterialien sind keine Vergrößerung der Produktionsarchitektur. Weitere Einsparungen aus den Single-/Multiple-Entwürfen sind noch nicht umgesetzt.

## Lehrmaterialien und Regeln

Aktualisiert wurden die fünf README-Paare, die Shared-READMEs, Navigation3-README, SourceIndex und die vier SharedNavigation-Entwurfsdateien. Ein zusätzliches Diagramm zeigt den tatsächlich implementierten Zwischenstand neben den elf weiterhin als Zielbild markierten Diagrammen.

Vollständige aktuelle Quellcodekopien und SHA-256-Angaben in `05_Retrofit/CodeExamples.md` und `11_ArchitectureComparison/RoomVsRetrofit.md` wurden an die Importänderungen angepasst. Verweise auf entfernte lokale Hilfsdateien führen jetzt nach Shared. Die Shared-Beispiele enthalten den produktiven Helper-Test und Prüfsummen der drei produktiven Komponenten.

AGENTS.md präzisiert die freigegebene allgemeine Regel: Gemeinsame Navigationstechnik wird in Shared zentral gepflegt; weitere Auslagerungen erfolgen nur im dafür freigegebenen Arbeitspaket. Der bereits vorhandene Pflegeabschnitt bleibt erhalten. Keine temporären Implementierungsdetails wurden als allgemeine Regeln aufgenommen.

## Grenzen und Fortsetzung

Keine bekannte Build- oder Unit-Test-Regression. Die Auslagerung von State/Navigator/Display, modulübergreifende Key-Serialisierung und die Zentralisierung von Decorator-/Restoration-Tests sind noch nicht erfolgt und werden hier nicht als geprüft behauptet.

AP 7b.2 kann auf der gemeinsamen Hilfsschicht aufbauen. Beim Entfernen der lokalen BackStackOperations muss jeweils der zugehörige Navigator im selben Schritt migriert werden, damit die interne Sichtbarkeit erhalten bleibt. A5_13 migriert später direkt auf die fertiggestellten Shared-Varianten.

## Git-Abschluss

Keine Commits, Pushes oder Branchwechsel. A5_13 und die fachlichen Data-/Domain-/ViewModel-Implementierungen bleiben unverändert. Die Abschlusskontrolle umfasst `git status`, `git diff --stat`, `git diff --check`, neue Dateien und den Vergleich mit den vor Arbeitsbeginn gesicherten Datei-Prüfsummen. Zulässige Änderungen liegen ausschließlich in den sechs freigegebenen Modulen, TeachingMaterials und der allgemeinen AGENTS-Regel.
