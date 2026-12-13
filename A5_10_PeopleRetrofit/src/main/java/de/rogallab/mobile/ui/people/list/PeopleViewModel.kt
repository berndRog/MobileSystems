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
