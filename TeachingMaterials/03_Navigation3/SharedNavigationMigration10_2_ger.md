# AP 10.2 – Migration von A4_01_ImagePicker

Ausgangsstand ist `develop/navigation3` auf `a9162bdc` mit Gradle 9.9.4 und Kotlin 2.5.0. Das einzige Architekturvorbild ist A5_01_PeopleRoom3. Die Bestandsaufnahme beschreibt den Ausgangszustand. [Analyse AP 10.1](SharedNavigationMigrationAnalysis10_1_ger.md)

| Zwischenstand | Änderungen | Prüfung |
| --- | --- | --- |
| 10.2a | AppNavigation und NavigationKeys aus A5_01 übernommen. Lokale BackStackOperations, NavigationAnimations, PopReason, AppNavEntryProvider und ihre technischen Stack-Tests entfernt. App-Testhost angepasst, State Restoration mit App-Keys ergänzt. | Debug-Build erfolgreich. 10 gezielte Unit- und 17 Android-Testfälle bestanden. |
| 10.2b | CRUD-Vertrag vom ReadModel getrennt. Listenprojektion und Mapping auf den Shared-DAO ergänzt. Listen-ViewModel, Listen-UiState, Adapter und Koin-Binding gemeinsam vorgezogen, damit der Wechsel des Ports kompilierbar blieb. | Debug-Build und Android-Testkompilierung erfolgreich. 25 gezielte Unit-Testfälle bestanden. |
| 10.2c | PersonForm, Mapping, Validierung, PersonViewModel und Editor-Composables an A5_01 angeglichen. Die dabei berührten Bild-Busy- und Closing-Guards mit dem Formularzustand übernommen. | Debug-Build und Android-Testkompilierung erfolgreich. 73 gezielte Unit-Testfälle bestanden. |
| 10.2d | Bild-Use-Cases und Koin-Wiring konsolidiert. Vor dem Datei-Folgeschritt prüfen Create, Update und Delete weiterhin den Coroutine-Abbruch. Ein Android-Test prüft Discard mit einer realen Datei bei Abschluss einer Zurückgeste. | Debug-Build erfolgreich. 45 gezielte Unit- und 16 Android-Testfälle bestanden. |
| 10.2e | Produktivkommentare und Lehrmaterial auf Deutsch, Testkommentare auf Englisch. Die zentrale AGENTS.md präzisiert die Sprachregel für die in AP 10 bearbeiteten Apps. | Debug-Build und Android-Testkompilierung erfolgreich. 18 gezielte Unit-Testfälle bestanden. |

`AppNavigation.kt` und `NavigationKeys.kt` sind bytegleich mit den Dateien in A5_01. Der App-Entry besitzt den Editor-ViewModelStore. Das Listen-ViewModel und der SnackbarController bleiben über den Zielwechsel hinweg verfügbar. Die Android-Abnahme simuliert eine abgebrochene und eine abgeschlossene Geste. Die Key-Restoration prüft serialisierten Zustand.

A4_01 behält `AppDatabasePerson`, `IPersonDao`, `PersonDto` und `databaseModulePerson` aus Shared. Die lokale Projektion beobachtet den vom DAO gelieferten Flow in der Reihenfolge nach Vornamen. Ein Schreib-Result bestätigt beim `Unit`-DAO den Abschluss des Aufrufs. A5_01 kann über sein eigenes DAO Zeilenanzahlen prüfen. Dateinamen, lokale Seed-Daten und Bildzuordnungen bleiben erhalten. Im Formular bleibt der Bildpfad bei der Textnormalisierung einschließlich gültiger Leerzeichen erhalten.

[AppNavigation und Prüfsumme](SharedNavigationCodeExamples.md#appnavigation-a5_01_peopleroom3) · [A4_01-README](../../A4_01_ImagePicker/readme401_ger.md)

## AP 10.2f – Technische Abnahme

| Modul | Unit-Tests | Android-Tests auf Pixel_10, Android 17 |
| --- | ---: | ---: |
| A4_01_ImagePicker, vollständige Testsuiten | 120 bestanden | 21 bestanden |
| Shared, gezielte Single-Navigationstests | 19 bestanden | 5 bestanden |

Alle vier Testtasks wurden ausgeführt. Die Testberichte zeigen null Fehler und null übersprungene Testfälle. Der A4-Debug-Build hat das APK im letzten Zwischenstand neu paketiert. Der anschließende Abnahmelauf verwendete dieses APK als `UP-TO-DATE`. In Shared prüft `SingleNavDisplayTest` insbesondere den Erhalt des Listen-Stores und die Freigabe des Stores nach dem Pop eines Editor-Visits.

- [A4_01 Unit-Testberichte](../../A4_01_ImagePicker/build/test-results/testDebugUnitTest/)
- [A4_01 Android-Testberichte](../../A4_01_ImagePicker/build/outputs/androidTest-results/connected/debug/)
- [Shared Unit-Testberichte](../../Shared/build/test-results/testDebugUnitTest/)
- [Shared Android-Testberichte](../../Shared/build/outputs/androidTest-results/connected/debug/)

`git diff --check` war erfolgreich. Der Arbeitsbranch steht auf `develop/navigation3` mit HEAD `a9162bdc`. Der Analysebericht AP 10.1 hat weiterhin denselben Git-Blob-Hash. `PPT_Folien/` liegt wie zum Start unversioniert vor. Shared, A5_01 und die übrigen Apps sind unverändert.
