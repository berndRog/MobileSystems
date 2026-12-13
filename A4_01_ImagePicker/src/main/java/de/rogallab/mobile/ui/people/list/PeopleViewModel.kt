package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import de.rogallab.mobile.AppTiming
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.usecases.PersonUcDelete
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.shared.domain.IEffectSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PeopleViewModel(
   private val _repository: IPersonRepository,
   private val _personUcDelete: PersonUcDelete,
   private val _stringProvider: IStringProvider,
   private val _effectDelegate: EffectDelegate<PeopleEffect>,
   private val _timing: AppTiming = AppTiming(),
) : ViewModel(), IEffectSource<PeopleEffect> by _effectDelegate {

   // Meldungen über denselben Delegate vorbereiten, den IEffectSource bereitstellt.
   private val _effects = EffectDispatcher<PeopleEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { PeopleEffect.ShowError(it) },
      _messageEffect = { PeopleEffect.ShowMessage(it) },
      _tag = TAG,
   )

   // StateFlow hält die persistente Personenliste und den Ladefehler.
   private val _stateFlow = MutableStateFlow(PeopleUiState())
   val stateFlow: StateFlow<PeopleUiState> = _stateFlow.asStateFlow()

   // Job zur Beobachtung von Repository-Änderungen
   private var _observeJob: Job? = null

   // Die reaktive Beobachtung starten
   init {
      Alog.i(TAG, "init: observePeople()")
      observePeople()
   }

   // Eingehende UI-Intents an die zugehörige Action weiterleiten.
   fun onIntent(intent: PeopleIntent) {
      Alog.d(TAG, "intent: $intent")

      when (intent) {
         PeopleIntent.Create -> _effects.launchEmit(PeopleEffect.NavigateTo(null))
         is PeopleIntent.Detail -> _effects.launchEmit(PeopleEffect.NavigateTo(intent.personId))
         is PeopleIntent.RequestRemove -> requestRemove(intent.personId)
         is PeopleIntent.ConfirmRemove -> confirmRemove(intent.personId)
         PeopleIntent.RetryLoad ->
            if (!_stateFlow.value.isLoading && _stateFlow.value.loadFailure != null) {
               observePeople()
            }
      }
   }

   // Repository beobachten und Listen-State aktualisieren.
   private fun observePeople() {
      val previousJob = _observeJob

      // Den Versuch markieren, bevor ein weiterer Retry-Intent eintreffen kann.
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }

      _observeJob = viewModelScope.launch {
         // Warten, bis der vorherige Collector seine Bereinigung abgeschlossen hat.
         previousJob?.cancelAndJoin()
         currentCoroutineContext().ensureActive()

         delay(_timing.delayRead)

         _repository.observeAll().collect { result ->
            // Nach Abbruch dieses Collectors eintreffende Emissionen ignorieren.
            currentCoroutineContext().ensureActive()

            result
               .onSuccess { people ->
                  _stateFlow.update {
                     it.copy(people = people, isLoading = false, loadFailure = null)
                  }
               }
               .onFailure { error ->
                  // Cancellation ist Kontrollfluss, kein anzuzeigender fachlicher Fehler.
                  if (error is CancellationException) throw error
                  val message = _stringProvider.getString(R.string.error_people_observe)
                  Alog.e(TAG, message, error)
                  _stateFlow.update {
                     it.copy(isLoading = false, loadFailure = message)
                  }

                  // Diesen Collector beenden, nicht einen neueren im Feld gespeicherten Job.
                  currentCoroutineContext().cancel()
                  currentCoroutineContext().ensureActive()
               }
         }
      }
   }

   // Ein Swipe fordert vor jeder Löschung eine Bestätigung an.
   private fun requestRemove(personId: String) {
      val person = findPerson(personId) ?: return
      viewModelScope.launch {
         _effects.emit(PeopleEffect.ConfirmRemove(
            message = _stringProvider.getString(
               R.string.message_person_remove_confirm, person.fullName
            ),
            actionLabel = _stringProvider.getString(R.string.action_confirm),
            personId = person.id,
         ))
      }
   }

   // Die bestätigte Action übergibt nur die ID; der Use Case lädt die Person erneut.
   private fun confirmRemove(personId: String) {
      val person = findPerson(personId) ?: return
      viewModelScope.launch {
         delay(_timing.delayWrite)
         _personUcDelete(person.id)
            .onSuccess {
               currentCoroutineContext().ensureActive()
               _effects.showMessage(R.string.message_person_removed, person.fullName)
            }
            .onFailure { error ->
               if (error is CancellationException) throw error
               currentCoroutineContext().ensureActive()
               _effects.showError(R.string.error_person_remove, error)
            }
      }
   }

   private fun findPerson(personId: String): Person? {
      val person = _stateFlow.value.people.find { it.id == personId }
      if (person == null) _effects.launchShowError(R.string.error_person_not_found)
      return person
   }

   companion object {
      private const val TAG = "<-PeopleViewModel"
   }
}

