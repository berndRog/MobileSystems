package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.data.network.HttpRequestException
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
   private val _readModel: IPersonReadModel,     // Liste lesen: fertige Einträge (ReadModel)
   private val _repository: IPersonRepository,   // Person löschen (Webservice)
   private val _strings: IStringProvider,        // Texte aus Ressourcen, ohne Context
   effectDelegate: EffectDelegate<PeopleEffect>, // Effects; by reicht sie weiter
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
   private var _readJob: Job? = null // laufender Abruf: ein neuer ersetzt ihn

   // einziger Eingang: Dispatcher für UI-Aktionen
   fun onIntent(intent: PeopleIntent) {
      Alog.d("<-PeopleViewModel", "intent: $intent")
      when (intent) {
         // Adapter sendet Read, sobald die Liste aktiv wird (init lüde nur einmal)
         PeopleIntent.Read -> readPeople()
         // Retry nur nach einem Fehler, nicht doppelt
         PeopleIntent.RetryLoad -> if (_stateFlow.value.loadFailure != null && !_stateFlow.value.isLoading) readPeople()
         // ViewModel navigiert nicht: meldet das Ziel (null = neue Person)
         PeopleIntent.Create -> _effects.launchEmit(PeopleEffect.NavigateTo(null))
         is PeopleIntent.Update -> _effects.launchEmit(PeopleEffect.NavigateTo(intent.personId))
         // zwei Schritte: erst Rückfrage, dann löschen (Wischen passiert leicht)
         is PeopleIntent.RequestRemove -> requestRemove(intent.personId)
         is PeopleIntent.ConfirmRemove -> confirmRemove(intent.personId)
      }
   }

   private fun readPeople() {
      _readJob?.cancel() // abgebrochener Abruf ändert den UiState nicht mehr
      _stateFlow.update { it.copy(isLoading = true) } // loadFailure bleibt bis zum Erfolg
      _readJob = viewModelScope.launch {
         _readModel.selectListItems()
            .onSuccess { items ->
               _stateFlow.update { it.copy(listItems = items, isLoading = false, loadFailure = null) }
            }
            .onFailure { throwable ->
               // Log: technischer Grund
               Alog.e("<-PeopleViewModel", "Failed to read people", throwable)
               val fallback = _strings.getString(R.string.error_people_observe)
               val message = throwable.userMessageOr(fallback, _strings)
               // bisherige Liste bleibt im UiState
               _stateFlow.update { it.copy(loadFailure = message, isLoading = false) }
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
      viewModelScope.launch {
         _repository.remove(id)
            .onSuccess {
               // nach DELETE neu laden; scheitert nur das, ist es ein Ladefehler
               readPeople()
               _effects.showMessage(R.string.message_person_removed, item.fullName)
            }
            .onFailure {
               val fallback = _strings.getString(R.string.error_person_remove)
               // HTTP 409: Person hat noch Autos oder Probefahrten
               val message = if (it is HttpRequestException && it.code == 409) {
                  _strings.getString(R.string.error_person_has_relations)
               } else {
                  it.userMessageOr(fallback, _strings)
               }
               _effects.showError(message, it)
            }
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
 * REST liefert keine Änderungen von selbst. Jeder Read ruft die Liste einmal
 * vom Server ab. Der Adapter sendet Read, sobald die Liste aktiv wird. Nach
 * einem Delete lädt das ViewModel die Liste selbst neu.
 *
 * Eine Wischgeste kommt hier als Intent an. Update öffnet die Person.
 * RequestRemove fragt über einen Effect nach. Erst ConfirmRemove löscht.
 * Dazwischen entscheidet der Nutzer in der Snackbar.
 *
 * confirmRemove entfernt die Person nicht selbst aus dem UiState. Der
 * Server bleibt damit die einzige maßgebliche Datenquelle.
 *
 * Ein Lesefehler bleibt im UiState, bis ein Abruf gelingt. Auch während
 * Retry bleibt er sichtbar. Sonst würde kurz die alte Liste aufblitzen, als
 * wäre der Server wieder erreichbar.
 *
 * Lernziele
 * - Sie können einen One-Shot Read mit einem UiState verbinden.
 * - Sie können begründen, wann die Liste neu geladen wird.
 * - Sie können eine Rückfrage vor dem Löschen umsetzen.
 */
