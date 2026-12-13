# Room und Retrofit anhand A5_01 und A5_10

Sprachstand AP 8b: Deutsche Kommentare, unveränderte Nicht-Kommentar-Tokens; Basis `088ff8ed`, noch nicht committed. Die folgenden vollständigen Beispiele und SHA-256-Werte entsprechen den aktuellen Quelldateien. Historische Testergebnisse bleiben in ihren jeweiligen Prüfberichten erhalten. [Sprachprüfung](../10_Testing/LanguageConsolidationValidation_ger.md).

Stand: AP 6f.2b.1 auf Basis von 0215d168. A5_01 wurde ausschließlich gelesen; seine Tests wurden hier nicht erneut ausgeführt.

| Thema | A5_01 Room | A5_10 Retrofit |
|---|---|---|
| Datenquelle | IPersonDao | IPersonWebservice |
| Lesen | `Flow<Result<List<PersonListItem>>>` | `suspend selectListItems(): Result<List<PersonListItem>>` |
| Mapping | lokales PersonDto → PersonListItem | Remote-PersonDto → PersonListItem |
| Schreiben | Repository → DAO | Repository → HTTP |
| Aktualisierung | Room-Invalidierung | expliziter erneuter Read |
| UI-State | StateFlow im ViewModel | StateFlow im ViewModel |
| Initiales Laden | init startet DAO-Collection | Adapteraktivierung sendet Read; kein VM-init-Read |
| Nach Save | laufende Room-Collection erhält Änderung | Pop aktiviert Liste; neuer GET |
| Nach Delete | DAO-Invalidierung | Delete-Erfolg startet neuen GET |
| Navigation | Single Backstack | dieselbe Single-Backstack-Technik |

```mermaid
flowchart LR
   subgraph ROOM[A5_01]
      D[DAO / Room] --> RF[Flow / ReadModel]
      RF --> RV[PeopleViewModel / UiState]
      RP[Repository] --> D
   end
   subgraph REST[A5_10]
      A[API / Webservice] --> RR[One-Shot ReadModel]
      RR --> V[PeopleViewModel / UiState]
      P[Repository] --> A
      ACT[aktive Destination] -->|Read| V
      V -->|expliziter GET| RR
   end
   RV --> C[Compose]
   V --> C
   classDef ui fill:#dbeafe,stroke:#2563eb
   classDef data fill:#dcfce7,stroke:#16a34a
   classDef domain fill:#fee2e2,stroke:#dc2626
   class C,RV,V,ACT ui
   class D,RF,RP,A,RR,P data
```

## Lesen, initiales Laden und Aktualisierung: vollständige Quellen

A5_10 führt REST-Operationen ohne künstliche Wartezeiten aus. AppTiming konfiguriert dort nur Navigationstransitionen und wird nicht in ViewModels injiziert. Laufende Requests werden in Tests durch Gates kontrolliert. Die unveränderten A5_01-Auszüge enthalten noch Demonstrationsverzögerungen; diese sind kein notwendiger Bestandteil der Room-Architektur. A5_01 wird in diesem Arbeitspaket nicht geändert.

Die folgenden Dateien stehen jeweils paarweise gegenüber. Im vollständigen Listen-ViewModel ist die Initialisierung sichtbar; im Repository der tatsächliche Schreibpfad. Die beiden Varianten werden bewusst nicht durch eine künstliche Flow-Schnittstelle vereinheitlicht.

## ReadModel-Port – A5_01_PeopleRoom3

Projekt: A5_01_PeopleRoom3
Pfad: [src/main/java/de/rogallab/mobile/domain/readmodels/IPersonReadModel.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/domain/readmodels/IPersonReadModel.kt)
Beschreibung/Lernziel: Room-Reaktivität und explizite REST-Aktualisierung am tatsächlichen Quellcode vergleichen.
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `bff23b6d95e69a8fb38433173135a130265f2fa313f973ffbe132cf4119ae6d6`. Noch nicht committed.

```kotlin
package de.rogallab.mobile.domain.readmodels

import kotlinx.coroutines.flow.Flow

/** Lesender Port für geordnete Anzeigeprojektionen und beobachtbare Ladefehler */
interface IPersonReadModel {
   // Room-Änderungen erzeugen neue Listenwerte; Konsumenten entscheiden über die Fehlerdarstellung.
   fun observeListItems(): Flow<Result<List<PersonListItem>>>
}

/*
 * Didaktik und Lernziele
 *
 * Das ReadModel liefert genau die Daten für die Personenliste.
 * Flow beschreibt mehrere Ergebnisse über die Zeit; Result beschreibt Erfolg
 * oder Fehler eines Ergebnisses. Schreiboperationen gehören zum Repository.
 */
```

## ReadModel-Port – A5_10_PeopleRetrofit

Projekt: A5_10_PeopleRetrofit
Pfad: [src/main/java/de/rogallab/mobile/domain/readmodels/IPersonReadModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/readmodels/IPersonReadModel.kt)
Beschreibung/Lernziel: Room-Reaktivität und explizite REST-Aktualisierung am tatsächlichen Quellcode vergleichen.
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `416598dfd70bd2cbb39945474bf936fc862c5167c1395d49baeeb1276686e5cf`. Noch nicht committed.

```kotlin
package de.rogallab.mobile.domain.readmodels

interface IPersonReadModel {
   suspend fun selectListItems(): Result<List<PersonListItem>>
}

/*
 * Didaktik und Lernziele
 *
 * Retrofit liest einmal pro Aufruf. Der reaktive UiState gehört dem ViewModel.
 * Room verwendet dagegen weiterhin beobachtbare Abfragen.
 */
```

