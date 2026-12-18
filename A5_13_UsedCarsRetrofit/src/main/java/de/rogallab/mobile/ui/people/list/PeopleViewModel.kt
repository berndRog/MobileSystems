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
         // Ein Doppelklick auf Retry startet keinen zweiten Abruf.
         PeopleIntent.RetryLoad -> if (state.value.loadFailure != null && !state.value.isLoading) readPeople()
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
      // loadFailure bleibt stehen, bis ein Abruf gelingt.
      state.update { it.copy(isLoading = true) }
      readJob = viewModelScope.launch {
         readModel.selectListItems().onSuccess { items ->
            state.update { it.copy(listItems = items, isLoading = false, loadFailure = null) }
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
               // HTTP 409: Die Person hat noch Autos oder Probefahrten.
               val message = if (it is HttpRequestException && it.code == 409) {
                  strings.getString(R.string.error_person_has_relations)
               } else {
                  it.userMessageOr(fallback, strings)
               }
               effectsOut.showError(message, it)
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
 * Ein Lesefehler bleibt im UiState, bis ein Abruf gelingt. Auch während
 * Retry bleibt er sichtbar. Sonst würde kurz die alte Liste aufblitzen, als
 * wäre der Server wieder erreichbar.
 *
 * Lernziele
 * - Sie können einen One-Shot Read mit einem UiState verbinden.
 * - Sie können begründen, wann die Liste neu geladen wird.
 * - Sie können eine Rückfrage vor dem Löschen umsetzen.
 */
