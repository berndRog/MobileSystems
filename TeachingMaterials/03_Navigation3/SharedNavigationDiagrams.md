# Shared Navigation: Architektur- und Ablaufdiagramme

**AP 7b.3: gemeinsame Helfer sowie Single- und Multiple-Variante sind implementiert. Aktuelle Modulprüfungen und offene Befunde stehen in SharedNavigationValidation7b3.md.**

Basis: `c458552e`. Die Diagramme beschreiben den vorgesehenen Shared-Zustand. Gemeinsame Helfer liegen seit AP 7b.1 und Single-Komponenten seit AP 7b.2 in Shared; Multiple ist seit AP 7b.3 ebenfalls implementiert. Alle UI- und Navigationskomponenten sind blau dargestellt. [Vollständige Entwürfe](SharedNavigationCodeExamples.md), [Verträge und Belege](SharedNavigationDesign.md).

## 1 – Gesamtarchitektur Shared und Anwendungen

```mermaid
flowchart LR
   subgraph APP[Anwendung]
      K[NavigationKeys / Reihenfolge]
      A[AppNavigation / Koin / Snackbar]
      F[Adapter / ViewModels / Effects]
      K --> A
      A <--> F
   end
   subgraph SHARED[Shared]
      S[Single-Variante]
      M[Multiple-Variante]
      H[BackStackOperations / Animationen / PopReason]
      S --> H
      M --> H
   end
   A --> S
   A --> M
   classDef nav fill:#dbeafe,stroke:#2563eb,color:#111827
   class K,A,F,S,M,H nav
   style APP fill:#eff6ff,stroke:#2563eb
   style SHARED fill:#eff6ff,stroke:#2563eb
```

Eine konkrete Anwendung verwendet ihre passende Variante, nicht gleichzeitig beide Varianten.

## 2 – Package- und Komponentenstruktur

```mermaid
flowchart LR
   N[shared.ui.navigation] --> H[BackStackOperations / NavigationAnimations / PopReason]
   N --> S[single]
   N --> M[multiple]
   S --> SC[SingleNavigationState / SingleNavigator / SingleNavDisplay]
   M --> MC[MultiNavigationState / MultiNavigator / MultiNavDisplay]
   M --> E[NavigationEntries / RememberNavKey / TopLevelKey / AppBottomNavigation]
   classDef nav fill:#dbeafe,stroke:#2563eb,color:#111827
   class N,H,S,M,SC,MC,E nav
```

Keine gemeinsame State-/Navigator-Basisklasse.

## 3 – Single Backstack: implementiert AP 7b.2

```mermaid
flowchart LR
   A[App: startKey] --> F[rememberSingleNavigationState]
   F --> S[SingleNavigationState]
   N[SingleNavigator] -->|Guard und Mutation| S
   S -->|schreibgeschützter Stack| D[SingleNavDisplay]
   P[App EntryProvider] --> D
   D --> R[Root]
   R --> V1[Besuch 1]
   V1 --> V2[Besuch 2: aktiv]
   classDef nav fill:#dbeafe,stroke:#2563eb,color:#111827
   class A,F,S,N,D,P,R,V1,V2 nav
```

## 4 – Multiple Backstacks: implementiert AP 7b.3

```mermaid
flowchart LR
   A[App: geordnete TopLevelKeys] --> F[rememberMultiNavigationState]
   F --> S[MultiNavigationState / ausgewählter Key]
   S --> P[People-Historie]
   S --> C[Cars-Historie]
   S --> T[TDrives-Historie]
   N[MultiNavigator] -->|Owner und Visit prüfen| S
   S --> E[NavigationEntries]
   E --> D[MultiNavDisplay]
   classDef nav fill:#dbeafe,stroke:#2563eb,color:#111827
   class A,F,S,P,C,T,N,E,D nav
```

Drei Bereiche illustrieren A5_02. A5_11/A5_12 verwenden dieselbe Technik mit zwei Bereichen.