## ReadModel – A5_01_PeopleRoom3

Projekt: A5_01_PeopleRoom3
Pfad: [src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt)
Beschreibung/Lernziel: Room-Reaktivität und explizite REST-Aktualisierung am tatsächlichen Quellcode vergleichen.
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `8973146181433bb053ae8be923e98edd70bf3015f11518d12c295da231adf725`. Noch nicht committed.

```kotlin
package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.data.IPersonDao
import de.rogallab.mobile.data.local.dtos.PersonDto
import de.rogallab.mobile.data.mapping.toPersonListItem
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlin.coroutines.cancellation.CancellationException

/**
 * Geordnete DAO-Zeilen ohne separat gespeicherten Bestand auf die Anzeige projizieren.
 * Erfolgreiche Schreibzugriffe werden durch Room-Invalidierung der beobachteten Abfrage sichtbar.
 */
class PersonReadModel(
   private val _personDao: IPersonDao,
   private val _dispatcherIo: CoroutineDispatcher,
) : IPersonReadModel {

   // Das Mapping läuft vor flowOn auf dem injizierten Dispatcher.
   override fun observeListItems(): Flow<Result<List<PersonListItem>>> =
      _personDao.observeAll()
         .map { dtos -> Result.success(dtos.map(PersonDto::toPersonListItem)) }
         .flowOn(_dispatcherIo)
         // Eine fehlgeschlagene Collection liefert Result.failure; Retry startet eine neue Collection.
         .catch { throwable ->
            if (throwable is CancellationException) throw throwable
            emit(Result.failure(throwable))
         }

}

/*
 * Didaktik und Lernziele
 *
 * Die Leseseite erzeugt PersonListItem direkt aus den Room-Daten.
 * Flow transportiert Datenänderungen zur Liste, ohne dass Compose SQL kennen muss.
 * map erzeugt die Projektionen, flowOn verschiebt die vorgelagerte Verarbeitung,
 * catch macht Ladefehler sichtbar. Cancellation beendet die Collection unverändert.
 */
```

## ReadModel – A5_10_PeopleRetrofit

Projekt: A5_10_PeopleRetrofit
Pfad: [src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt)
Beschreibung/Lernziel: Room-Reaktivität und explizite REST-Aktualisierung am tatsächlichen Quellcode vergleichen.
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `5199a8161bcc6f3ca0cc602a9e16cd7f6abdf77e008db71c916ba5191dbdcf0d`. Noch nicht committed.

```kotlin
package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.data.remote.dtos.PersonDto
import de.rogallab.mobile.data.mapping.toPersonListItem
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.resultOf

class PersonReadModel(
   private val _webservice: IPersonWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : IPersonReadModel {
   override suspend fun selectListItems(): Result<List<PersonListItem>> =
      resultOf(
         block = {
            // Die bisherige Sortierung nach Nach-/Vorname ohne Groß-/Kleinschreibung erhalten.
            _webservice.getAll()
               .sortedWith(
                  compareBy<PersonDto> { it.lastName.lowercase() }
                     .thenBy { it.firstName.lowercase() },
               )
               .map { it.toPersonListItem() }
         },
         mapException = _networkExceptionMapper::map,
      )
}

/*
 * Didaktik und Lernziele
 *
 * Ein Read liefert genau die Antwort eines REST-Aufrufs.
 * Remote-DTOs werden direkt auf ListItems projiziert.
 * Es gibt keinen fachlichen Bestand, Flow oder eigenen CoroutineScope.
 * resultOf reicht Cancellation weiter; der Mapper klassifiziert Netzwerkfehler.
 */
```

## Listen-ViewModel einschließlich initialem Laden und Delete – A5_01_PeopleRoom3

Projekt: A5_01_PeopleRoom3
Pfad: [src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt)
Beschreibung/Lernziel: Room-Reaktivität und explizite REST-Aktualisierung am tatsächlichen Quellcode vergleichen.
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `dc7ea84864656d986bfb75d1208568b36181b5edad89eb4383af2c15b6e95572`. Noch nicht committed.

