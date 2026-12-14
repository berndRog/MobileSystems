# Room und Retrofit anhand A5_01 und A5_10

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
Version: AP 8b.3, Kommentarstand auf Basis af234d53. SHA-256: `6b5565fd6ee14a2cf94a1bcfd86d0c358b663eb386944377ef8115371c082210`.

```kotlin
package de.rogallab.mobile.domain.readmodels

import kotlinx.coroutines.flow.Flow

/** Liefert sortierte Listenprojektionen und Ladefehler über einen Flow. */
interface IPersonReadModel {
   // Room liefert neue Listenwerte. Der Aufrufer entscheidet über die Fehlerdarstellung.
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
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `fb1da216c7b742dac44efd8db5db46a6e479f05567b912ad706d11ae5bd8759f`.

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
 * Bildet die sortierten Room-Abfrageergebnisse auf Listenprojektionen ab.
 * Nach Schreiboperationen veröffentlicht die beobachtete Abfrage
 * die aktualisierten Daten.
 */
class PersonReadModel(
   private val _personDao: IPersonDao,
   private val _dispatcherIo: CoroutineDispatcher,
) : IPersonReadModel {

   // flowOn legt den Dispatcher für die vorgelagerte Verarbeitung
   // und das Mapping fest.
   override fun observeListItems(): Flow<Result<List<PersonListItem>>> =
      _personDao.observeAll()
         .map { dtos -> Result.success(dtos.map(PersonDto::toPersonListItem)) }
         .flowOn(_dispatcherIo)
         // Scheitert die Collection, liefert sie ein Fehler-Result.
         // Retry startet eine neue Collection.
         .catch { throwable ->
            if (throwable is CancellationException) throw throwable
            emit(Result.failure(throwable))
         }

}

/*
 * Didaktik und Lernziele
 *
 * Die Leseseite erzeugt PersonListItem direkt aus den Room-Daten.
 * Flow transportiert Datenänderungen zur Liste, ohne dass Compose
 * SQL kennen muss. map erzeugt die Projektionen, flowOn verschiebt
 * die vorgelagerte Verarbeitung, catch macht Ladefehler sichtbar.
 * Cancellation beendet die Collection unverändert.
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
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `85ab587098a68e62b55a14d45600af5c2a3ffa0f2849d2d028fad18cfcd26f6f`.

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
 * Beobachtet die Listenprojektionen und koordiniert Retry
 * und bestätigte Löschungen. Das ReadModel projiziert die Abfrage.
 * Der Lösch-Use-Case koordiniert Zeile und Bildbereinigung.
 * Ladefehler bleiben als UiState sichtbar.
 */
class PeopleViewModel(
   private val _readModel: IPersonReadModel,
   private val _personUcDelete: PersonUcDelete,
   private val _stringProvider: IStringProvider,
   private val _effectDelegate: EffectDelegate<PeopleEffect>,
   private val _timing: AppTiming = AppTiming(),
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
   private var _observeJob: Job? = null

   init {
      observePeople()
   }

   // Der zentrale Einstieg ordnet die Intents der passenden Listenaktion zu.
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

   // Der Ladefehler wird vor dem Abbruch im UiState sichtbar.
   // Retry wartet auf das Ende der bisherigen Collection,
   // bevor eine neue beginnt.
   private fun observePeople() {
      val previousJob = _observeJob

      // Das Loading-Flag wird vor dem Start der Coroutine gesetzt und sperrt
      // weitere Retry-Intents.
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }

      _observeJob = viewModelScope.launch {

         // cancelAndJoin wartet auch auf die Bereinigung
         // der bisherigen Collection.
         previousJob?.cancelAndJoin()
         currentCoroutineContext().ensureActive()

         try {

            delay(_timing.delayRead)

            _readModel.observeListItems().collect { result: Result<List<PersonListItem>> ->
               // Nach Abbruch darf das Ladeergebnis den Editorzustand
               // nicht mehr ändern.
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
                     // Die fehlerhafte Collection endet.
                     // Die bisherigen Projektionen bleiben erhalten.
                     // Retry beginnt erst nach dem Abschluss
                     // der vorherigen Collection.
                     currentCoroutineContext().cancel()
                     currentCoroutineContext().ensureActive()
                  }
            }
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            // Vor der Fehleranzeige erneut prüfen,
            // ob der Ladevorgang noch aktiv ist.
            currentCoroutineContext().ensureActive()
            _stateFlow.update {
               it.copy(isLoading = false,
                  loadFailure = _stringProvider.getString(R.string.error_people_observe))
            }
         }
      }
   }

   // Der Name für den Bestätigungstext stammt aus der aktuellen
   // Listenprojektion.
   // Erst die Snackbar-Aktion sendet ConfirmRemove zurück.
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

   // Die Rückmeldung verwendet den Namen aus der Liste.
   // Die Löschung erhält nur die ID. Der Use Case lädt Zeile
   // und Bildpfad erneut.
   private fun confirmRemove(personId: String) {
      val item = findPerson(personId) ?: return
      viewModelScope.launch {

         try {
            delay(_timing.delayWrite)

            _personUcDelete(item.id).getOrThrow()

            // Die Erfolgsrückmeldung setzt einen weiterhin aktiven
            // Löschvorgang voraus.
            currentCoroutineContext().ensureActive()

            // Der Effect bestätigt die erfolgreiche Löschung.
            // Room aktualisiert die Liste über den Flow.
            _effects.showMessage(R.string.message_person_removed, item.fullName)
         }

         // Coroutine-Abbrüche werden weitergegeben.
         catch(cancelled: CancellationException) { throw cancelled }

         // Der Fehlerpfad behandelt geworfene Exceptions
         // und fehlgeschlagene Results.
         catch(exception: Exception) {
            if (exception is CancellationException) throw exception
            currentCoroutineContext().ensureActive()

            _effects.showError(R.string.error_person_remove, exception)
         }
      }
   }

   // Ein Listen-Callback kann nach einer Aktualisierung eintreffen.
   // Das ViewModel prüft deshalb die ID erneut.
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
 * EffectDispatcher versendet Meldungen und Navigation.
 * Übergebene Fehlerursachen werden dort protokolliert;
 * persistente Ladefehler werden hier nur im State abgebildet.
 * Dieses ViewModel besitzt keine Formular- oder Bildbearbeitungssession.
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
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `9761e792d34e38b0f9423df455fd4cce2faa15ea09ebacc9f98bb0c2fd1a6a53`.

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
 * Verbindet den Listen-UiState und die typisierten Effects mit Screen
 * und Host-Callbacks. AppNavigation hält Navigation und Snackbar-Zustand.
 * Der Adapter legt das Scaffold für die Liste fest.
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

   // Der Lifecycle steuert, wann der Adapter den UiState sammelt.
   // Der Job für die Room-Beobachtung gehört weiterhin zum ViewModel.
   val peopleUiState: PeopleUiState
      by viewModel.stateFlow.collectAsStateWithLifecycle()
   val loadFailure = peopleUiState.loadFailure

   // EffectHandler sammelt Effects, solange er komponiert ist.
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
 * AppNavigation besitzt SnackbarHostState, Controller und dessen
 * CoroutineScope. Der Adapter besitzt das Screen-Scaffold mit TopAppBar
 * und SnackbarHost sowie FAB. Nur der aktive Navigationseintrag komponiert
 * einen Host für den gemeinsamen Zustand. Material 3 koordiniert FAB-Position
 * und Snackbar-Abstand. innerPadding wird einmal angewendet und konsumiert;
 * manuelle Abstandsformeln entfallen. Loading und LoadFailure bleiben
 * dauerhafte UiState-Darstellungen; Retry ist ein Intent.

 * Effects übergeben Meldungen und Navigation an Host-Callbacks.
 * Der Screen rendert Zustand und meldet Aktionen zurück,
 * ohne Snackbar- oder Navigationsverwaltung. Ein Scaffold
 * ist ein Layout-Container und keine Architekturgrenze.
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
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `dda140a42dad2ae551fafecaff792724e59b6204ef794385fae2a27d51586691`.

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
 * Lädt einzelne Personen und führt Schreiboperationen mit Room aus.
 * Das Repository konvertiert DTOs und prüft das Schreibergebnis.
 * Use Cases koordinieren die Bildbearbeitung. resultOf meldet Fehler als Result
 * und gibt Coroutine-Abbrüche weiter.
 */
class PersonRepository(
   private val _personDao: IPersonDao,
) : IPersonRepository {
   // Fehlt die Zeile, bleibt das Ergebnis erfolgreich und enthält null.
   override suspend fun findById(id: String): Result<Person?> =
      resultOf(
         block = { _personDao.findById(id)?.toPerson() }
      )

   override suspend fun create(person: Person): Result<Unit> =
      resultOf(
         block = {
            val rowId = _personDao.insert(person.toPersonDto())
            // Der Rückgabewert des DAO zeigt, ob eine Zeile eingefügt wurde.
            checkInserted(rowId)
            Alog.d(TAG, "create: $person")
         }
      )

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(
         block = {
            val rowsAffected = _personDao.update(person.toPersonDto())
            // Die Prüfung meldet eine fehlende Aktualisierung als Fehler.
            checkUpdated(rowsAffected)
            Alog.d(TAG, "update: $person")
         }
      )

   override suspend fun remove(person: Person): Result<Unit> =
      resultOf(
         block = {
            val rowsAffected = _personDao.delete(person.toPersonDto())
            // Der Use Case veranlasst die Bildbereinigung
            // erst nach erfolgreicher Löschung der Zeile.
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
 * Result vereinheitlicht Fehlerergebnisse, während Cancellation
 * weitergegeben wird. Die Listenbeobachtung liegt im ReadModel;
 * Bild-Commit und Dateicleanup liegen in Use Cases beziehungsweise Bildsession.
 * Dadurch bleiben die Zuständigkeiten sichtbar.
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
