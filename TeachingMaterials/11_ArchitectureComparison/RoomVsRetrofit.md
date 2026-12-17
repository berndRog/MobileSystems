# Room und Retrofit anhand A5_01 und A5_10

Stand: A5_01 nach AP 11.7k auf Basis von `fcd95d1c`, A5_10 nach AP 11.9k. Alle Auszüge entsprechen den aktuellen Quellen. Testergebnisse zu A5_10 stehen in [Validation](../05_Retrofit/Validation.md).

| Thema | A5_01 Room | A5_10 Retrofit |
|---|---|---|
| Datenquelle | IPersonDao | IPersonWebservice |
| Lesen | `Flow<Result<List<PersonListItem>>>` | `suspend selectListItems(): Result<List<PersonListItem>>` |
| Mapping | lokales PersonDto → PersonListItem | Remote-PersonDto → PersonListItem |
| Sortierung | SQL in der DAO-Abfrage | Server |
| Speichern | Repository → DAO, ohne Use Case | `PersonUcSave` → Upload, dann Person |
| Löschen | Repository → DAO | Repository → HTTP, ohne Use Case |
| `imagePath` | Pfad einer lokalen Datei | Lokaler Pfad, nach dem Speichern URL des Servers |
| Aktualisierung | Room meldet jede Änderung | Neuer Abruf |
| UI-State | StateFlow im ViewModel | StateFlow im ViewModel |
| Erstes Laden | `init` startet die Beobachtung | Der Adapter sendet `Read`, sobald die Liste aktiv wird |
| Nach dem Speichern | Die laufende Beobachtung erhält die Änderung | Die Liste wird wieder aktiv und lädt neu |
| Nach dem Löschen | Room meldet die Änderung | Das ViewModel lädt neu |
| Beispieldaten | Beim Anlegen der Datenbank, die Liste füllt sich von selbst | Beim Start der App, die Liste wartet darauf |
| Editor und Navigation | `EditorMode`, Single Backstack | Derselbe Code |

```mermaid
flowchart LR
   subgraph ROOM[A5_01]
      D[DAO / Room] --> RF[Flow / ReadModel]
      RF --> RV[PeopleViewModel / UiState]
      RE[PersonViewModel] --> RP[Repository] --> D
      RV -->|löschen| RP
   end
   subgraph REST[A5_10]
      A[API / Webservice] --> RR[One-Shot ReadModel]
      RR --> V[PeopleViewModel / UiState]
      E[PersonViewModel] --> U[PersonUcSave] --> I[ImageRepository] --> A
      U --> P[PersonRepository] --> A
      V -->|löschen| P
      ACT[Liste wird aktiv] -->|Read| V
      V -->|GET| RR
   end
   RV --> C[Compose]
   V --> C
   classDef ui fill:#dbeafe,stroke:#2563eb
   classDef data fill:#dcfce7,stroke:#16a34a
   classDef domain fill:#fee2e2,stroke:#dc2626
   class C,RV,V,ACT,RE,E ui
   class U domain
   class D,RF,RP,A,RR,P,I data
```

## Lesen, initiales Laden und Aktualisierung: vollständige Quellen

A5_10 enthält keine künstlichen Wartezeiten. In A5_01 machen sie das Laden sichtbar. Für Room sind sie nicht nötig.

Die folgenden Dateien stehen paarweise gegenüber. Beide Projekte behalten bewusst ihre eigene Schnittstelle. Ein Flow vor dem REST-Abruf würde Änderungen versprechen, die der Server nicht meldet.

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
Version: AP 11.9k, Commit `88147ea6`. SHA-256: `b7751db0ae854bf754ad24040819858664e4695af3c12ad711301c9928a2f926`.

```kotlin
package de.rogallab.mobile.domain.readmodels

interface IPersonReadModel {
   // Jeder Aufruf fragt den Server genau einmal.
   suspend fun selectListItems(): Result<List<PersonListItem>>
}

/*
 * Didaktik
 * Das Interface gehört zur Domain, die Implementierung zu Retrofit. Das
 * PeopleViewModel kennt nur das Interface. Im Test ersetzt ein Fake den Server.
 *
 * Der Rückgabetyp zeigt den Unterschied zu A5_01. Dort liefert ein Flow immer
 * neue Listen. Hier liefert eine suspend-Funktion genau ein Ergebnis.
 *
 * Lernziele
 * - Sie können die Aufgaben von ReadModel und Repository trennen.
 * - Sie können Flow und suspend-Funktion nach der Datenquelle auswählen.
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
Version: AP 11.9k, Commit `88147ea6`. SHA-256: `2c268a2f34fb456292b0a29b3970e41551035809a7a4d07815a9a9103de799b2`.

```kotlin
package de.rogallab.mobile.data.readmodels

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
            // Der Server liefert die Liste bereits sortiert.
            _webservice.getAll()
               .map { it.toPersonListItem() }
         },
         mapException = _networkExceptionMapper::map,
      )
}