```kotlin
package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.usecases.PersonUcDelete
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/**
 * Beobachtet Anzeigeprojektionen und koordiniert Retry und bestätigtes Löschen.
 * ReadModel verwaltet die Abfrageprojektion; Delete-Use-Case verwaltet Zeilen- und Datei-Cleanup.
 * Listenfehler sind persistenter State, keine flüchtigen Fehler-Effects.
 */
class PeopleViewModel(
   private val _readModel: IPersonReadModel,
   private val _personUcDelete: PersonUcDelete,
   private val _stringProvider: IStringProvider,
   private val _effectDelegate: EffectDelegate<PeopleEffect>,
   private val _timing: AppTiming = AppTiming(),
) : ViewModel(), IEffectSource<PeopleEffect> by _effectDelegate {

   // Meldungen vorbereiten, ohne Coroutine oder Effect-Transport der Operation zu ändern.
   private val _effects = EffectDispatcher<PeopleEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { PeopleEffect.ShowError(it) },
      _messageEffect = { PeopleEffect.ShowMessage(it) },
      _tag = TAG,
   )

   private val _stateFlow = MutableStateFlow(PeopleUiState())
   val stateFlow: StateFlow<PeopleUiState> = _stateFlow.asStateFlow()
   private var _observeJob: Job? = null

   init {
      observePeople()
   }

   // Listenaktionen in Beobachtungs-, Bestätigungs- oder Navigationsanforderungen übersetzen.
   fun onIntent(intent: PeopleIntent) {
      Alog.d(TAG, "intent: $intent")
      when (intent) {
         PeopleIntent.RetryLoad ->
            if (!_stateFlow.value.isLoading && _stateFlow.value.loadFailure != null) {
               observePeople()
            }
         PeopleIntent.Create -> _effects.launchEmit(PeopleEffect.NavigateTo(null))
         is PeopleIntent.Detail -> _effects.launchEmit(PeopleEffect.NavigateTo(intent.personId))
         is PeopleIntent.RequestRemove -> requestRemove(intent.personId)
         is PeopleIntent.ConfirmRemove -> confirmRemove(intent.personId)
      }
   }

   // Ladefehler vor dem Abbruch seines Collectors veröffentlichen. Retry wartet zuerst
   // auf dessen Cleanup, damit zwei Room-Beobachtungen nicht überlappen.
   private fun observePeople() {
      val previousJob = _observeJob

      // Den Versuch markieren, bevor ein weiterer Retry-Intent eintreffen kann.
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }

      _observeJob = viewModelScope.launch {

         // Warten, bis der vorherige Collector seine Bereinigung abgeschlossen hat
         previousJob?.cancelAndJoin()
         currentCoroutineContext().ensureActive()

         try {

            delay(_timing.delayRead)

            _readModel.observeListItems().collect { result: Result<List<PersonListItem>> ->
               // Nach Abbruch dieses Collectors eintreffende Emissionen ignorieren.
               currentCoroutineContext().ensureActive()

               result
                  .onSuccess { items: List<PersonListItem> ->
                     _stateFlow.update {
                        it.copy(listItems = items, isLoading = false, loadFailure = null)
                     }
                  }
                  .onFailure { throwable ->
                     if (throwable is CancellationException) throw throwable
                     _stateFlow.update {
                        it.copy(isLoading = false,
                           loadFailure = _stringProvider.getString(R.string.error_people_observe))
                     }
                     // Diese fehlgeschlagene Beobachtung beenden. Erhaltene Items werden nicht entfernt;
                     // Retry erzeugt nach Abschluss von cancelAndJoin eine neue Collection.
                     currentCoroutineContext().cancel()
                     currentCoroutineContext().ensureActive()
                  }
            }
         }
         catch (e: CancellationException) { throw e }

         catch (e: Exception) {
            // Sicherstellen, dass die Coroutine noch aktiv ist.
            currentCoroutineContext().ensureActive()
            _stateFlow.update {
               it.copy(isLoading = false,
                  loadFailure = _stringProvider.getString(R.string.error_people_observe))
            }
         }
      }
   }

   // Anzeigetext aus der Projektion auflösen, dann eine Action-Snackbar anfordern.
   // Ihr Host-Callback sendet ConfirmRemove nur bei Auswahl der Action.
   private fun requestRemove(personId: String) {
      val item = findPerson(personId) ?: return
      viewModelScope.launch {
         val message = _stringProvider.getString(
            R.string.message_person_remove_confirm,
            item.fullName,
         )
         val actionLabel = _stringProvider.getString(R.string.action_confirm)
         _effects.emit(PeopleEffect.ConfirmRemove(message, actionLabel, item.id))
      }
   }

   // Namen der Projektion für Feedback erhalten, zum Löschen aber nur die ID übergeben.
   // Der Use Case lädt aktuelle Zeile und Bildpfad vor dem Löschen erneut.
   private fun confirmRemove(personId: String) {
      val item = findPerson(personId) ?: return
      viewModelScope.launch {

         try {
            delay(_timing.delayWrite)

            _personUcDelete(item.id).getOrThrow()

            // Sicherstellen, dass die Coroutine noch aktiv ist.
            currentCoroutineContext().ensureActive()

            // Eine Erfolgsmeldung senden.
            _effects.showMessage(R.string.message_person_removed, item.fullName)
         }

         // Kooperative Coroutine-Cancellation erhalten.
         catch(e: CancellationException) { throw e }

         // Result-Fehler und direkt geworfene Exceptions behandeln.
         catch(e: Exception) {
            if (e is CancellationException) throw e
            currentCoroutineContext().ensureActive()

            _effects.showError(R.string.error_person_remove, e)
         }
      }
   }

   // Eine Zeilenaktion kann ihr Listenelement überleben; Abwesenheit melden, statt blind zu löschen.
   private fun findPerson(personId: String): PersonListItem? {
      val item = _stateFlow.value.listItems.find { it.id == personId }
      if (item == null) _effects.launchShowMessage(R.string.error_person_not_found)
      return item
   }



   companion object { private const val TAG = "<-PeopleViewModel" }
}

/*
 * Didaktik und Lernziele
 *
 * PeopleViewModel beobachtet PersonListItem-Projektionen statt Formularen.
 * Room-Änderungen werden über das ReadModel in neue Listenwerte überführt.
 * Der UiState unterscheidet Laden, persistenten Fehler und verfügbaren Inhalt.
 *
 * Retry setzt den Ladeguard synchron und wartet mit cancelAndJoin auf das Ende
 * der vorherigen Collection. Result.failure und direkt geworfene Exceptions
 * führen zur Fehlerdarstellung; Cancellation wird weitergegeben.
 *
 * Swipe fordert zunächst ConfirmRemove an. Adapter und Navigation reichen die
 * Anforderung zur Snackbar. Nur deren Action löst den Bestätigungs-Intent aus.
 * Der Delete-Use-Case erhält eine ID und lädt den aktuellen Datensatz nach.
 * Die nächste Room-Emission aktualisiert die Liste nach erfolgreicher Löschung.
 *
 * EffectDispatcher versendet Meldungen und Navigation. Übergebene Fehlerursachen
 * werden dort protokolliert; persistente Ladefehler werden hier nur im State abgebildet.
 * Dieses ViewModel besitzt keine Formular- oder Bildbearbeitungssession.
 */
```

