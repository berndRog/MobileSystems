# Room und Retrofit anhand A5_01 und A5_10

Stand: A5_01 nach AP 11.7k auf Basis von `fcd95d1c`, A5_10 nach AP 6f.2b.1. Die A5_01-Auszüge entsprechen den aktuellen Quellen. Tests wurden für diesen Abgleich nicht ausgeführt.

| Thema | A5_01 Room | A5_10 Retrofit |
|---|---|---|
| Datenquelle | IPersonDao | IPersonWebservice |
| Lesen | `Flow<Result<List<PersonListItem>>>` | `suspend selectListItems(): Result<List<PersonListItem>>` |
| Mapping | lokales PersonDto → PersonListItem | Remote-PersonDto → PersonListItem |
| Schreiben | Repository → DAO, ohne Use Case | Use Case → Repository → HTTP |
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

A5_10 führt REST-Operationen ohne künstliche Wartezeiten aus. AppTiming konfiguriert dort nur Navigationstransitionen und wird nicht in ViewModels injiziert. Laufende Requests werden in Tests durch Gates kontrolliert. Die A5_01-Auszüge enthalten weiterhin Demonstrationsverzögerungen; diese sind kein notwendiger Bestandteil der Room-Architektur.

Die folgenden Dateien stehen jeweils paarweise gegenüber. Im vollständigen Listen-ViewModel ist die Initialisierung sichtbar; im Repository der tatsächliche Schreibpfad. Die beiden Varianten werden bewusst nicht durch eine künstliche Flow-Schnittstelle vereinheitlicht.

## ReadModel-Port – A5_01_PeopleRoom3

Projekt: A5_01_PeopleRoom3
Pfad: [src/main/java/de/rogallab/mobile/domain/readmodels/IPersonReadModel.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/domain/readmodels/IPersonReadModel.kt)
Beschreibung/Lernziel: Room-Reaktivität und explizite REST-Aktualisierung am tatsächlichen Quellcode vergleichen.
Version: AP 11.7k, sprachliche Überarbeitung auf Basis `fcd95d1c`. SHA-256: `664846bd92bb77d38cf06d93f246ff9884bc57e91652931dfb221f2aa61f3631`.

```kotlin
package de.rogallab.mobile.domain.readmodels

import kotlinx.coroutines.flow.Flow

interface IPersonReadModel {
   // Ein Lesefehler kommt als Result.failure im Flow an.
   fun observeListItems(): Flow<Result<List<PersonListItem>>>
}

/*
 * Didaktik
 * Das Interface gehört zur Domain, die Implementierung zu Room. Das
 * PeopleViewModel kennt nur das Interface. Im Test ersetzt ein Fake die
 * Datenbank.
 *
 * Der Rückgabetyp verbindet zwei Ideen. Der Flow beschreibt mehrere
 * Ergebnisse über die Zeit. Das Result beschreibt Erfolg oder Fehler eines
 * einzelnen Ergebnisses.
 *
 * Einzelabruf und Write gehören zum Repository.
 *
 * Lernziele
 * - Sie können die Aufgaben von ReadModel und Repository trennen.
 * - Sie können den Typ Flow<Result<List<T>>> erklären.
 */
```

## ReadModel-Port – A5_10_PeopleRetrofit

Projekt: A5_10_PeopleRetrofit
Pfad: [src/main/java/de/rogallab/mobile/domain/readmodels/IPersonReadModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/readmodels/IPersonReadModel.kt)
Beschreibung/Lernziel: Room-Reaktivität und explizite REST-Aktualisierung am tatsächlichen Quellcode vergleichen.
Version: AP 8b.4b, Kommentarstand auf Basis af234d53. SHA-256: `6cfa95659c3cbae0471139cb55e314ab5a82ecdcf55101107c7b15427996e618`.

