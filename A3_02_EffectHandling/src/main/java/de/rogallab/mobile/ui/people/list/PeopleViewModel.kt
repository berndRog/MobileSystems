package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.shared.domain.IEffectSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

class PeopleViewModel(
   private val _repository: IPersonRepository,
   private val _stringProvider: IStringProvider,
   private val _effectDelegate: EffectDelegate<PeopleEffect>,
) : ViewModel(), IEffectSource<PeopleEffect> by _effectDelegate {

   // Meldungsaufbereitung und Transport teilen ein fachliches Delegate.
   private val _effects = EffectDispatcher<PeopleEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { PeopleEffect.ShowError(it) },
      _messageEffect = { PeopleEffect.ShowMessage(it) },
      _tag = TAG,
   )

   // StateFlow PeopleUiState
   private val _stateFlow = MutableStateFlow(PeopleUiState())
   val stateFlow = _stateFlow.asStateFlow()

   // Job zur Beobachtung von Repository-Änderungen
   private var _observeJob: Job? = null

   // Die reaktive Beobachtung starten
   init {
      Alog.i(TAG, "init: observePeople()")
      observePeople()
   }

   // Repository beobachten und Listen-State aktualisieren.
   private fun observePeople() {
      // Vor einem neuen Beobachtungs-Job den vorhandenen Job abbrechen.
      _observeJob?.cancel()

      // Den Ladeversuch vor dem Start markieren, damit Retry-Aufrufe nicht überlappen.
      _stateFlow.update { state ->
         state.copy(isLoading = true, loadFailure = null)
      }

      _observeJob = viewModelScope.launch {

         delay(1000)

         // Erfolgreiche Room-Emissionen halten die Liste aktuell.
         // Result.failure beendet diesen Collector. Erst RetryLoad startet eine neue Beobachtung.
         _repository.observeAll().collect { result ->
            result
               // Bei erfolgreicher Repository-Operation den UI-State mit der Personenliste aktualisieren.
               .onSuccess { people ->
                  currentCoroutineContext().ensureActive()
                  _stateFlow.update { state ->
                     state.copy(people = people, isLoading = false, loadFailure = null)
                  }
               }

               // Bei fehlgeschlagener Repository-Operation eine Fehlermeldung im UI-State setzen.
               .onFailure { throwable ->
                  if (throwable is CancellationException) throw throwable
                  currentCoroutineContext().ensureActive()
                  val error = _stringProvider.getString(R.string.error_people_observe)
                  Alog.e(TAG, error, throwable)
                  _stateFlow.update { state ->
                     state.copy(isLoading = false, loadFailure = error)
                  }
               }
         }
      }
   }

   // Eingehende UI-Intents an die zugehörige Action weiterleiten.
   fun onIntent(intent: PeopleIntent) {
      Alog.d(TAG, "intent: $intent")

      when (intent) {
         PeopleIntent.Create -> {}     //navigateToPerson(null)
         is PeopleIntent.Detail -> {}  //navigateToPerson(intent.personId)
         is PeopleIntent.Remove -> remove(intent.person)
         PeopleIntent.RetryLoad ->
            if (!_stateFlow.value.isLoading && _stateFlow.value.loadFailure != null) {
               observePeople()
            }
      }
   }

   // Eine Person aus dem Repository entfernen.
   private fun remove(person: Person) {
      viewModelScope.launch {
         _repository.remove(person)
            .onSuccess {
               _effects.showMessage(R.string.message_person_removed, person.fullName)
            }
            .onFailure { throwable ->
               _effects.showError(R.string.error_person_remove, throwable)
            }
      }
   }

   companion object {
      private const val TAG = "<-PeopleViewModel"
   }
}

/*
 * Didaktik und Lernziele
 *
 * - PeopleUiState beschreibt den dauerhaften Zustand der Personenliste.
 *   Änderungen verwenden konsequent state: PeopleUiState als Lambda-Parameter.
 *
 * - Ein Listen-Ladefehler bleibt im State sichtbar. Erst RetryLoad startet
 *   einen neuen Collector; erfolgreiche Room-Emissionen aktualisieren die Liste.
 * - Fehler einzelner Benutzeraktionen bleiben einmalige ShowError-Effects.
 *
 * - Create und Detail bleiben in A3_02 ohne Navigationsfunktion; A3_03
 *   ergänzt den Backstack.
 *
 * - EffectDispatcher löst Ressourcen für Aktionsmeldungen auf, erzeugt
 *   typisierte Effects und protokolliert übergebene Fehler einmal.
 *   Die Effects transportieren weiterhin fertige Strings.
 *
 * - Ladefehler werden weiterhin im ViewModel lokalisiert, protokolliert und
 *   im UiState gespeichert. Cancellation wird nicht als Ladefehler behandelt.
 *
 * - showError und showMessage verwenden die bereits laufende Lösch-Coroutine.
 *   Ein zusätzlicher launch-Aufruf würde den Versand vom Vorgang lösen.
 *   Dispatcher und IEffectSource verwenden denselben EffectDelegate.
 *
 * Lernziele:
 *
 * - Gemeinsame Effect-Infrastruktur in mehreren ViewModels einsetzen.
 * - Dauerhafte Ladefehler von einmaligen Aktionsfehlern unterscheiden.
 * - Effects ohne Navigation kennenlernen.
 * - Meldungsaufbereitung im Dispatcher vom Transport im Delegate unterscheiden.
 * - Suspendierend innerhalb einer bestehenden Coroutine senden.
 */