## Listen-ViewModel einschließlich initialem Laden und Delete – A5_10_PeopleRetrofit

Projekt: A5_10_PeopleRetrofit
Pfad: [src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt)
Beschreibung/Lernziel: Room-Reaktivität und explizite REST-Aktualisierung am tatsächlichen Quellcode vergleichen.
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `69d5bc624778dd042bed21b04bfdedc8e115dd9be64f9ebb3a6be593c7f0bff4`. Noch nicht committed.

```kotlin
package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.usecases.PersonUcDelete
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.ui.network.userMessageOr
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

// Den reaktiven Listen-UiState verwalten; REST-Reads selbst sind One-Shot-Operationen.
class PeopleViewModel(
   private val _readModel: IPersonReadModel,
   private val _personUcDelete: PersonUcDelete,
   private val _stringProvider: IStringProvider,
   private val _effectDelegate: EffectDelegate<PeopleEffect>,
) : ViewModel(), IEffectSource<PeopleEffect> by _effectDelegate {

   // Meldungen vorbereiten, ohne Coroutine oder Effect-Transport der Operation zu ändern.
   private val _effects = EffectDispatcher<PeopleEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { PeopleEffect.ShowError(it) },
      _messageEffect = { PeopleEffect.ShowMessage(it) },
      _tag = TAG,
   )

   private val _stateFlow = MutableStateFlow(PeopleUiState())
   val stateFlow: StateFlow<PeopleUiState> = _stateFlow.asStateFlow()
   private var _readJob: Job? = null

   fun onIntent(intent: PeopleIntent) {
      Alog.d(TAG, "intent: $intent")
      when (intent) {
         PeopleIntent.Read,
         PeopleIntent.RetryLoad -> readPeople()
         PeopleIntent.CancelRead -> cancelRead()
         PeopleIntent.Create -> _effects.launchEmit(PeopleEffect.NavigateTo(null))
         is PeopleIntent.Detail -> _effects.launchEmit(PeopleEffect.NavigateTo(intent.personId))
         is PeopleIntent.RequestRemove -> requestRemove(intent.personId)
         is PeopleIntent.ConfirmRemove -> confirmRemove(intent.personId)
      }
   }

   private fun readPeople() {
      // Intents auf dem Main Thread ersetzen einen überholten Request, auch während des Ladens.
      _readJob?.cancel()
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }

      // Zuständigkeit vor der Ausführung zuweisen, auch bei sofort abgeschlossenem Read.
      val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
         try {
            currentCoroutineContext().ensureActive()

            val result = _readModel.selectListItems()
            currentCoroutineContext().ensureActive()
            val items = result.getOrThrow()
            _stateFlow.update { it.copy(listItems = items, loadFailure = null) }
         } catch (exception: CancellationException) {
            throw exception
         } catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            val fallback = _stringProvider.getString(R.string.error_people_observe)
            val message = exception.userMessageOr(fallback, _stringProvider)
            Alog.e(TAG, message, exception)
            // Die letzte erfolgreiche Liste erhalten; dauerhafte Lesefehler sind keine Effects.
            _stateFlow.update { it.copy(loadFailure = message) }
         }
      }
      _readJob = job
      job.invokeOnCompletion {
         // Wird auch ausgeführt, wenn Cancellation vor dem Start der Coroutine eintritt.
         if (_readJob === job) {
            _stateFlow.update { it.copy(isLoading = false) }
         }
      }
      job.start()
   }

   private fun cancelRead() {
      _readJob?.cancel()
      _readJob = null
      _stateFlow.update { it.copy(isLoading = false) }
   }

   // Ein Swipe fordert vor jeder Löschung eine Bestätigung an.
   private fun requestRemove(personId: String) {
      val item = findPerson(personId) ?: return
      viewModelScope.launch {
         val message = _stringProvider.getString(
            R.string.message_person_remove_confirm,
            item.fullName,
         )
         val actionLabel = _stringProvider.getString(R.string.action_confirm)
         _effects.emit(PeopleEffect.ConfirmRemove(message, actionLabel, item.id))
      }
   }

   // Die bestätigte Action übergibt nur die ID; der Use Case lädt die Person erneut.
   private fun confirmRemove(personId: String) {
      val item = findPerson(personId) ?: return
      viewModelScope.launch {

         try {


            _personUcDelete(item.id).getOrThrow()

            // Sicherstellen, dass die Coroutine noch aktiv ist.
            currentCoroutineContext().ensureActive()

            // Ein GET-Fehler wird unabhängig behandelt und darf nicht als Löschfehler gelten.
            readPeople()

            // Eine Erfolgsmeldung senden.
            _effects.showMessage(R.string.message_person_removed, item.fullName)
         }

         // Kooperative Coroutine-Cancellation erhalten.
         catch(e: CancellationException) { throw e }

         // Result-Fehler und direkt geworfene Exceptions behandeln.
         catch(e: Exception) {
            if (e is CancellationException) throw e
            currentCoroutineContext().ensureActive()

            val fallback = _stringProvider.getString(R.string.error_person_remove)
            val error = e.userMessageOr(fallback, _stringProvider)
            _effects.showError(error, e)
         }
      }
   }

   private fun findPerson(personId: String): PersonListItem? {
      val item = _stateFlow.value.listItems.find { it.id == personId }
      if (item == null) _effects.launchShowMessage(R.string.error_person_not_found)
      return item
   }

   companion object { private const val TAG = "<-PeopleViewModel" }
}

/*
 * Didaktik und Lernziele
 *
 * Der einzige fachliche Listenbestand liegt im immutable UiState.
 * Aktivierung und Retry verwenden denselben One-Shot Read, nicht einen Collector.
 * Job-Cancellation und ensureActive weisen verspätete Ergebnisse ab.
 * Nur der aktuelle Job darf isLoading zurücksetzen; auch Abbruch vor dem Start
 * gibt den Loading-Zustand zuverlässig frei. Es gibt keinen Ladeversuchszähler.
 * Delete-Erfolg startet einen eigenständigen Read. Dessen Fehler erhält ListItems
 * und wird nicht als fehlgeschlagene Löschung oder zusätzliche Snackbar behandelt.
 * EffectDispatcher, ursprüngliche Bestätigungs-ID und Schreibfehler bleiben erhalten.
 */
```

