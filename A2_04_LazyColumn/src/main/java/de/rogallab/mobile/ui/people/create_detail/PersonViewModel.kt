package de.rogallab.mobile.ui.people.create_detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PersonViewModel(
   private val _repository: IPersonRepository,
) : ViewModel() {

   // Nur das ViewModel ändert den UiState.
   private val _stateFlow = MutableStateFlow(PersonUiState())
   val stateFlow = _stateFlow.asStateFlow()

   // onIntent ist der einzige öffentliche Einstieg.
   fun onIntent(intent: PersonIntent) {
      Alog.d("<-PersonViewModel", "intent: $intent")
      when (intent) {
         is PersonIntent.FirstNameChange -> updateForm { it.copy(firstName = intent.firstName) }
         is PersonIntent.LastNameChange -> updateForm { it.copy(lastName = intent.lastName) }
         PersonIntent.Save -> save()
         PersonIntent.Cancel -> _stateFlow.value = PersonUiState()
      }
   }

   // Save zeigt die getrimmten Namen. Erst nach Erfolg leert sich das Formular.
   private fun save() {
      val form = _stateFlow.value.form.normalized()
      updateForm { form }
      val person = form.toPerson()
      Alog.d("<-PersonViewModel", "save: $person")
      viewModelScope.launch {
         _repository.create(person)
            .onSuccess {
               Alog.d("<-PersonViewModel", "success (save: $person)")
               _stateFlow.value = PersonUiState()
            }
            .onFailure { failure -> Alog.d("<-PersonViewModel", "failure ${failure.message}") }
      }
   }

   private fun updateForm(change: (PersonForm) -> PersonForm) {
      _stateFlow.update { it.copy(form = change(it.form)) }
   }
}

/*
 * Didaktik
 * Bei MVI kennt die UI nur eine Funktion des ViewModels: onIntent. Jede Aktion
 * ist ein Objekt vom Typ PersonIntent. when ordnet jedem Intent seine Aktion
 * zu.
 *
 * PersonIntent ist ein sealed interface. Der Compiler kennt damit alle
 * möglichen Intents. Fehlt im when ein Fall, meldet er einen Fehler.
 *
 * Lernziele
 * - Sie können Benutzeraktionen als Intents modellieren.
 * - Sie können MVI und MVVM am Aufruf des ViewModels unterscheiden.
 */
