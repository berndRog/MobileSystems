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