## Aktivierung und State-Collection – A5_01_PeopleRoom3

Projekt: A5_01_PeopleRoom3
Pfad: [src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt)
Beschreibung/Lernziel: Room-Reaktivität und explizite REST-Aktualisierung am tatsächlichen Quellcode vergleichen.
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `f1ebf1e9c5ec89baee7692b10881f5668e436c7352c101e9fe2c841a21d9c662`. Noch nicht committed.

```kotlin
package de.rogallab.mobile.ui.people.list.comp

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleUiState
import de.rogallab.mobile.ui.people.list.PeopleViewModel

/**
 * Verbindet Listen-Darstellungs-State und typisierte Effects mit Screen und Host-Callbacks.
 * AppNavigation verwaltet Navigation, Snackbar-State und Controller; dieses Scaffold deren Layout.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeopleAdapter(
   viewModel: PeopleViewModel,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onConfirmRemove: (String, String, String) -> Unit,
   onNavigateTo: (String?) -> Unit,
   modifier: Modifier = Modifier,
) {
   val tag = "<-PeopleAdapter"
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Diese State-Collection mit dem Lifecycle pausieren; das ViewModel behält seinen
   // State und verwaltet unabhängig den Job zur Room-Beobachtung.
   val peopleUiState: PeopleUiState
      by viewModel.stateFlow.collectAsStateWithLifecycle()
   val loadFailure = peopleUiState.loadFailure

   // Temporäre Effects während der Composition durch LaunchedEffect sammeln. Weiterleiten
   // an den Host weitergeben, statt Navigation oder Snackbar-Anfragen im UiState zu speichern.
   EffectHandler(viewModel.effects) { peopleEffect ->
      when (peopleEffect) {
         is PeopleEffect.ShowMessage -> onMessage(peopleEffect.message)
         is PeopleEffect.ShowError -> onError(peopleEffect.message)
         // Der Controller reiht die Action-Snackbar ein; deren Aktion sendet ConfirmRemove zurück.
         is PeopleEffect.ConfirmRemove -> onConfirmRemove(
            peopleEffect.message,
            peopleEffect.actionLabel,
            peopleEffect.personId,
         )
         is PeopleEffect.NavigateTo -> onNavigateTo(peopleEffect.personId)
      }
   }

   val activity = LocalActivity.current

   Scaffold(
      modifier = modifier.fillMaxSize(),
      containerColor = colorScheme.surface,
      topBar = {
         TopAppBar(
            navigationIcon = {
               IconButton(onClick = {
                  Alog.d(tag, "Exit Application")
                  activity?.finish()
               }) {
                  Icon(imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                     contentDescription = "Exit")
               }
            },
            title = { Text(text = stringResource(R.string.people_list)) }
         )
      },
      snackbarHost = {
         if (isActiveDestination) {
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.testTag("peopleSnackbarHost"))
         }
      },
      floatingActionButton = {
         ExtendedFloatingActionButton(
            modifier = Modifier
               .testTag("peopleCreateFab"),
            containerColor = colorScheme.secondary,
            onClick = { viewModel.onIntent(PeopleIntent.Create) },
            icon = {
               Icon(imageVector = Icons.Default.Add,
                  contentDescription = null)
            },
            text = { Text(text = stringResource(R.string.action_create)) },
         )
      },
   ) { innerPadding ->
      val contentModifier = Modifier.fillMaxSize()
         .padding(innerPadding).consumeWindowInsets(innerPadding)
      if (peopleUiState.isLoading) {
         Box(modifier = contentModifier, contentAlignment = Alignment.TopCenter) {
            CircularProgressIndicator(modifier = Modifier.size(64.dp))
         }
      } else if (loadFailure != null) {
         Column(
            modifier = contentModifier.padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
         ) {
            Text(text = loadFailure)
            Button(onClick = { viewModel.onIntent(PeopleIntent.RetryLoad) }) {
               Text(text = stringResource(R.string.action_retry))
            }
         }
      } else {
         PeopleScreen(
            people = peopleUiState.listItems,
            onDetail = { viewModel.onIntent(PeopleIntent.Detail(it)) },
            onDelete = { viewModel.onIntent(PeopleIntent.RequestRemove(it)) },
            modifier = contentModifier.padding(horizontal = 16.dp),
         )
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation besitzt SnackbarHostState, Controller und dessen CoroutineScope.
 * Der Adapter besitzt das Screen-Scaffold mit TopAppBar und SnackbarHost sowie FAB.
 * Nur der aktive Navigationseintrag komponiert einen Host für den gemeinsamen Zustand.
 * Material 3 koordiniert FAB-Position und Snackbar-Abstand.
 * innerPadding wird einmal angewendet und konsumiert; manuelle Abstandsformeln entfallen.
 * Loading und LoadFailure bleiben dauerhafte UiState-Darstellungen; Retry ist ein Intent.

 * Effects übergeben Meldungen und Navigation an Host-Callbacks. Der Screen rendert
 * Zustand und meldet Aktionen zurück, ohne Snackbar- oder Navigationsverwaltung.
 * Ein Scaffold ist ein Layout-Container und keine Architekturgrenze.
 */
```