/*
 * Didaktik
 * Lesen und Schreiben sind hier getrennt. Das Repository lädt und schreibt
 * einzelne Personen. Das ReadModel lädt die ganze Liste. Beide verwenden
 * denselben Webservice.
 *
 * In A5_01 liefert das ReadModel einen Flow. Room meldet damit jede Änderung.
 * HTTP kennt nur Anfrage und Antwort. Ein Aufruf liefert deshalb genau eine
 * Liste. Wann die App neu lädt, entscheidet das ViewModel.
 *
 * Die Liste verwendet PersonListItem. Das Mapping führt direkt vom DTO dorthin,
 * ohne Umweg über Person.
 *
 * Lernziele
 * - Sie können eine suspend-Funktion für einen einmaligen Abruf schreiben.
 * - Sie können den Unterschied zu einem Flow aus Room erklären.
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
Version: AP 11.9k, Commit `88147ea6`. SHA-256: `cf82a187e593821472f6762aa8a2141c5a8ec518c0f59d1f5f30fb52f5498d27`.

```kotlin
package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.shared.ui.network.userMessageOr
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PeopleViewModel(
   private val readModel: IPersonReadModel,
   private val repository: IPersonRepository,
   private val strings: IStringProvider,
   effectDelegate: EffectDelegate<PeopleEffect>,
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
   private var readJob: Job? = null

   fun onIntent(intent: PeopleIntent) {
      Alog.d("<-PeopleViewModel", "intent: $intent")
      when (intent) {
         PeopleIntent.Read -> readPeople()
         PeopleIntent.RetryLoad -> if (state.value.loadFailure != null) readPeople()
         PeopleIntent.Create -> effectsOut.launchEmit(PeopleEffect.NavigateTo(null))
         is PeopleIntent.Detail -> effectsOut.launchEmit(PeopleEffect.NavigateTo(intent.personId))
         is PeopleIntent.RequestRemove -> requestRemove(intent.personId)
         is PeopleIntent.ConfirmRemove -> confirmRemove(intent.personId)
      }
   }

   private fun readPeople() {
      // Ein neuer Abruf ersetzt den laufenden. Der abgebrochene Abruf
      // ändert den UiState nicht mehr.
      readJob?.cancel()
      state.update { it.copy(isLoading = true, loadFailure = null) }
      readJob = viewModelScope.launch {
         readModel.selectListItems().onSuccess { items ->
            state.update { it.copy(listItems = items, isLoading = false) }
         }.onFailure { throwable ->
            Alog.e("<-PeopleViewModel", "Failed to read people", throwable)
            val fallback = strings.getString(R.string.error_people_observe)
            val message = throwable.userMessageOr(fallback, strings)
            // Die bisherige Liste bleibt im UiState.
            state.update { it.copy(loadFailure = message, isLoading = false) }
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
         repository.remove(id)
            .onSuccess {
               // Nach dem DELETE lädt die Liste neu. Scheitert nur das
               // Neuladen, ist das ein Ladefehler und kein Löschfehler.
               readPeople()
               effectsOut.showMessage(R.string.message_person_removed, item.fullName)
            }
            .onFailure {
               val fallback = strings.getString(R.string.error_person_remove)
               effectsOut.showError(it.userMessageOr(fallback, strings), it)
            }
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
 * REST liefert keine Änderungen von selbst. Jeder Read ruft die Liste einmal
 * vom Server ab. Der Adapter sendet Read, sobald die Liste aktiv wird. Nach
 * einem Delete lädt das ViewModel die Liste selbst neu.
 *
 * Deshalb entfernt confirmRemove die Person nicht selbst aus dem UiState. Der
 * Server bleibt damit die einzige maßgebliche Datenquelle.
 *
 * Löschen braucht zwei Intents. RequestRemove fragt über einen Effect nach.
 * Erst ConfirmRemove löscht. Dazwischen entscheidet der Nutzer in der
 * Snackbar.
 *
 * Ein Lesefehler bleibt im UiState sichtbar. Die bisherige Liste bleibt
 * erhalten. Retry startet einen neuen Abruf.
 *
 * Lernziele
 * - Sie können einen One-Shot Read mit einem UiState verbinden.
 * - Sie können begründen, wann die Liste neu geladen wird.
 * - Sie können eine Rückfrage vor dem Löschen umsetzen.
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
Version: AP 11.9k, Commit `88147ea6`. SHA-256: `f5c1ae4a45b6ae8901d35621c7488ddb89bee0467ca74677eb3ad25ab2ec89cf`.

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
import androidx.compose.runtime.LaunchedEffect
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

   // Der Adapter sammelt den UiState nur, solange die App sichtbar ist.
   val peopleUiState: PeopleUiState
      by viewModel.stateFlow.collectAsStateWithLifecycle()
   val loadFailure = peopleUiState.loadFailure

   // REST liefert keine Änderungen von selbst. Die Liste lädt neu, sobald
   // sie aktiv wird, auch nach der Rückkehr aus dem Editor.
   LaunchedEffect(viewModel, isActiveDestination) {
      if (isActiveDestination) viewModel.onIntent(PeopleIntent.Read)
   }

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
      // Die große Ladeanzeige erscheint nur bei leerer Liste. Sonst bleibt die
      // Liste beim Neuladen stehen und behält ihre Scrollposition.
      if (peopleUiState.isLoading && peopleUiState.listItems.isEmpty()) {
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
 * Arbeit im Hintergrund. Eine REST-Liste aktualisiert sich nicht von selbst.
 * Deshalb sendet der Adapter Read, sobald die Liste aktiv wird.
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
Version: AP 11.9k, Commit `88147ea6`. SHA-256: `ea18b4bd35ea617a281e41619be3538de9bc85c2c23261be1e3d9301a089e18b`.

```kotlin
package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.resultOf
import retrofit2.HttpException

// Jede Operation sendet genau einen Request.
class PersonRepository(
   private val _webservice: IPersonWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : IPersonRepository {

   override suspend fun findById(id: String): Result<Person?> =
      resultOf(
         block = {
            try {
               val person = _webservice.getById(id).toPerson()
               Alog.d(TAG, "findById: $person")
               person
            }
            catch (exception: HttpException) {
               // HTTP 404 bedeutet: Der Server kennt diese ID nicht. Das ist
               // hier kein Fehler.
               if (exception.code() == 404) null
               else throw exception
            }
         },
         mapException = _networkExceptionMapper::map,
      )

   // imagePath enthält bereits die URL des Servers oder null.
   // Der Use Case hat ein lokales Bild vorher hochgeladen.
   override suspend fun create(person: Person): Result<Unit> =
      resultOf(
         block = {
            _webservice.create(person.toPersonDto())
            Alog.d(TAG, "create: $person")
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(
         block = {
            _webservice.update(
               id = person.id,
               person = person.toPersonDto(),
            )
            Alog.d(TAG, "update: $person")
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun remove(id: String): Result<Unit> =
      resultOf(
         block = {
            // Response<Unit> wirft bei einem HTTP-Fehler keine Exception.
            val response = _webservice.delete(id)
            if (!response.isSuccessful)
               throw HttpException(response)
            Alog.d(TAG, "remove: $id")
         },
         mapException = _networkExceptionMapper::map,
      )

   companion object {
      private const val TAG = "<-PersonRepository"
   }
}

/*
 * Didaktik
 * Das Repository ist die Grenze zwischen Domain und HTTP. Nach außen arbeitet
 * es mit Person, nach innen mit PersonDto. ViewModels kennen dadurch weder
 * Pfade noch Statuscodes.
 *
 * An dieser Grenze wird aus einer Exception ein Result. resultOf übernimmt die
 * Umwandlung. Der NetworkExceptionMapper ordnet technische Fehler ein, zum
 * Beispiel Timeout oder HTTP 500. Die UI kann dazu passende Texte zeigen.
 *
 * Nicht jeder HTTP-Fehler ist ein Fehler der App. HTTP 404 beim Laden heißt nur,
 * dass es die Person nicht gibt. Das Repository meldet dafür success mit null,
 * so wie das Repository in A5_01.
 *
 * Lernziele
 * - Sie können Fehler an der Grenze zu HTTP in ein Result umwandeln.
 * - Sie können HTTP-Status fachlich deuten.
 * - Sie können die Repositories von A5_01 und A5_10 vergleichen.
 */