## 5 – Getrennte Backstacks und Decorators

```mermaid
flowchart LR
   S[Statische Reihenfolge aller Stacks] --> A[Start-Stack + eigene Decorators]
   S --> B[Ausgewählter Stack + eigene Decorators]
   S --> C[Weiterer inaktiver Stack + eigene Decorators]
   A --> P[Start-Präfix]
   B --> V[Sichtbare Auswahl]
   C --> R[Saveable State und Stores erhalten]
   P --> D[NavDisplay: Präfix + Auswahl]
   V --> D
   classDef nav fill:#dbeafe,stroke:#2563eb,color:#111827
   class S,A,B,C,P,V,R,D nav
```

Jeder Stack erhält dauerhaft seinen SaveableStateHolder- und ViewModelStore-Decorator. Beim ausgewählten Start-Stack wird kein zusätzliches Präfix angehängt. Inaktive Screens müssen nicht dauerhaft komponiert sein.

## 6 – ViewModelStore-Lebensdauer

```mermaid
sequenceDiagram
   box rgb(219,234,254) UI und Navigation
      participant A as AppNavigation
      participant D as Decorator / Display
      participant E as Detail-Entry
      participant V as Entry-ViewModel
   end
   A->>D: Liste und neuen Besuch bereitstellen
   D->>E: Entry mit eigenem Store
   E->>V: koinViewModel im Entry
   A->>D: Besuch verdecken / anderen Tab auswählen
   D->>D: Store und Saveable State erhalten
   A->>D: akzeptierter Pop
   D->>E: ausgehende Transition
   D->>V: Store freigeben nach endgültiger Entnahme
   A->>D: neuer Besuch mit neuer entryId
   D->>V: neue Instanz in neuem Store
```

Listen-ViewModels bleiben oberhalb des Displays und gehören nicht dem einzelnen Detailbesuch.

## 7 – Save und Cancel

```mermaid
sequenceDiagram
   box rgb(219,234,254) UI und Navigation
      participant F as Fachliches ViewModel
      participant A as Adapter / AppNavigation
      participant N as Varianten-Navigator
      participant D as Display
   end
   F->>F: Save oder Cancel fachlich verarbeiten
   F-->>A: Closing-Effect nach Abschluss
   A->>N: navigateBack mit Visit und ggf. Owner
   N->>N: Aktivität / Owner / Root prüfen
   alt akzeptiert
      N->>N: PopReason setzen und Pop
      N-->>D: geänderter Zustand
      D->>D: SAVE- oder CANCEL-Transition
   else veraltet oder verdeckt
      N-->>A: false; keine Zustandsänderung
   end
```

Die Animation führt keine Persistenz, Bildbereinigung oder fachlichen Aktionen aus. News-Save kann weiterhin ohne Pop offen bleiben.

## 8 – System Back über Tabgrenzen

```mermaid
flowchart LR
   B[System Back] --> R[MultiNavigator: PopReason CANCEL]
   R --> Q{Ausgewählter Stack über Root?}
   Q -->|ja| P[Nur diesen Stack poppen]
   Q -->|nein| T{Anderer als Start-Tab?}
   T -->|ja| S[Start-Tab auswählen; alle Historien erhalten]
   T -->|nein| X[false: vorhandenes Activity-Exit-Verhalten]
   classDef nav fill:#dbeafe,stroke:#2563eb,color:#111827
   class B,R,Q,P,T,S,X nav
```

SingleNavigator besitzt keine Tab-Regel und ändert den PopReason an der Root nicht. NavDisplay kann an einer einzelnen Root-Szene den Callback unaufgerufen lassen; reguläres Activity-Back bleibt wirksam.

## 9 – Predictive Back