## Aktivierung und State-Collection – A5_10_PeopleRetrofit

Projekt: A5_10_PeopleRetrofit
Pfad: [src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt)
Beschreibung/Lernziel: Room-Reaktivität und explizite REST-Aktualisierung am tatsächlichen Quellcode vergleichen.
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `a73a43189fdf07bb84a11ea963e40914876fc6322728c8335032ff5c414f5d2e`. Noch nicht committed.

```kotlin
package de.rogallab.mobile.ui.people.list.comp

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleUiState
import de.rogallab.mobile.ui.people.list.PeopleViewModel

// Listen-State und typisierte Effects mit Screen und Host-Callbacks verbinden.
// AppNavigation koordiniert die Snackbar; dieses Scaffold verwaltet ihr Layout.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeopleAdapter(
   viewModel: PeopleViewModel,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onConfirmRemove: (String, String, String) -> Unit,
   onNavigateTo: (String?) -> Unit,
   modifier: Modifier = Modifier,
) {
   val tag = "<-PeopleAdapter"
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Die UI-Collection folgt dem Lifecycle; Requests gehören dem ViewModel.
   val peopleUiState: PeopleUiState
      by viewModel.stateFlow.collectAsStateWithLifecycle()
   val loadFailure = peopleUiState.loadFailure

   // Nur die tatsächlich bestätigte Destinationsaktivierung startet einen Request, niemals Recomposition.
   DisposableEffect(viewModel, isActiveDestination) {
      if (isActiveDestination) viewModel.onIntent(PeopleIntent.Read)
      onDispose {
         if (isActiveDestination) viewModel.onIntent(PeopleIntent.CancelRead)
      }
   }

   // Temporäre Effects während der Composition durch LaunchedEffect sammeln. Weiterleiten
   // an den Host weitergeben, statt Navigation oder Snackbar-Anfragen im UiState zu speichern.
   EffectHandler(viewModel.effects) { peopleEffect ->
      when (peopleEffect) {
         is PeopleEffect.ShowMessage -> onMessage(peopleEffect.message)
         is PeopleEffect.ShowError -> onError(peopleEffect.message)
         // Der Controller reiht die Action-Snackbar ein; deren Aktion sendet ConfirmRemove zurück.
         is PeopleEffect.ConfirmRemove -> onConfirmRemove(
            peopleEffect.message,
            peopleEffect.actionLabel,
            peopleEffect.personId,
         )
         is PeopleEffect.NavigateTo -> onNavigateTo(peopleEffect.personId)
      }
   }

   val activity = LocalActivity.current

   Scaffold(
      modifier = modifier.fillMaxSize(),
      containerColor = colorScheme.surface,
      topBar = {
         TopAppBar(
            navigationIcon = {
               IconButton(onClick = {
                  Alog.d(tag, "Exit Application")
                  activity?.finish()
               }) {
                  Icon(imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                     contentDescription = "Exit")
               }
            },
            title = { Text(text = stringResource(R.string.people_list)) }
         )
      },
      snackbarHost = {
         if (isActiveDestination) {
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.testTag("peopleSnackbarHost"))
         }
      },
      floatingActionButton = {
         ExtendedFloatingActionButton(
            modifier = Modifier
               .testTag("peopleCreateFab"),
            containerColor = colorScheme.secondary,
            onClick = { viewModel.onIntent(PeopleIntent.Create) },
            icon = {
               Icon(imageVector = Icons.Default.Add,
                  contentDescription = null)
            },
            text = { Text(text = stringResource(R.string.action_create)) },
         )
      },
   ) { innerPadding ->
      val contentModifier = Modifier.fillMaxSize()
         .padding(innerPadding).consumeWindowInsets(innerPadding)
      if (peopleUiState.isLoading) {
         Box(modifier = contentModifier, contentAlignment = Alignment.TopCenter) {
            CircularProgressIndicator(modifier = Modifier.size(64.dp))
         }
      } else if (loadFailure != null) {
         Column(
            modifier = contentModifier.padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
         ) {
            Text(text = loadFailure)
            Button(onClick = { viewModel.onIntent(PeopleIntent.RetryLoad) }) {
               Text(text = stringResource(R.string.action_retry))
            }
         }
      } else {
         PeopleScreen(
            people = peopleUiState.listItems,
            onDetail = { viewModel.onIntent(PeopleIntent.Detail(it)) },
            onDelete = { viewModel.onIntent(PeopleIntent.RequestRemove(it)) },
            modifier = contentModifier.padding(horizontal = 16.dp),
         )
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation besitzt SnackbarHostState, Controller und dessen CoroutineScope.
 * Der Adapter besitzt das Screen-Scaffold mit TopAppBar und SnackbarHost sowie FAB.
 * Nur der aktive Navigationseintrag komponiert einen Host für den gemeinsamen Zustand.
 * Material 3 koordiniert FAB-Position und Snackbar-Abstand.
 * innerPadding wird einmal angewendet und konsumiert; manuelle Abstandsformeln entfallen.
 * Loading und LoadFailure bleiben dauerhafte UiState-Darstellungen; Retry ist ein Intent.
 * Aktivierung liest einmal; Recomposition und abgebrochenes Predictive Back lesen nicht.
 * Ein erneuter Fehler erhält die letzte Liste im UiState; die bestehende Fehleransicht bleibt.

 * Effects übergeben Meldungen und Navigation an Host-Callbacks. Der Screen rendert
 * Zustand und meldet Aktionen zurück, ohne Snackbar- oder Navigationsverwaltung.
 * Ein Scaffold ist ein Layout-Container und keine Architekturgrenze.
 */
```