```kotlin
package de.rogallab.mobile.domain.readmodels

/**
 * Liefert für jeden Aufruf die Listenprojektion eines neuen REST-Abrufs.
 * Eine leere Liste ist ein gültiger Erfolg. Cancellation wird weitergegeben.
 */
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
Version: AP 11.7k, sprachliche Überarbeitung auf Basis `fcd95d1c`. SHA-256: `62a75e469a8d820e6d80570330596b649ba9381c799c61d89a87ac13909496b4`.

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

class PersonReadModel(
   private val _personDao: IPersonDao,
   private val _dispatcherIo: CoroutineDispatcher,
) : IPersonReadModel {

   // flowOn verlagert Abfrage und Mapping auf den IO-Dispatcher.
   override fun observeListItems(): Flow<Result<List<PersonListItem>>> =
      _personDao.observeAll()
         .map { dtos -> Result.success(dtos.map(PersonDto::toPersonListItem)) }
         .flowOn(_dispatcherIo)
         // Ein Fehler beendet den Flow. Retry startet eine neue Collection.
         .catch { throwable ->
            // Ein Abbruch der Coroutine ist kein Lesefehler.
            if (throwable is CancellationException) throw throwable
            emit(Result.failure(throwable))
         }

}

/*
 * Didaktik
 * Lesen und Schreiben sind hier getrennt. Das Repository lädt und schreibt
 * einzelne Personen. Das ReadModel beobachtet die ganze Liste. Beide
 * verwenden dasselbe DAO.
 *
 * Der Flow endet nicht nach der ersten Liste. Room sendet nach jedem Write
 * weitere Werte. map bildet die Tabellenzeilen auf PersonListItem ab. flowOn
 * verlagert diese Arbeit auf den IO-Dispatcher.
 *
 * Ein Fehler würde den Flow mit einer Exception beenden. catch macht daraus
 * ein Fehler-Result. Das ViewModel kann es wie jedes andere Result behandeln.
 *
 * Lernziele
 * - Sie können einen Flow aus Room abbilden und Fehler als Result liefern.
 * - Sie können die Wirkung von map, flowOn und catch erklären.
 */
```

## ReadModel – A5_10_PeopleRetrofit

Projekt: A5_10_PeopleRetrofit
Pfad: [src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt)
Beschreibung/Lernziel: Room-Reaktivität und explizite REST-Aktualisierung am tatsächlichen Quellcode vergleichen.
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `7275690254208499232040c3f0756027a66f8fb9ef51e0efa5ea1edfbe93654c`.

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
            // Die Liste ist nach Nachname und Vorname sortiert.
            // Groß- und Kleinschreibung bleiben unberücksichtigt.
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
 * Ein Aufruf lädt die Personenliste per GET und liefert ein Result.
 * Remote-DTOs werden direkt auf ListItems projiziert. Das ViewModel hält
 * die geladenen ListItems und entscheidet über einen erneuten Abruf.
 * resultOf reicht Cancellation weiter. Der Mapper klassifiziert Netzwerkfehler.
 */
