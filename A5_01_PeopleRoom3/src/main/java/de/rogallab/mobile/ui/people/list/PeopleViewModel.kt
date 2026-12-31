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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PeopleViewModel(
   private val _readModel: IPersonReadModel,     // Liste lesen: fertige Einträge (ReadModel)
   private val _repository: IPersonRepository,   // Person löschen (Room)
   private val _strings: IStringProvider,        // Texte aus Ressourcen, ohne Context
   effectDelegate: EffectDelegate<PeopleEffect>, // Effects; by reicht sie ohne eigenen Code weiter
   private val _timing: AppTiming,               // Pausen für Laden/Löschen (Tests: 0)
) : ViewModel(), IEffectSource<PeopleEffect> by effectDelegate {
   // Strings auflösen, Fehler loggen, Effect senden
   private val _effects = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = _strings,
      _errorEffect = { PeopleEffect.ShowError(it) },
      _messageEffect = { PeopleEffect.ShowMessage(it) },
      _tag = "<-PeopleViewModel",
   )
   private val _stateFlow = MutableStateFlow(PeopleUiState())
   val stateFlow = _stateFlow.asStateFlow()
   private var _observation: Job? = null // Retry beendet damit die alte Beobachtung

   init {
      observePeople() // beobachtet Room: Änderungen kommen ohne neuen Abruf
   }

   // einziger Eingang: Dispatcher für UI-Aktionen
   fun onIntent(intent: PeopleIntent) {
      Alog.d("<-PeopleViewModel", "intent: $intent")
      when (intent) {
         // Retry nur nach einem Fehler
         PeopleIntent.RetryLoad -> if (_stateFlow.value.loadFailure != null) observePeople()
         // ViewModel navigiert nicht: meldet das Ziel (null = neue Person)
         PeopleIntent.Create -> _effects.launchEmit(PeopleEffect.NavigateTo(null))
         is PeopleIntent.Update -> _effects.launchEmit(PeopleEffect.NavigateTo(intent.personId))
         // zwei Schritte: erst Rückfrage, dann löschen (Wischen passiert leicht)
         is PeopleIntent.RequestRemove -> requestRemove(intent.personId)
         is PeopleIntent.ConfirmRemove -> confirmRemove(intent.personId)
      }
   }

   private fun observePeople() {
      _observation?.cancel() // alte Beobachtung beenden
      // neuer Versuch: alter Fehler weg
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }
      _observation = viewModelScope.launch {
         delay(_timing.delayRead) // Pause macht isLoading sichtbar (Tests: AppTiming = 0)
         _readModel.observeListItems().collect { result ->
            result
               .onSuccess { items ->
                  _stateFlow.update { it.copy(listItems = items, isLoading = false) }
               }
               .onFailure {
                  // Log: technischer Grund
                  Alog.e("<-PeopleViewModel", "Failed to observe people", it)
                  val message = _strings.getString(R.string.error_people_observe)
                  _stateFlow.update { it.copy(loadFailure = message, isLoading = false) }
               }
         }
      }
   }

   private fun requestRemove(id: String) {
      val item = findPerson(id) ?: return
      _effects.launchEmit(
         PeopleEffect.ConfirmRemove(
            message = _strings.getString(R.string.message_person_remove_confirm, item.fullName),
            actionLabel = _strings.getString(R.string.action_confirm),
            personId = item.id,
         ),
      )
   }

   private fun confirmRemove(id: String) {
      val item = findPerson(id) ?: return
      // kein UiState-Update: Room sendet nach dem Write die neue Liste
      viewModelScope.launch {
         delay(_timing.delayWrite) // Pause: Liste ändert sich erst nach dem Write
         _repository.remove(id)
            .onSuccess { _effects.showMessage(R.string.message_person_removed, item.fullName) }
            .onFailure { _effects.showError(R.string.error_person_remove, it) }
      }
   }

   // Liste kann sich seit der Geste geändert haben
   private fun findPerson(id: String): PersonListItem? {
      val item = _stateFlow.value.listItems.find { it.id == id }
      // noch keine Coroutine: launchShowError startet eine
      if (item == null) _effects.launchShowError(R.string.error_person_not_found)
      return item
   }
}

/*
 * Didaktik
 * Die Liste ist reaktiv. Das ViewModel beobachtet einen Flow aus dem
 * ReadModel. Nach jedem Write sendet Room eine neue Liste. Das gilt auch für
 * Änderungen aus dem Editor.
 *
 * Eine Wischgeste kommt hier als Intent an. Update öffnet die Person.
 * RequestRemove fragt über einen Effect nach. Erst ConfirmRemove löscht.
 * Dazwischen entscheidet der Nutzer in der Snackbar.
 *
 * confirmRemove entfernt die Person nicht selbst aus dem UiState. Es löscht nur
 * die Zeile in Room. Room bleibt damit die einzige maßgebliche Datenquelle.
 *
 * Ein Lesefehler beendet den Flow. Der Fehler bleibt im UiState sichtbar. Retry
 * startet eine neue Beobachtung.
 *
 * Lesen und Schreiben sind getrennt. Die Liste liest PersonListItem aus dem
 * ReadModel. Löschen läuft weiter über das Repository.
 *
 * Lernziele
 * - Sie können eine Geste als Intent verarbeiten.
 * - Sie können eine Rückfrage vor dem Löschen umsetzen.
 * - Sie können einen Flow aus einem ReadModel mit einem UiState verbinden.
 */
