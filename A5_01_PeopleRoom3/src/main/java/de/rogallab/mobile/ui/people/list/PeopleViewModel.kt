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
 * Observes display projections and coordinates retry and confirmed deletion.
 * The read model owns the query projection; the delete use case owns row and file cleanup.
 * List failures are persistent state, not transient error effects.
 */
class PeopleViewModel(
   private val _readModel: IPersonReadModel,
   private val _personUcDelete: PersonUcDelete,
   private val _stringProvider: IStringProvider,
   private val _effectDelegate: EffectDelegate<PeopleEffect>,
   private val _timing: AppTiming = AppTiming(),
) : ViewModel(), IEffectSource<PeopleEffect> by _effectDelegate {

   // Prepare messages without changing the operation's coroutine or effect transport.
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

   // Turn list actions into observation, confirmation or navigation requests.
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

   // Publish a load failure before cancelling its collector. Retry first waits
   // for the old collector's cleanup, so two Room observations do not overlap.
   private fun observePeople() {
      val previousJob = _observeJob

      // Mark the attempt before another Retry intent can arrive.
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }

      _observeJob = viewModelScope.launch {

         // Wait until the previous collector has finished its cleanup
         previousJob?.cancelAndJoin()
         currentCoroutineContext().ensureActive()

         try {

            delay(_timing.delayRead)

            _readModel.observeListItems().collect { result: Result<List<PersonListItem>> ->
               // Ignore emissions received after this collector was cancelled.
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
                     // End this failed observation. Retained items are not removed;
                     // Retry creates a new collection after cancelAndJoin completes.
                     currentCoroutineContext().cancel()
                     currentCoroutineContext().ensureActive()
                  }
            }
         }
         catch (e: CancellationException) { throw e }

         catch (e: Exception) {
            // Ensure that the coroutine is still active
            currentCoroutineContext().ensureActive()
            _stateFlow.update {
               it.copy(isLoading = false,
                  loadFailure = _stringProvider.getString(R.string.error_people_observe))
            }
         }
      }
   }

   // Resolve display text from the projection, then request an action Snackbar.
   // Its host callback sends ConfirmRemove only when the user chooses the action.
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

   // Keep the projection's name for feedback, but pass only the id for deletion.
   // The use case reloads the current row and image path before removing it.
   private fun confirmRemove(personId: String) {
      val item = findPerson(personId) ?: return
      viewModelScope.launch {

         try {
            delay(_timing.delayWrite)

            _personUcDelete(item.id).getOrThrow()

            // Ensure that the coroutine is still active.
            currentCoroutineContext().ensureActive()

            // Emit a success message.
            _effects.showMessage(R.string.message_person_removed, item.fullName)
         }

         // Preserve cooperative coroutine cancellation.
         catch(e: CancellationException) { throw e }

         // Handle Result failures and directly thrown exceptions.
         catch(e: Exception) {
            if (e is CancellationException) throw e
            currentCoroutineContext().ensureActive()

            _effects.showError(R.string.error_person_remove, e)
         }
      }
   }

   // A row action may outlive its list item; report absence instead of deleting blindly.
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