```

## Listen-ViewModel einschließlich initialem Laden und Delete – A5_01_PeopleRoom3

Projekt: A5_01_PeopleRoom3
Pfad: [src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt)
Beschreibung/Lernziel: Room-Reaktivität und explizite REST-Aktualisierung am tatsächlichen Quellcode vergleichen.
Version: AP 11.7k, sprachliche Überarbeitung auf Basis `fcd95d1c`. SHA-256: `8a8b4be9c8314891d753387ec8f1e358de8bfd57b1c6f04f20cf3e4b731e9a3c`.

```kotlin
package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PeopleViewModel(
   private val readModel: IPersonReadModel,
   private val repository: IPersonRepository,
   private val strings: IStringProvider,
   effectDelegate: EffectDelegate<PeopleEffect>,
   private val timing: AppTiming,
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<PeopleEffect> by effectDelegate {
   private val effectsOut = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = strings,
      _errorEffect = { PeopleEffect.ShowError(it) },
      _messageEffect = { PeopleEffect.ShowMessage(it) },
      _tag = "<-PeopleViewModel",
   )
   private val state = MutableStateFlow(PeopleUiState())
   val stateFlow = state.asStateFlow()
   private var observation: Job? = null

   init {
      observePeople()
   }

   fun onIntent(intent: PeopleIntent) {
      Alog.d("<-PeopleViewModel", "intent: $intent")
      when (intent) {
         PeopleIntent.RetryLoad -> if (state.value.loadFailure != null) observePeople()
         PeopleIntent.Create -> effectsOut.launchEmit(PeopleEffect.NavigateTo(null))
         is PeopleIntent.Detail -> effectsOut.launchEmit(PeopleEffect.NavigateTo(intent.personId))
         is PeopleIntent.RequestRemove -> requestRemove(intent.personId)
         is PeopleIntent.ConfirmRemove -> confirmRemove(intent.personId)
      }
   }

   private fun observePeople() {
      // Retry beendet zuerst die alte Beobachtung.
      observation?.cancel()
      state.update { it.copy(isLoading = true, loadFailure = null) }
      observation = viewModelScope.launch {
         delay(timing.delayRead)
         readModel.observeListItems().collect { result ->
            result.onSuccess { items ->
               state.update { it.copy(listItems = items, isLoading = false) }
            }.onFailure {
               Alog.e("<-PeopleViewModel", "Failed to observe people", it)
               val message = strings.getString(R.string.error_people_observe)
               state.update { it.copy(loadFailure = message, isLoading = false) }
            }
         }
      }
   }

   private fun requestRemove(id: String) {
      val item = findPerson(id) ?: return
      effectsOut.launchEmit(
         PeopleEffect.ConfirmRemove(
            message = strings.getString(R.string.message_person_remove_confirm, item.fullName),
            actionLabel = strings.getString(R.string.action_confirm),
            personId = item.id,
         ),
      )
   }

   private fun confirmRemove(id: String) {
      val item = findPerson(id) ?: return
      viewModelScope.launch {
         delay(timing.delayWrite)
         repository.remove(id)
            .onSuccess { effectsOut.showMessage(R.string.message_person_removed, item.fullName) }
            .onFailure { effectsOut.showError(R.string.error_person_remove, it) }
      }
   }
   // Die Liste kann sich seit der Geste geändert haben.
   private fun findPerson(id: String): PersonListItem? {
      val item = state.value.listItems.find { it.id == id }
      if (item == null) effectsOut.launchShowMessage(R.string.error_person_not_found)
      return item
   }
}

/*
 * Didaktik
 * Die Liste ist reaktiv. Das ViewModel beobachtet einen Flow aus dem
 * ReadModel. Nach jedem Write sendet Room eine neue Liste. Das gilt auch für
 * Änderungen aus dem Editor.
 *
 * Deshalb entfernt confirmRemove die Person nicht selbst aus dem UiState. Es
 * löscht nur die Zeile in Room. Room bleibt damit die einzige maßgebliche
 * Datenquelle.
 *
 * Löschen braucht zwei Intents. RequestRemove fragt über einen Effect nach.
 * Erst ConfirmRemove löscht. Dazwischen entscheidet der Nutzer in der
 * Snackbar.
 *
 * Ein Lesefehler beendet den Flow. Der Fehler bleibt im UiState sichtbar.
 * Retry startet eine neue Beobachtung.
 *
 * Lernziele
 * - Sie können einen Flow aus Room mit einem UiState verbinden.
 * - Sie können begründen, warum die Liste nach einem Write nicht neu geladen
 *   wird.
 * - Sie können eine Rückfrage vor dem Löschen umsetzen.
 */