```mermaid
sequenceDiagram
   box rgb(219,234,254) UI und Navigation
      participant G as Android-Geste
      participant D as NavDisplay / vorherige Szene
      participant A as Aktiver Entry
      participant N as Back-Verarbeitung
   end
   G->>D: Geste beginnen
   D->>D: vorige Szene als Vorschau zeigen
   D-->>A: aktiver Key bleibt unverändert
   alt Geste abgebrochen
      G->>D: Vorschau zurücknehmen
      D->>D: kein Pop / kein Tabwechsel
   else Geste abgeschlossen
      G->>N: abgeschlossener Back
      N->>N: bestehender Feature-Handler oder System-Back-Callback
      N-->>D: fachliches Closing und akzeptierte Navigation
   end
```

Der bestehende fachliche BackHandler hat weiterhin seine Verantwortung. Ein bloß sichtbarer Vorschau-Entry wird nicht als aktive Destination behandelt und startet in A5_10 keinen Listen-Read.

## 10 – Serialisierung und Wiederherstellung

```mermaid
flowchart LR
   K[App: konkrete serialisierbare Keys] --> S[NavKeySerializer der Android-Bibliothek]
   S --> B[Saved State: Klassenname und Key-Daten]
   B --> R[Konkreter App-Serializer]
   R --> H[Alle NavBackStacks]
   R --> T[Typisierte Top-Level-Auswahl]
   T --> C{Key in aktueller Konfiguration?}
   C -->|ja| V[Auswahl verwenden]
   C -->|lesbar aber unzulässig| F[Erster konfigurierter Key]
   H --> G[Owner- und Visit-Guards bleiben]
   classDef nav fill:#dbeafe,stroke:#2563eb,color:#111827
   class K,S,B,R,H,T,C,V,F,G nav
```

Beschädigte Daten oder fehlende Key-Klassen werfen weiterhin Fehler. StateRestorationTester ist kein vollständiger Process-Death-Nachweis. ViewModels und Paging-Seiten sind nicht allein durch den gespeicherten Backstack dauerhaft persistiert.

## 11 – Technische und fachliche Navigation

```mermaid
flowchart LR
   subgraph APP[Anwendung: fachlich]
      U[Benutzeraktion]
      V[ViewModel: Validierung / Persistenz / Bildsession]
      E[Navigationseffect]
      A[Adapter / AppNavigation]
      U --> V --> E --> A
      A --> R[Aktivierung: app-spezifischer Read bei A5_10]
   end
   subgraph SHARED[Shared: technisch]
      N[SingleNavigator oder MultiNavigator]
      S[State / Owner / Visit / Root]
      D[Display / Decorators / Transitionen]
      N --> S --> D
   end
   A -->|Callback mit Key und ggf. Owner| N
   D -->|aktiver Entry| A
   classDef nav fill:#dbeafe,stroke:#2563eb,color:#111827
   class U,V,E,A,R,N,S,D nav
   style APP fill:#eff6ff,stroke:#2563eb
   style SHARED fill:#eff6ff,stroke:#2563eb
```

Shared erhält keine fachlichen ViewModels, ReadModels, Repositories, REST-Reads oder Snackbar-Actions. Scaffolds und BottomNavigation-Slots bleiben lokal.

## Zwischenstand AP 7b.1 (historisch)

```mermaid
flowchart LR
   subgraph APP[Alle fünf Referenzanwendungen]
      N[Lokaler Navigator]
      B[Lokaler internal-BackStackOperations-Helfer]
      D[Lokaler AppNavDisplay / AppTiming]
      S[Lokaler NavigationState]
      N --> B
   end
   subgraph SHARED[Shared: produktiv AP 7b.1]
      A[NavigationAnimations]
      P[PopReason]
      H[internal BackStackOperations]
      T[Gemeinsamer BackStackOperationsTest]
      T --> H
      A --> P
   end
   D --> A
   S --> P
   N --> P
   classDef nav fill:#dbeafe,stroke:#2563eb,color:#111827
   class N,B,D,S,A,P,H,T nav
   style APP fill:#eff6ff,stroke:#2563eb
   style SHARED fill:#eff6ff,stroke:#2563eb
```

