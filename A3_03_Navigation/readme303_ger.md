# A3_03_Navigation

## Zielsetzung und Voraussetzungen

Dieses Modul verbindet Personenliste und Anlege-/Detailformular über **Navigation 3**. In A3_02 lösen Effects aus dem ViewModel die Ausgabe von Meldungen oder Fehlern in einer Snackbar aus. A3_03 erweitert diesen Mechanismus: **Das ViewModel gibt einen Navigationseffect aus; die Navigationsschicht verändert daraufhin den Backstack.** Die Screens müssen nicht mehr manuell in `MainActivity` ausgewählt werden.

Vorausgesetzt werden die Material-3-Oberfläche aus A3_01 sowie der State–Intent–Effect-Datenfluss, Adapter und Snackbar-Verarbeitung aus A3_02.

## Lernziele

Nach der Bearbeitung können Studierende:

- Eine Benutzeraktion über Intent und ViewModel-Effect bis zum Navigations-Callback und zur Backstack-Änderung verfolgen.
- Navigationsziele mit serialisierbaren `NavKey`-Typen beschreiben und eine Personen-ID an ein gemeinsames Anlege-/Detailziel übergeben.
- Die Aufgaben von `rememberNavBackStack`, `NavDisplay` und `entryProvider` erklären.
- Navigationseffects von Meldungs-/Fehler-Effects unterscheiden und an die zuständige UI-Komponente weiterleiten.
- Erklären, wie Entry Decorators saveable Compose-State und ViewModels pro Navigationseintrag unterstützen.
- Snackbar-Ausgaben über Screenwechsel hinweg erhalten und Save sowie Cancel anhand ihrer Rückkehrgründe und Animationen unterscheiden.

## Konkreter Navigationsablauf

**UI-Aktion → Intent → ViewModel → Navigationseffect → Adapter-Callback → `AppNavigation` → Backstack**

| Auslöser | Vom ViewModel ausgegebener Effect | Ergebnis in `AppNavigation` |
| --- | --- | --- |
| Create-FAB | `PeopleEffect.NavigateTo(null)` | `PersonKey(null)` hinzufügen; leeres Formular öffnen |
| Tap auf die `Card` einer Person | `PeopleEffect.NavigateTo(personId)` | `PersonKey(personId)` hinzufügen; vorhandene Person laden |
| Erfolgreiches Save | `ShowMessage`, danach `NavigateBack(BackReason.Save)` | Snackbar-Ausgabe starten und Formulareintrag entfernen |
| Cancel | `NavigateBack(BackReason.Cancel)` | Formulareintrag ohne Speichern entfernen |

Ein fehlgeschlagenes Speichern erzeugt `ShowError`; das Formular bleibt geöffnet. Die Navigation folgt auf erfolgreiches Speichern. Der Toolbar-Pfeil des Formulars löst Save aus, wenn das Formular verfügbar ist; bei einem Ladefehler löst er Cancel aus. System Back wird direkt in `NavDisplay.onBack` behandelt und entfernt den aktuellen Eintrag mit der Cancel-Animation.

## Didaktischer Ansatz

Personenbeispiel und Effect-Infrastruktur bleiben vertraut; der Backstack kommt als neues Konzept hinzu. `PeopleKey` bezeichnet die Liste und bleibt das Root-Ziel. `PersonKey` enthält eine optionale ID: `null` wählt den Anlegemodus, eine vorhandene ID den Detailmodus. Koin stellt das zugehörige ViewModel mit dieser ID bereit.

`AppNavigation` beginnt mit `rememberNavBackStack(PeopleKey)`. Ein hinzugefügter Key öffnet ein Ziel; das Entfernen des letzten Keys führt zum vorherigen Ziel zurück. Die Hilfsfunktion zum Entfernen erhält das Root-Ziel. Adapter übersetzen konkrete Effects in Callbacks; `AppNavigation` führt die Backstack-Operationen aus. ViewModels bleiben unabhängig von den Navigation-3-APIs.

Meldungs-Effects nehmen einen eigenen Weg zum SnackbarController. AppNavigation besitzt gemeinsamen SnackbarHostState und Controller mit einem Scope oberhalb von NavDisplay. Die Adapter besitzen ihre Scaffolds und nur der aktive Entry komponiert einen SnackbarHost. Speicherbestätigung und wartende Meldungen überleben Zielwechsel. State bleibt lifecycle-aware; Ladefehler bleiben im State. Eine fehlende Person bietet Back, ein Repository-Ladefehler Retry.

Save verwendet eine horizontale Rückkehranimation. Bei Cancel wird der vorherige Screen eingeblendet, während das Formular nach unten verschwindet. Eine eigene Scale-/Fade-Transition unterstützt Predictive Back.

## Generalisierte Effect-Verarbeitung

Wie in A3_02 verwendet jedes ViewModel einen `EffectDispatcher` mit seinem bestehenden `EffectDelegate`. `launchShowError` und `launchEmit` starten den Versand außerhalb einer Coroutine; `showError`, `showMessage` und `emit` werden innerhalb der bereits laufenden Coroutine verwendet. Die Speicherbestätigung wird vor der Rücknavigation gesendet. Der Completion-Handler setzt ausschließlich `isSaving` zurück, auch bei Cancellation; er startet keine Coroutine.

Ressourcen für einfache Meldungen und deren Fehlerlogging übernimmt der Dispatcher. Dauerhafte Ladefehler bleiben im UiState. Navigation bleibt ein projektspezifischer, typisierter Effect. Cancellation erzeugt keine Benutzermeldung.

## Vorgeschlagener Lernpfad