```

## Listen-ViewModel einschließlich initialem Laden und Delete – A5_10_PeopleRetrofit

Projekt: A5_10_PeopleRetrofit
Pfad: [src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt)
Beschreibung/Lernziel: Room-Reaktivität und explizite REST-Aktualisierung am tatsächlichen Quellcode vergleichen.
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `75b66db7b80f9287c86fd585fe9e2e42e70c59633e9cc4401bbcfb08afd267f3`.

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

// Hält die Listenprojektionen im StateFlow und lädt sie
// über einzelne REST-Requests.
class PeopleViewModel(
   private val _readModel: IPersonReadModel,
   private val _personUcDelete: PersonUcDelete,
   private val _stringProvider: IStringProvider,
   private val _effectDelegate: EffectDelegate<PeopleEffect>,
) : ViewModel(), IEffectSource<PeopleEffect> by _effectDelegate {

   // Der Dispatcher erzeugt Meldungs-Effects im Scope des ViewModels.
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
      // Ein neuer Read-Intent auf dem Main Thread bricht
      // den bisherigen Abruf ab.
      _readJob?.cancel()
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }

      // Der Job wird vor dem Start hinterlegt,
      // auch wenn der Abruf sofort endet.
      val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
         try {
            currentCoroutineContext().ensureActive()

            val result = _readModel.selectListItems()
            currentCoroutineContext().ensureActive()
            // getOrThrow leitet auch eine in Result enthaltene
            // CancellationException weiter.
            val items = result.getOrThrow()
            _stateFlow.update { it.copy(listItems = items, loadFailure = null) }
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            val fallback = _stringProvider.getString(R.string.error_people_observe)
            val message = exception.userMessageOr(fallback, _stringProvider)
            Alog.e(TAG, message, exception)
            // Die letzte erfolgreiche Liste bleibt erhalten.
            // Der Ladefehler steht im UiState.
            _stateFlow.update { it.copy(loadFailure = message) }
         }
      }
      _readJob = job
      job.invokeOnCompletion {
         // Der Callback läuft auch bei Abbruch vor dem Start.
         // Die Identität verhindert, dass ein alter Job die Ladeanzeige
         // eines neueren Abrufs beendet.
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

   // Eine Wischgeste fordert zunächst die Löschbestätigung an.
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

   // Die bestätigte Aktion übergibt die ID. Der Use Case lädt
   // die aktuelle Domain-Entität.
   private fun confirmRemove(personId: String) {
      val item = findPerson(personId) ?: return
      viewModelScope.launch {

         try {


            _personUcDelete(item.id).getOrThrow()

            // Die Erfolgsrückmeldung setzt einen weiterhin aktiven
            // Löschvorgang voraus.
            currentCoroutineContext().ensureActive()

            // Nach erfolgreichem DELETE startet ein eigener GET. Ein Fehler
            // dabei ist ein Ladefehler.
            readPeople()

            // Der Effect bestätigt die erfolgreiche Löschung.
            _effects.showMessage(R.string.message_person_removed, item.fullName)
         }

         // Coroutine-Abbrüche werden weitergegeben.
         catch(cancelled: CancellationException) { throw cancelled }

         // Der Fehlerpfad behandelt geworfene Exceptions
         // und fehlgeschlagene Results.
         catch(exception: Exception) {
            if (exception is CancellationException) throw exception
            currentCoroutineContext().ensureActive()

            val fallback = _stringProvider.getString(R.string.error_person_remove)
            val error = exception.userMessageOr(fallback, _stringProvider)
            _effects.showError(error, exception)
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
 * Das ReadModel liefert pro HTTP-Abruf ein Ergebnis.
 * Das ViewModel veröffentlicht daraus einen neuen UiState.
 * Die UI beobachtet den StateFlow und kann den zuletzt geladenen Snapshot auch
 * beim Ersetzen oder Abbrechen eines Requests behalten.
 *
 * Lernziele
 * - Einen One-Shot Read durch einen Intent auslösen und sein Result
 *    in UiState übersetzen.
 * - Abbruch und Job-Identität für überlappende Leseanforderungen kombinieren.
 * - Eine bestätigte Löschung, den folgenden Listenabruf und eine einmalige
 *    Meldung unterscheiden.
 */
```

## Aktivierung und State-Collection – A5_01_PeopleRoom3