## Schreiben und Datenaktualisierung – A5_01_PeopleRoom3

Projekt: A5_01_PeopleRoom3
Pfad: [src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt)
Beschreibung/Lernziel: Room-Reaktivität und explizite REST-Aktualisierung am tatsächlichen Quellcode vergleichen.
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `96654d751609ac78123b1f37a8f6e920baf072bb691b3b8255c0091bc31eb527`. Noch nicht committed.

```kotlin
package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.IPersonDao
import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.data.local.checkInserted
import de.rogallab.mobile.shared.data.local.checkUpdated
import de.rogallab.mobile.shared.data.local.checkDeleted
import de.rogallab.mobile.shared.domain.utilities.resultOf
import de.rogallab.mobile.shared.domain.utilities.Alog

/**
 * Implementiert den Domain-Schreibport und den Einzelabruf einer Person mit Room.
 * DTO-Mapping und DAO-Ergebnisprüfung bleiben hier; Bildsessions gehören zu den Use Cases.
 * resultOf überführt Exceptions in Fehler-Results und wirft Coroutine-Abbrüche weiter.
 */
class PersonRepository(
   private val _personDao: IPersonDao,
) : IPersonRepository {
   // Eine fehlende Zeile als Result.success(null) erhalten.
   override suspend fun findById(id: String): Result<Person?> =
      resultOf(
         block = { _personDao.findById(id)?.toPerson() }
      )

   override suspend fun create(person: Person): Result<Unit> =
      resultOf(
         block = {
            val rowId = _personDao.insert(person.toPersonDto())
            // Ein erfolgloses Insert-Ergebnis als Operationsfehler behandeln.
            checkInserted(rowId)
            Alog.d(TAG, "create: $person")
         }
      )

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(
         block = {
            val rowsAffected = _personDao.update(person.toPersonDto())
            // Keine betroffene Zeile bedeutet, dass das gewünschte Update nicht ausgeführt wurde.
            checkUpdated(rowsAffected)
            Alog.d(TAG, "update: $person")
         }
      )

   override suspend fun remove(person: Person): Result<Unit> =
      resultOf(
         block = {
            val rowsAffected = _personDao.delete(person.toPersonDto())
            // Der Use Case startet das Bild-Cleanup erst nach erfolgreicher Prüfung.
            checkDeleted(rowsAffected)
            Alog.d(TAG, "remove: $person")
         }
      )

   companion object { private const val TAG = "<-PersonRepository" }
}

/*
 * Didaktik und Lernziele
 *
 * Das Repository verbindet den Domain-Vertrag mit Room-DTOs und DAO-Aufrufen.
 * Result vereinheitlicht Fehlerergebnisse, während Cancellation weitergegeben wird.
 * Die Listenbeobachtung liegt im ReadModel; Bild-Commit und Dateicleanup liegen
 * in Use Cases beziehungsweise Bildsession. Dadurch bleiben die Zuständigkeiten sichtbar.
 */
```

## Schreiben und Datenaktualisierung – A5_10_PeopleRetrofit

Projekt: A5_10_PeopleRetrofit
Pfad: [src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt)
Beschreibung/Lernziel: Room-Reaktivität und explizite REST-Aktualisierung am tatsächlichen Quellcode vergleichen.
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `1bfa10892af971bc6d685be61e4fb1cd3fb3eddcd5654210d737325642814fc4`. Noch nicht committed.

