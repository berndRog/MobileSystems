package de.rogallab.mobile.ui.people.create_detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.ui.people.PersonValidator
import de.rogallab.mobile.ui.people.normalized
import de.rogallab.mobile.ui.people.toNullableInput
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

class PersonViewModel(
   val personId: String?,
   private val _repository: IPersonRepository,
   private val _stringProvider: IStringProvider,
   private val _validator: PersonValidator
) : ViewModel() {

   // Eine null- oder leere ID kennzeichnet eine neu anzulegende Person.
   private val _personId = personId?.toNullableInput()

   // Der initiale State hängt davon ab, ob eine Person angelegt oder bearbeitet wird.
   private val _initialState =
      if (_personId == null) PersonUiState(isNew = true,  isLoading = false)
      else                   PersonUiState(isNew = false, isLoading = true)

   // StateFlow PersonUiState
   private val _stateFlow = MutableStateFlow(_initialState)
   val stateFlow = _stateFlow.asStateFlow()

   // Für einen Detail-Screen die vorhandene Person laden.
   init {
      if (!_stateFlow.value.isNew) loadPerson(_personId!!)
   }

   // Vorhandene Person im Detailmodus laden.
   private fun loadPerson(id: String) {

      // Den Ladeversuch vor dem Start markieren, damit Retry-Aufrufe nicht überlappen.
      _stateFlow.update { state -> state.copy(isLoading = true) }

      viewModelScope.launch {

         delay(1000) // Ladeverzögerung simulieren

         // Person anhand ihrer ID aus dem Repository laden.
         _repository.findById(id)   // Result<Person?> wird zurückgegeben

            // Erfolgreiches Repository-Ergebnis verarbeiten
            .onSuccess { person ->
               // Die geladene Person speichern.
               if (person != null) {
                  Alog.d(TAG, "_repository.findById.onSuccess: $person")
                  _stateFlow.update { state -> state.copy(person = person) }
               }
               // Ein erfolgreiches Result kann weiterhin null enthalten, wenn keine Person existiert.
               else {
                  val error = _stringProvider.getString(R.string.error_person_not_found)
                  Alog.d(TAG, "_repository.findById.onSuccess (error): $error")
               }
            }

            // Als Result.failure zurückgegebenen Repository-Fehler verarbeiten
            .onFailure { throwable ->
               // CancellationException weiterwerfen, damit der Coroutine-Abbruch weitergegeben wird.
               if (throwable is CancellationException) throw throwable
               var error = _stringProvider.getString(R.string.error_person_load)
               Alog.e(TAG, error)
            }

         // Das Loading-Flag unabhängig von Erfolg oder Fehler zurücksetzen.
         _stateFlow.update { state -> state.copy(isLoading = false) }
      }
   }

   // Dispatcher: Intent in eine Action überführen.
   fun onIntent(intent: PersonIntent) {
      Alog.d(TAG, "intent: $intent")
      when (intent) {
         is PersonIntent.FirstNameChange -> changeFirstName(intent.firstName)
         is PersonIntent.LastNameChange -> changeLastName(intent.lastName)
         is PersonIntent.EmailChange -> changeEmail(intent.email)
         is PersonIntent.PhoneChange -> changePhone(intent.phone)
         is PersonIntent.Save -> save()
         is PersonIntent.Cancel -> cancel()
      }
   }

   private fun changeFirstName(firstName: String) =
      _stateFlow.update { state ->
         state.copy(person = state.person.copy(firstName = firstName))
      }

   private fun changeLastName(lastName: String) =
      _stateFlow.update { state ->
         state.copy(person = state.person.copy(lastName = lastName))
      }

   private fun changeEmail(email: String) {
      _stateFlow.update { state ->
         state.copy(person = state.person.copy(email = email.toNullableInput()))
      }
   }

   private fun changePhone(phone: String) {
      _stateFlow.update { state ->
         state.copy(person = state.person.copy(phone = phone.toNullableInput()))
      }
   }

   // Die aktuelle Person validieren und speichern.
   private fun save() {

      // Mehrere gleichzeitige Save-Operationen verhindern
      if (_stateFlow.value.isSaving || _stateFlow.value.isLoading)
         return

      // Den normalisierten Stand auch bei fehlgeschlagener Validierung veröffentlichen.
      val person = _stateFlow.value.person.normalized()
      _stateFlow.update { state -> state.copy(person = person) }

      // Vor dem Repository-Zugriff die vollständige Person validieren.
      val error = _validator.validatePerson(person)
      if (error != null) {
         Alog.d(TAG, "error: $error")
         return
      }

      // Den laufenden Save sowohl für die UI als auch für den Mehrfach-Save-Guard sichtbar machen.
      _stateFlow.update { state -> state.copy(isSaving = true) }

      viewModelScope.launch {

         // Neue Person anlegen oder vorhandene Person aktualisieren.
         val result =
            if (_stateFlow.value.isNew) _repository.create(person)
            else                        _repository.update(person)

         result
            // Repository-Ergebnis behandeln und einen Erfolgs-Effect senden.
            .onSuccess {
               var message = _stringProvider.getString(R.string.message_person_saved, person.fullName)
               Alog.i(TAG, message)
            }

            // Repository-Fehler behandeln und einen einmaligen Fehler-Effect senden.
            .onFailure {
               var error = _stringProvider.getString(R.string.error_person_save)
               Alog.e(TAG, error)
            }

         // Das Saving-Flag unabhängig von Erfolg oder Fehler zurücksetzen.
         _stateFlow.update { state  -> state.copy(isSaving = false) }
      }
   }

   private fun cancel() {

      if (_stateFlow.value.isSaving) return

      _stateFlow.update { state ->
         state.copy(person = state.person.copy(firstName = "", lastName = ""))
      }
   }

   companion object {
      private const val TAG = "<-PersonViewModel"
   }
}