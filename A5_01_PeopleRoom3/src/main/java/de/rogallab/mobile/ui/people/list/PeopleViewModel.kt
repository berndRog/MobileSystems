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