/*
 * Didaktik und Lernziele
 *
 * - A4_01_ImagePicker behält Swipe-to-Detail und Swipe-to-Delete bei, verzichtet
 *   aber bewusst auf den zusätzlichen Undo-Zustand. Dadurch bleibt der allgemeine
 *   ImagePicker-Schritt unabhängig von der aufwändigeren Undo-Mechanik.
 *
 * - Swipe-to-Delete erzeugt zunächst PeopleIntent.RequestRemove. Das Repository
 *   wird dabei noch nicht verändert. Stattdessen erzeugt das ViewModel
 *   PeopleEffect.ConfirmRemove mit Meldung, Action-Label und Person-ID.
 *
 * - Erst wenn die Action der Snackbar gewählt wurde, sendet die UI
 *   PeopleIntent.ConfirmRemove. Danach wird PersonUcDelete ausgeführt.
 *   Wird die Snackbar verworfen oder läuft sie ab, bleibt die Person unverändert.
 *
 * - Nach der Bestätigung delegiert PeopleViewModel die zusammengesetzte
 *   Operation an PersonUcDelete. Dieser entfernt zuerst den Datensatz und
 *   anschließend die zugehörige Bilddatei aus dem privaten App-Speicher.
 *
 * - Ein VisualRemovalDelegate, pending Removals und ein Restore-State sind in
 *   A4_01 deshalb nicht erforderlich. Der Schwerpunkt bleibt die Bildverwaltung.
 *
 * - EffectDispatcher übernimmt einfache Meldungen und deren Fehlerlogging.
 *   Ladefehler bleiben lokalisierter UiState; Text und Action-Label der
 *   fachlichen Löschbestätigung werden weiterhin hier zusammengestellt.
 * - launchEmit startet Navigation aus einem Intent. Laufende Operationen
 *   verwenden showError, showMessage und emit ohne weitere Coroutine.
 * - Retry wartet mit cancelAndJoin auf den bisherigen Collector; ein Fehler
 *   beendet nur dessen eigenen Coroutine-Kontext. Diese Koordination bleibt
 *   unabhängig vom Effect-Versand erhalten.
 *
 * Lernziele:
 *
 * - Gemeinsame Meldungsaufbereitung und fachliche Bestätigung unterscheiden.
 * - Effect-Versand im bestehenden Coroutine-Kontext erhalten.
 *
 * - State, Intent und Effect weiterhin konsequent voneinander unterscheiden.
 * - Eine destruktive Aktion vor der Repository-Änderung bestätigen.
 * - Bestätigungs-Snackbar und Undo als unterschiedliche Konzepte verstehen.
 * - Den ImagePicker ohne zusätzliche Undo-Komplexität weiterverwenden.
 * - UI-Interaktion im ViewModel und Anwendungslogik im Use Case trennen.
 */