1. **Create und Detail verfolgen:** Beide Aktionen von `PeopleViewModel` über `PeopleAdapter` bis `AppNavigation` nachvollziehen und ihre `PersonKey`-Werte vergleichen.
2. **Backstack untersuchen:** Eine Person öffnen, zurückkehren und die protokollierten Add-/Pop-Operationen vergleichen. Erklären, warum `PeopleKey` erhalten bleibt.
3. **Ergebnisse vergleichen:** Erfolgreich speichern, abbrechen und den Fehlerpfad in `PersonBackEffectTest` untersuchen. Effects, Snackbar-Ausgabe und Navigation zuordnen.
4. **Verantwortlichkeiten erklären:** Skizzieren, welche Komponente Anwendungszustand, Effect-Verarbeitung, Backstack und Snackbar-Ausgabe verwaltet. Die ausgegebenen Ziel-IDs anhand von `NavigationEffectTest` nachvollziehen.

A3_04 erweitert diesen funktionierenden Navigationsablauf um Swipe-to-Detail und Swipe-to-Delete mit Snackbar-Bestätigung. Undo folgt in A3_05.

Quellcodebasis: [MobileSystems, Revision 6e82a97](https://github.com/berndRog/MobileSystems/tree/6e82a973e40dfe863076ac227a70fca73396e8b4/A3_03_Navigation).

## Gemeinsamer Navigations- und Scaffold-Standard

AppNavigation() erzeugt den einzelnen Backstack, den Pop-Grund und dauerhaft dekorierte Entries intern. Die vorhandene AppTiming-Konfiguration liefert die Animationsdauer. AppNavEntryProvider liest dieselbe lebende List<NavKey> innerhalb der Entry-Komposition und meldet (auslösender Key, Ziel) beziehungsweise (auslösender Key, PopReason). Nur AppNavigation prüft Aktualität und ruft add/remove aus BackStackOperations auf; diese schützen PeopleKey und protokollieren den resultierenden Stack. NavigationAnimations beschreibt ausschließlich Transitionen.

NavigationKeys.kt ersetzt NavKeys.kt. PersonKey enthält personId und eine beim Navigationswunsch erzeugte, serialisierte entryId. Mehrere Besuche derselben Person besitzen unabhängige ViewModels und Saveable States. Guards verwenden Wertgleichheit einschließlich Besuchs-ID; wiederhergestellte wertgleiche Keys bleiben gültig, verspätete Effects alter Besuche dürfen den neuen Besuch nicht schließen. rememberDecoratedNavEntries verbindet Saveable-State- und ViewModelStore-Decorators mit dem Provider; NavDisplay erhält entries.

```text
AppNavigation: Backstack, Decorators, Transitionen, Snackbar-State/Controller-Scope
└─ NavDisplay
   ├─ PeopleAdapter: Scaffold → TopAppBar, aktiver SnackbarHost, FAB → PeopleScreen
   └─ PersonAdapter: Scaffold + IME → TopAppBar, aktiver SnackbarHost → PersonScreen/Overlay
```

PeopleAdapter reicht Scaffold-Padding direkt an PeopleScreen weiter. PersonAdapter legt imePadding an das gesamte Scaffold; das Formular scrollt innerhalb seines Content-Bereichs. innerPadding wird einmal angewendet und konsumiert. Loading-Boxen dienen der Ausrichtung; die vorhandene Formular-Box trägt SavingOverlay und Interaktionssperre. Standard-Inset-Verarbeitung ersetzt das äußere Scaffold und manuelle Snackbar-/FAB-Abstandsberechnungen. Höchstens ein Host liest den gemeinsamen Zustand, auch während Transitionen. Beim Hostwechsel startet der vollständige Timeout erneut; diese mögliche Verlängerung wird akzeptiert. Queue und Nachrichten bleiben im zentralen Controller/State, ohne eigene Restzeitberechnung.

Die Bedienregeln von A3_03 bleiben erhalten: Toolbar-Pfeil und Save-Button fordern Save an. Erfolgreiches Save meldet zuerst die Bestätigung und dann NavigateBack(BackReason.Save), was einen SAVE-Pop auslöst. Fehlgeschlagenes Save bleibt im Editor. Cancel verwirft die Eingaben und führt zum CANCEL-Pop. System-Back schließt ohne Speichern direkt über den NavDisplay-Fallback; BackHandler blockiert es während Save. Diese direkte Rückkehr benötigt keine Bildsession-Closing-Logik aus A4_01. Ein abgebrochenes Predictive Back verändert weder Stack noch Pop-Grund. Android-System-Back an der alleinigen Wurzel beendet weiterhin die Activity; Root-Schutz innerhalb der Operationen ist davon unabhängig.

Repository, Datenversorgung und Persistenz bleiben unverändert. Die vorhandene direkte Löschaktion bleibt erhalten. Bildauswahl, Kamera, Galerie, Bildsession, Swipe, Löschbestätigung, Undo und ReadModel werden nicht ergänzt. Der Schwerpunkt bleibt Navigation, Entry-Zustände, Adapter-Verantwortung und Save-/Cancel-Rücknavigation.

BackStackOperationsTest prüft unabhängige Besuche, Key-Serialisierung, Root-Schutz und Logging. AppNavigationTest verwendet isolierte Repository-Ports für Create/Edit, Save/Cancel/Back, fehlgeschlagenes Save mit Retry, Busy-Guards, Snackbar-Queue, Host-Eindeutigkeit, Insets, IME, wertgleiche restaurierte Keys und verspätete Closing-Effects sowie Predictive-Back-Abbruch/-Abschluss. Die Key-Serialisierung und der Provider-Test ersetzen keinen vollständigen Prozess-Tod mit Wiederherstellung; dieser bleibt separat auf einem Gerät zu prüfen.
