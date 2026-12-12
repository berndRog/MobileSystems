# MVI und StateFlow

Referenz: A5_10_PeopleRetrofit, AP 6f.2b.1. Status: Vorläufig dokumentiert.

PeopleIntent ist der zentrale Einstieg. PeopleViewModel hält den immutable PeopleUiState hinter einer privaten MutableStateFlow und veröffentlicht StateFlow. Read und RetryLoad verwenden dieselbe Leseoperation. CancelRead beendet einen überholten Abruf. Create/Detail und Snackbar-Nachrichten bleiben einmalige Effects.

isLoading und loadFailure sind persistenter UI-Zustand; Navigation und Bestätigungsaktionen sind Effects. Der Adapter sammelt Zustand mit collectAsStateWithLifecycle und Effects mit EffectHandler. Das ViewModel kennt keine Compose- oder Navigationstechnik.

Die vollständigen Intents, UiStates, ViewModel-, Adapter- und EffectDispatcher-Beispiele stehen in [CodeExamples](../05_Retrofit/CodeExamples.md). [Read-Abbruch und Konkurrenz](../05_Retrofit/Diagrams.md) zeigen die Job-Zuordnung.

Tests: PeopleViewModelLoadTest verwendet kontrollierte Gates, Cancellation und NonCancellable-Antworten. PeopleViewModelSwipeTest unterscheidet Delete-Fehler von nachfolgendem Read-Fehler. Weitere Quellen: [SourceIndex](../SourceIndex.md).

REST-Lese- und Schreiboperationen enthalten keine künstlichen Wartezeiten. AppTiming ist ausschließlich für Navigationstransitionen zuständig; die fachlichen ViewModels erhalten keinen Timing-Parameter. Tests koordinieren laufende Requests mit kontrollierten Gates.