```kotlin
package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.data.remote.isRemoteImageUrl
import de.rogallab.mobile.data.remote.toImageRequestPart
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import retrofit2.HttpException

// JSON- und Bild-Requests koordinieren, ohne fachliche Datenbestände zu halten.
class PersonRepository(
   private val _webservice: IPersonWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : IPersonRepository {

   override suspend fun findById(id: String): Result<Person?> =
      resultOf(
         block = {
            try {
               // Eine einzelne Person vom Server laden.
               val person = _webservice.getById(id).toPerson()

               Alog.d(TAG, "findById: $person")
               person
            }
            catch (exception: HttpException) {
               // HTTP 404 entspricht dem gültigen Ergebnis
               // „Person nicht vorhanden“.
               if (exception.code() == 404) null
               else throw exception
            }
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun create(person: Person): Result<Unit> =
      resultOf(
         block = {
            // Einen möglichen Dateiteil validieren und erstellen,
            // bevor die Ressource angelegt wird.
            val imagePart = person.imagePath
               ?.takeUnless(String::isBlank)
               ?.takeUnless(String::isRemoteImageUrl)
               ?.toImageRequestPart()

            // ImageUrl wird vom Server verwaltet und ist deshalb
            // kein Bestandteil der JSON-Create-Operation.
            val created = _webservice
               .create(person.copy(imagePath = null).toPersonDto())
               .toPerson()

            // Das Bild hochladen, sofern eine lokale Bilddatei vorhanden ist.
            val persisted = try {
               if (imagePart == null) created
               else _webservice
                  .uploadImage(created.id, imagePart)
                  .toPerson()
            }
            catch (t: Throwable) {
               // Versuchen, die neu angelegte Person zu entfernen,
               // wenn der Bild-Request fehlschlägt oder abgebrochen wird.
               withContext(NonCancellable) { rollbackCreate(created.id) }
               throw t
            }

            Alog.d(TAG, "create: $persisted")
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(
         block = {
            // Die Person-Eigenschaften aktualisieren.
            // Der Server erhält die aktuelle ImageUrl.
            val jsonUpdated = _webservice.update(
               id = person.id,
               person = person.copy(imagePath = null).toPersonDto(),
            ).toPerson()

            // Ermitteln, ob das Bild gelöscht werden muss,
            // erhalten oder ersetzt.
            val imagePath = person.imagePath
               ?.takeUnless(String::isBlank)

            val updated = when {

               // Kein Bild: Das vorhandene Serverbild löschen.
               imagePath == null ->
                  _webservice.deleteImage(person.id)
                     .toPerson()

               // Remote-Bild-URL: Das vorhandene Serverbild erhalten.
               imagePath.isRemoteImageUrl() ->
                  jsonUpdated

               // Lokale Bilddatei: Das Ersatzbild hochladen.
               else ->
                  _webservice
                     .uploadImage(person.id, imagePath.toImageRequestPart())
                     .toPerson()
            }

            Alog.d(TAG, "update: $updated")
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun remove(person: Person): Result<Unit> =
      resultOf(
         block = {

            // Die Person vom Server löschen.
            val response = _webservice.delete(person.id)

            if (!response.isSuccessful)
               throw HttpException(response)

            Alog.d(TAG, "remove: $person")
         },
         mapException = _networkExceptionMapper::map,
      )

   // POST Person und POST Image sind unabhängige HTTP-Operationen.
   // Schlägt der Bild-Request fehl, versuchen, die neu
   // angelegte Person vor einem Retry.
   //
   // Dies ist eine Best-Effort-Kompensation. Cancellation oder ein
   // fehlgeschlagenes DELETE können die Serverressource zurücklassen.
   private suspend fun rollbackCreate(id: String) {
      try {
         val response = _webservice.delete(id)

         if (!response.isSuccessful)
            Alog.e(TAG, "rollback create failed: HTTP ${response.code()}")
      }
      catch (throwable: Throwable) {
         Alog.e(TAG, "rollback create failed: ${throwable.message}")
      }
   }

   companion object {
      private const val TAG = "<-PersonRepository"
   }
}

/*
 * Didaktik und Lernziele
 *
 * Das Repository führt Einzelabrufe und REST-Schreiboperationen aus.
 * Es hält keinen fachlichen Listenbestand. Änderungen werden durch einen
 * expliziten Listen-Read im ViewModel sichtbar.
 * JSON und Bildübertragung bleiben getrennte HTTP-Operationen.
 * Die bestehende Kompensation einschließlich NonCancellable bleibt erhalten.
 * Fehlerklassifikation, HTTP-404-Vertrag und Cancellation bleiben unverändert.
 */
```

Der vollständige unveränderte Save-/Closing-Pfad von A5_10 einschließlich AppNavigation steht in [CodeExamples](../05_Retrofit/CodeExamples.md). Save erzeugt keinen direkten Zugriff auf das Listen-ViewModel. Beim Room-Beispiel genügt die laufende Collection; beim Retrofit-Beispiel löst die erneute Aktivierung einen GET aus.

AP 7b.1: Quellkopien und SHA-256 auf die gemeinsamen Shared-Navigationstypen aktualisiert. Die REST-/Room-Verarbeitung bleibt unverändert. Gemeinsame Navigationsquellen und aktueller Prüfstand: [Shared-Navigation](../03_Navigation3/SharedNavigationValidation7b1.md).

AP 7b.2: AppNavigation verwendet SingleNavigationState, SingleNavigator und SingleNavDisplay aus Shared. Die Persistenz- und One-Shot-Read-Abläufe bleiben unverändert. [Aktuelle Prüfungen](../03_Navigation3/SharedNavigationValidation7b2.md).

AP 7b.3: Auch die Multiple-Navigation für Room (A5_02), Retrofit (A5_11) und Paging (A5_12) liegt zentral in Shared. Fachliche Datenquellen bleiben unabhängig: keine REST- oder Paging-Verantwortlichkeit in der Navigation. [Quellen, Diagramme und aktuelle Prüfungen](../03_Navigation3/SharedNavigationValidation7b3.md).

Aktueller Navigationsstand AP 7b.4: beide Varianten liegen in Shared; [endgültige Architektur und Abnahme](../03_Navigation3/SharedNavigationValidation7b4.md). Der Vergleich von Room-Flows und Retrofit-One-Shot Reads bleibt davon unabhängig.
