# MVI und StateFlow

Referenz: A5_01_PeopleRoom3 und A5_10_PeopleRetrofit.

Der Editor ist in A4_01, A5_01 und A5_10 gleich. Die Liste liest in A4_01 noch über das Repository, ab A5_01 über ein ReadModel. Der [Folienentwurf zu Result, EditorMode und Use Cases](Slides_Android5_58_63_ResultEditor_ger.md) zeigt den aktuellen Code.

PeopleIntent ist der zentrale Einstieg. PeopleViewModel hält den unveränderlichen PeopleUiState in einem privaten MutableStateFlow und veröffentlicht ihn als StateFlow. In A5_10 verwenden Read und RetryLoad dieselbe Funktion. Ein neuer Abruf bricht den laufenden ab. Öffnen einer Person und Snackbar-Meldungen sind einmalige Effects.

isLoading und loadFailure gehören zum UiState. Navigation und Rückfragen sind Effects. Der Adapter sammelt Zustand mit collectAsStateWithLifecycle und Effects mit EffectHandler. Das ViewModel kennt keine Compose- oder Navigationstechnik.

Intents, UiStates, ViewModel, Adapter und EffectDispatcher stehen im Projekt [A5_10](../../A5_10_PeopleRetrofit/readme510_ger.md). Die [Diagramme](../05_Retrofit/Diagrams.md) zeigen, wie ein neuer Abruf den laufenden ersetzt.

Tests: PeopleReadValidationTest prüft konkurrierende Abrufe und das Neuladen nach dem Löschen. PeopleViewModelSwipeTest prüft Rückfrage und Löschen. Weitere Quellen: [SourceIndex](../SourceIndex.md).

A5_10 enthält keine künstlichen Wartezeiten. AppTiming legt dort nur die Dauer der Animationen fest. Tests halten laufende Requests mit CompletableDeferred an.

Übergang von Kapitel 2 nach 3: [Von A2_04 nach A3_01](Uebergang_A2_04_A3_01_ger.md) erklärt für Studierende, wie sich UiState, Intents und Formular ändern und warum.