Projekt: A5_01_PeopleRoom3
Pfad: [src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt)
Beschreibung/Lernziel: Room-Reaktivität und explizite REST-Aktualisierung am tatsächlichen Quellcode vergleichen.
Version: AP 11.7k, sprachliche Überarbeitung auf Basis `fcd95d1c`. SHA-256: `52e5423b64c7277a6ff0a37c93052acdfd67469f46fa399f6aa9f6cc94acd722`.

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
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Der Adapter sammelt den UiState nur, solange die App sichtbar ist. Das
   // ViewModel beobachtet Room unabhängig davon.
   val peopleUiState: PeopleUiState
      by viewModel.stateFlow.collectAsStateWithLifecycle()
   val loadFailure = peopleUiState.loadFailure

   // AppNavigation hält Snackbar und Navigator. Deshalb gibt der Adapter die
   // Effects über Callbacks weiter.
   EffectHandler(viewModel.effects) { peopleEffect ->
      when (peopleEffect) {
         is PeopleEffect.ShowMessage -> onMessage(peopleEffect.message)
         is PeopleEffect.ShowError -> onError(peopleEffect.message)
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
      // consumeWindowInsets verhindert, dass der Inhalt die Insets ein
      // zweites Mal einrechnet.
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
 * Didaktik
 * Der Adapter verbindet PeopleViewModel und PeopleScreen. Er sammelt den
 * UiState und wählt zwischen Ladeanzeige, Fehlertext und Liste. Aktionen des
 * Screens gibt er als Intents weiter.
 *
 * Der UiState wird nur gesammelt, solange die App sichtbar ist. Das spart
 * Arbeit im Hintergrund. Das ViewModel beobachtet Room trotzdem weiter. Beim
 * Zurückkehren ist die Liste deshalb sofort aktuell.
 *
 * Das Scaffold ordnet TopAppBar, FAB und Snackbar an. Es hält die Abstände
 * zwischen ihnen selbst ein. Der Adapter gibt nur das innerPadding an den
 * Inhalt weiter.
 *
 * Lernziele
 * - Sie können UiState, Effects und Scaffold in einem Adapter verbinden.
 * - Sie können erklären, wozu collectAsStateWithLifecycle dient.
 */
```

## Aktivierung und State-Collection – A5_10_PeopleRetrofit

Projekt: A5_10_PeopleRetrofit
Pfad: [src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt)
Beschreibung/Lernziel: Room-Reaktivität und explizite REST-Aktualisierung am tatsächlichen Quellcode vergleichen.
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `12b33ad4b5c356f9e04c9568a91a620db3481e5d29491238cfb02f18245de913`.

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

// Verbindet den Listen-UiState und die typisierten Effects mit Screen
// und Host-Callbacks.
// AppNavigation hält den gemeinsamen Snackbar-Zustand.
// Der Adapter stellt das Scaffold bereit.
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

   // Der Lifecycle steuert die Collection des UiState.
   // Der Request gehört zum ViewModel.
   val peopleUiState: PeopleUiState
      by viewModel.stateFlow.collectAsStateWithLifecycle()
   val loadFailure = peopleUiState.loadFailure

   // Die aktive Liste sendet Read. Beim Verlassen oder Entfernen aus der
   // Composition sendet sie CancelRead.
   DisposableEffect(viewModel, isActiveDestination) {
      if (isActiveDestination) viewModel.onIntent(PeopleIntent.Read)
      onDispose {
         if (isActiveDestination) viewModel.onIntent(PeopleIntent.CancelRead)
      }
   }

   // EffectHandler sammelt Effects während der Composition.
   // Der Adapter gibt Meldungs- und Navigationsanforderungen
   // an den Host weiter.
   EffectHandler(viewModel.effects) { peopleEffect ->
      when (peopleEffect) {
         is PeopleEffect.ShowMessage -> onMessage(peopleEffect.message)
         is PeopleEffect.ShowError -> onError(peopleEffect.message)
         // Der Host zeigt die Bestätigung an. Nur die Snackbar-Aktion
         // sendet ConfirmRemove zurück.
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
 * Der Adapter sammelt Zustand passend zum Lifecycle und bindet
 * ihn an das Layout. Er übergibt dem Screen Werte und Callbacks.
 * So kann der Screen ohne ViewModel dargestellt werden.
 * AppNavigation koordiniert Snackbar und Navigation über Zielwechsel.
 *
 * Lernziele
 * - State Hoisting an der Schnittstelle zwischen ViewModel,
 *    Adapter und Screen erklären.
 * - Listenaktivierung von Recomposition und abgebrochenem
 *    Predictive Back unterscheiden.
 * - Snackbar-Anforderung und bestätigten Lösch-Intent als getrennte
 *    Ereignisse verfolgen.
 */
```

## Schreiben und Datenaktualisierung – A5_01_PeopleRoom3

Projekt: A5_01_PeopleRoom3
Pfad: [src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt)
Beschreibung/Lernziel: Room-Reaktivität und explizite REST-Aktualisierung am tatsächlichen Quellcode vergleichen.
Version: AP 11.7k, sprachliche Überarbeitung auf Basis `fcd95d1c`. SHA-256: `dfc93a1e4f4058e6e1c77366877ceb6c2626d56c8a43f2f85383434f2d4ba3d1`.

```kotlin
package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.IPersonDao
import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.data.local.checkDeleted
import de.rogallab.mobile.shared.data.local.checkInserted
import de.rogallab.mobile.shared.data.local.checkUpdated
import de.rogallab.mobile.shared.domain.utilities.resultOf

// resultOf liefert Fehler als Result.failure und wirft Cancellation weiter.
// Die check-Funktionen erkennen einen Write ohne Wirkung.
class PersonRepository(
   private val _personDao: IPersonDao,
) : IPersonRepository {
   override suspend fun findById(id: String): Result<Person?> =
      resultOf(block = { _personDao.findById(id)?.toPerson() })

   override suspend fun create(person: Person): Result<Unit> =
      resultOf(block = {
         checkInserted(_personDao.insert(person.toPersonDto()))
      })

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(block = {
         checkUpdated(_personDao.update(person.toPersonDto()))
      })

   override suspend fun remove(id: String): Result<Unit> =
      resultOf(block = {
         checkDeleted(_personDao.deleteById(id))
      })
}

/*
 * Didaktik
 * Das Repository ist die Grenze zwischen Domain und Room. Nach außen arbeitet
 * es mit Person, nach innen mit PersonDto. ViewModels kennen dadurch weder
 * SQL noch Tabellen.
 *
 * An dieser Grenze wird aus einer Exception ein Result. resultOf übernimmt
 * die Umwandlung. Der Vertrag steht im Interface. Deshalb brauchen die
 * ViewModels kein try und kein catch.
 *
 * Room meldet auch dann keinen Fehler, wenn ein Update keine Zeile trifft.
 * Die check-Funktionen prüfen deshalb die Zahl der Zeilen. Ohne sie würde die
 * App einen Erfolg melden, obwohl nichts gespeichert ist.
 *
 * Ein lokaler Write braucht nur einen Aufruf des DAO. Das ViewModel verwendet
 * das Repository deshalb ohne Use Case. Ein Use Case lohnt sich erst, wenn
 * mehrere Schritte zusammengehören.
 *
 * Lernziele
 * - Sie können Fehler an der Grenze zu Room in ein Result umwandeln.
 * - Sie können die Aufgabe eines Repository beschreiben.
 * - Sie können begründen, wann ein Use Case entfallen darf.
 */
```

## Schreiben und Datenaktualisierung – A5_10_PeopleRetrofit

Projekt: A5_10_PeopleRetrofit
Pfad: [src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt)
Beschreibung/Lernziel: Room-Reaktivität und explizite REST-Aktualisierung am tatsächlichen Quellcode vergleichen.
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `4912e7b2d02098c610493a51309c988d81f97d520b3e49f9aaaea2a078f9d163`.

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

// Koordiniert JSON- und Bild-Requests für einzelne Personen.
class PersonRepository(
   private val _webservice: IPersonWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : IPersonRepository {

   override suspend fun findById(id: String): Result<Person?> =
      resultOf(
         block = {
            try {
               // Ruft die Person über ihre ID ab.
               val person = _webservice.getById(id).toPerson()

               Alog.d(TAG, "findById: $person")
               person
            }
            catch (exception: HttpException) {
               // HTTP 404 bedeutet, dass es zur ID keinen Datensatz gibt.
               // Das Repository meldet in diesem Fall Result.success(null).
               if (exception.code() == 404) null
               else throw exception
            }
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun create(person: Person): Result<Unit> =
      resultOf(
         block = {
            // 1. Eine lokale Datei vorab prüfen.
            //    So scheitert ein ungültiger Pfad vor dem POST.
            val imagePart = person.imagePath
               ?.takeUnless(String::isBlank)
               ?.takeUnless(String::isRemoteImageUrl)
               ?.toImageRequestPart()

            // 2. Die Person über JSON anlegen. Der Server verwaltet imageUrl.
            val created = _webservice
               .create(person.copy(imagePath = null).toPersonDto())
               .toPerson()

            // 3. Der Upload verwendet die ID aus der Antwort
            //    auf den Create-Request.
            val persisted =
               try {
                  if (imagePart == null) created
                  else _webservice
                     .uploadImage(created.id, imagePart)
                     .toPerson()
               }
               catch (throwable: Throwable) {
                  // Scheitert der Upload oder wird er abgebrochen, versucht
                  // das Repository, die zuvor angelegte Person wieder zu löschen.
                  withContext(NonCancellable) { rollbackCreate(created.id) }
                  throw throwable
               }

            Alog.d(TAG, "create: $persisted")
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(
         block = {
            // 1. Die Personendaten über JSON aktualisieren.
            // Der Server behält beim JSON-Update die vorhandene imageUrl.
            val jsonUpdated = _webservice.update(
               id = person.id,
               person = person.copy(imagePath = null).toPersonDto(),
            ).toPerson()

            // 2. Der Bildpfad entscheidet, ob die Bildressource gelöscht,
            // beibehalten oder durch einen Upload ersetzt wird.
            val imagePath = person.imagePath
               ?.takeUnless(String::isBlank)

            val updated = when {

               // Ein fehlender Pfad fordert die Löschung des Serverbilds an.
               imagePath == null ->
                  _webservice.deleteImage(person.id)
                     .toPerson()

               // Bei einer HTTP(S)-URL bleibt das Serverbild unverändert.
               imagePath.isRemoteImageUrl() ->
                  jsonUpdated

               // Eine lokale Datei wird als Ersatzbild hochgeladen.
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

            // Bei Response<Unit> wertet das Repository
            // den HTTP-Status selbst aus.
            val response = _webservice.delete(person.id)

            if (!response.isSuccessful)
               throw HttpException(response)

            Alog.d(TAG, "remove: $person")
         },
         mapException = _networkExceptionMapper::map,
      )

   // POST für die Person und POST für das Bild sind getrennte HTTP-Operationen.
   // Bei einem fehlgeschlagenen Bild-Request versucht das Repository,
   // die neu angelegte Person zu löschen.
   //
   // NonCancellable ermöglicht den Löschversuch
   // auch nach einem Coroutine-Abbruch.
   // Scheitert DELETE, kann der Datensatz auf dem Server verbleiben.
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
 * Die Personenliste wird nach einem expliziten Listen-Read im ViewModel
 * aktualisiert. JSON und Bildübertragung bleiben getrennte HTTP-Operationen.
 * Bei Create läuft der Löschversuch in NonCancellable. Bei Update kann
 * das JSON-Update trotz nachfolgendem Bildfehler bestehen bleiben.
 * HTTP 404 ergibt beim Einzelabruf null. resultOf reicht Cancellation weiter.
 */
```

Der vollständige unveränderte Save-/Closing-Pfad von A5_10 einschließlich AppNavigation steht in [CodeExamples](../05_Retrofit/CodeExamples.md). Save erzeugt keinen direkten Zugriff auf das Listen-ViewModel. Beim Room-Beispiel genügt die laufende Collection; beim Retrofit-Beispiel löst die erneute Aktivierung einen GET aus.

AP 7b.1: Quellkopien und SHA-256 auf die gemeinsamen Shared-Navigationstypen aktualisiert. Die REST-/Room-Verarbeitung bleibt unverändert. Gemeinsame Navigationsquellen und aktueller Prüfstand: [Shared-Navigation](../03_Navigation3/SharedNavigationValidation7b1.md).

AP 7b.2: AppNavigation verwendet SingleNavigationState, SingleNavigator und SingleNavDisplay aus Shared. Die Persistenz- und One-Shot-Read-Abläufe bleiben unverändert. [Aktuelle Prüfungen](../03_Navigation3/SharedNavigationValidation7b2.md).

AP 7b.3: Auch die Multiple-Navigation für Room (A5_02), Retrofit (A5_11) und Paging (A5_12) liegt zentral in Shared. Fachliche Datenquellen bleiben unabhängig: keine REST- oder Paging-Verantwortlichkeit in der Navigation. [Quellen, Diagramme und aktuelle Prüfungen](../03_Navigation3/SharedNavigationValidation7b3.md).

Aktueller Navigationsstand AP 7b.4: beide Varianten liegen in Shared; [endgültige Architektur und Abnahme](../03_Navigation3/SharedNavigationValidation7b4.md). Der Vergleich von Room-Flows und Retrofit-One-Shot Reads bleibt davon unabhängig.