Der lokale Navigator kann den Shared-internal-Helfer noch nicht aufrufen. Deshalb bleibt seine identische lokale Kopie bis AP 7b.2 bzw. AP 7b.3 bestehen. Die elf Diagramme oben bleiben Zielbilder des vollständigen Entwurfs; dieses zusätzliche Diagramm zeigt den tatsächlich implementierten Zwischenstand. [Prüfnachweise](SharedNavigationValidation7b1.md).

## Stand AP 7b.2 (historisch)

```mermaid
flowchart LR
   subgraph APP[A5_01 und A5_10]
      K[NavigationKeys: PeopleKey / PersonKey]
      A[AppNavigation: EntryProvider / Koin / Snackbar]
      T[AppTiming: animationDuration]
      F[Adapter / ViewModels / fachliches Closing]
      K --> A
      T --> A
      A <--> F
   end
   subgraph SHARED[Shared: produktiv]
      R[rememberSingleNavigationState: startKey]
      S[SingleNavigationState: lesbare Live-Ansicht]
      N[SingleNavigator: interne Mutation / Guards]
      D[SingleNavDisplay: Decorators / Back / Transitionen]
      H[BackStackOperations / NavigationAnimations / PopReason]
      R --> S
      N --> S
      S --> D
      N --> H
      D --> H
   end
   A --> R
   A --> N
   A -->|Dauer und EntryProvider| D
   D -->|aktiver Entry| F
   classDef nav fill:#dbeafe,stroke:#2563eb,color:#111827
   class K,A,T,F,R,S,N,D,H nav
   style APP fill:#eff6ff,stroke:#2563eb
   style SHARED fill:#eff6ff,stroke:#2563eb
```

Es gibt keine lokalen technischen Single-Kopien. Die drei Multiple-Anwendungen behalten bis AP 7b.3 ihre Variantenimplementierungen und internen Helper. Diagramme zu Ownern, Top-Level-Auswahl und Tabwechseln sind weiterhin Multiple-Zielbilder. Single-Restoration und Decorator-Lebensdauer sind mit Shared-TestKeys und zusätzlich echten App-Keys geprüft; kein vollständiger Process-Death-Nachweis. [Prüfungen](SharedNavigationValidation7b2.md).

## Aktueller Stand AP 7b.3: beide Varianten in Shared

```mermaid
flowchart LR
   subgraph APPS[Anwendungen: konkrete Keys und AppNavigation]
      SApps[A5_01 Room / A5_10 REST]
      MApps[A5_02 Room / A5_11 REST / A5_12 Paging]
      Features[Adapter / ViewModels / Effects / Snackbar]
   end
   subgraph SHARED[Shared: 13 technische Dateien]
      Single[SingleState / SingleNavigator / SingleNavDisplay]
      Multi[MultiState / MultiNavigator / MultiNavDisplay]
      Entries[NavigationEntries / Decorators je Historie]
      Selection[RememberNavKey / offener TopLevelKey]
      Bottom[AppBottomNavigation]
      Helpers[BackStackOperations / Animationen / PopReason]
      Multi --> Entries
      Multi --> Selection
      Multi --> Bottom
      Single --> Helpers
      Multi --> Helpers
   end
   SApps -->|startKey und Dauer| Single
   MApps -->|TopLevelKeys und Dauer| Multi
   SApps <--> Features
   MApps <--> Features
   classDef nav fill:#dbeafe,stroke:#2563eb,color:#111827
   class SApps,MApps,Features,Single,Multi,Entries,Selection,Bottom,Helpers nav
   style APPS fill:#eff6ff,stroke:#2563eb
   style SHARED fill:#eff6ff,stroke:#2563eb
```

Die Abläufe oben zu Owner/Visit, Start-Präfix, Save/Cancel, Predictive Back und Restoration beschreiben jetzt die implementierte gemeinsame Multiple-Technik. Historische Zwischenstände bleiben ausdrücklich markiert. [Aktuelle Prüfergebnisse](SharedNavigationValidation7b3.md).