```

## Speichern mit Bild – A5_10_PeopleRetrofit

A5_01 braucht dafür keine eigene Klasse. Das Bild liegt schon im privaten Verzeichnis, und Speichern besteht aus einem Write.

Projekt: A5_10_PeopleRetrofit
Pfad: [src/main/java/de/rogallab/mobile/domain/usecases/PersonUcSave.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcSave.kt)
Beschreibung/Lernziel: Erkennen, wann ein Use Case sinnvoll ist.
Version: AP 11.9k, Commit `88147ea6`. SHA-256: `06137849ba30a2abf4d09e2b487ea4e2b7b09d0c9b60585b75d29541745297cd`.

```kotlin
package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IImageRepository
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog

class PersonUcSave(
   private val _personRepository: IPersonRepository,
   private val _imageRepository: IImageRepository,
   private val _imageFileStorage: IImageFileStorage,
) {
   suspend operator fun invoke(
      person: Person,
      isNew: Boolean,
   ): Result<Unit> {
      val localImagePath = person.imagePath?.takeIf { it.isLocalImagePath() }

      // 1. Ein lokales Bild zuerst hochladen. Scheitert der Upload,
      //    folgt kein Person-Request.
      // 2. Eine URL des Servers oder null bleibt unverändert.
      val imageUrl =
         if (localImagePath == null) person.imagePath
         else _imageRepository.upload(localImagePath)
            .getOrElse { return Result.failure(it) }

      // 3. Die Person mit der endgültigen Referenz speichern.
      val savedPerson = person.copy(imagePath = imageUrl)
      val result =
         if (isNew) _personRepository.create(savedPerson)
         else _personRepository.update(savedPerson)

      // 4. Erst nach Erfolg die lokale Datei löschen. Scheitert der
      //    Person-Request, bleibt sie für einen neuen Versuch erhalten.
      //    Ein Fehler beim Löschen ändert das Ergebnis nicht.
      result.onSuccess {
         if (localImagePath != null) {
            _imageFileStorage.deleteImageFromAppStorage(localImagePath)
               .onFailure { Alog.e(TAG, "delete local image: ${it.message}") }
         }
      }
      return result
   }

   companion object {
      private const val TAG = "<-PersonUcSave"
   }
}

