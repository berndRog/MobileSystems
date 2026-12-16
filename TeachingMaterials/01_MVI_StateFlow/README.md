# MVI und StateFlow

Referenz: A5_01_PeopleRoom3 nach AP 11.7 und A5_10_PeopleRetrofit nach AP 11.9.

Der Editor ist in A4_01, A5_01 und A5_10 gleich. Der [Folienentwurf zu Result, EditorMode und Use Cases](Slides_Android5_58_63_ResultEditor_ger.md) zeigt den aktuellen Code. Die Berichte zu AP 10.2j in diesem Verzeichnis beschreiben frühere Entwicklungsstände mit Closing und Bildsession.

PeopleIntent ist der zentrale Einstieg. PeopleViewModel hält den unveränderlichen PeopleUiState in einem privaten MutableStateFlow und veröffentlicht ihn als StateFlow. In A5_10 verwenden Read und RetryLoad dieselbe Funktion. Ein neuer Abruf bricht den laufenden ab. Öffnen einer Person und Snackbar-Meldungen sind einmalige Effects.

isLoading und loadFailure gehören zum UiState. Navigation und Rückfragen sind Effects. Der Adapter sammelt Zustand mit collectAsStateWithLifecycle und Effects mit EffectHandler. Das ViewModel kennt keine Compose- oder Navigationstechnik.

Die vollständigen Intents, UiStates, ViewModel-, Adapter- und EffectDispatcher-Beispiele stehen in [CodeExamples](../05_Retrofit/CodeExamples.md). Die [Diagramme](../05_Retrofit/Diagrams.md) zeigen, wie ein neuer Abruf den laufenden ersetzt.

Tests: PeopleReadValidationTest prüft konkurrierende Abrufe und das Neuladen nach dem Löschen. PeopleViewModelSwipeTest prüft Rückfrage und Löschen. Weitere Quellen: [SourceIndex](../SourceIndex.md).

A5_10 enthält keine künstlichen Wartezeiten. AppTiming legt dort nur die Dauer der Animationen fest. Tests halten laufende Requests mit CompletableDeferred an.