/*
 * Didaktik
 * A5_01 speichert ohne Use Case. Room schreibt eine Person in einem Write.
 * Bei REST besteht Speichern aus zwei Requests in fester Reihenfolge. Erst
 * lädt der Client das Bild hoch. Dann speichert er die Person mit der URL.
 * PersonUcSave hält diese Reihenfolge an einer Stelle fest. Editor und
 * Seeding verwenden denselben Ablauf.
 *
 * Repositories liefern Fehler als Result.failure und werfen Cancellation
 * weiter. Der Use Case braucht deshalb kein try und kein catch.
 *
 * Scheitert der Person-Request nach dem Upload, bleibt ein unverknüpftes
 * Bild auf dem Server. Ein neuer Versuch lädt das Bild erneut hoch. Das
 * überzählige Serverbild nimmt das Projekt bewusst in Kauf.
 *
 * Lernziele
 * - Sie können begründen, wann ein Use Case mehrere Requests koordiniert.
 * - Sie können Upload und Person-Request in der richtigen Reihenfolge
 *   verbinden.
 */
```

## Folgerungen

- **Liste:** In A5_01 genügt die laufende Beobachtung. In A5_10 löst die Rückkehr zur Liste einen neuen GET aus.
- **Editor und Navigation:** Beide sind in A5_01 und A5_10 gleich. Save greift in keinem Projekt auf das ViewModel der Liste zu.
- **Use Case:** Auch mit Room kann sich ein Use Case lohnen. In A5_02 prüft `TDriveUcSave` vor dem Write eine fachliche Regel. A5_10 hat einen, weil zwei Requests in fester Reihenfolge zusammengehören.

Weitere Quellen von A5_10 stehen in [CodeExamples](../05_Retrofit/CodeExamples.md), die gemeinsame Navigation in [Navigation 3](../03_Navigation3/README.md).
