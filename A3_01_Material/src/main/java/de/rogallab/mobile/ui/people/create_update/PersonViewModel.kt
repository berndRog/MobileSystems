package de.rogallab.mobile.ui.people.create_update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PersonViewModel(
   personId: String?,                          // null: neue Person (Create)
   private val _repository: IPersonRepository, // Person lesen und schreiben (Room)
   private val _strings: IStringProvider,      // Texte aus Ressourcen, ohne Context
   private val _validator: PersonValidator,    // dieselben Regeln wie im Screen
   private val _timing: AppTiming,             // Pausen für Loading/Saving (Tests: 0)
) : ViewModel() {

   private val _id = personId?.toNullableInput() // leere ID = keine ID = neue Person

   val personUiState = PersonUiState( // ohne id: Create, mit id: Update
      form = if (_id == null) PersonForm() else PersonForm(id = _id),
      isNew = _id == null
   )

   private val _stateFlow = MutableStateFlow(personUiState) // nur das ViewModel ändert den State
   val stateFlow = _stateFlow.asStateFlow()

   init {
      if (_id != null) load(_id) // nur Update lädt zuerst aus Room
   }

   // einziger Eingang: Dispatcher für UI-Aktionen
   fun onIntent(intent: PersonIntent) {
      val current = _stateFlow.value
      if (!current.mode.allows(intent)) return
      when (intent) {
         is PersonIntent.FirstNameChange -> updateForm { it.copy(firstName = intent.firstName) }
         is PersonIntent.LastNameChange -> updateForm { it.copy(lastName = intent.lastName) }
         is PersonIntent.EmailChange -> updateForm { it.copy(email = intent.email) }
         is PersonIntent.PhoneChange -> updateForm { it.copy(phone = intent.phone) }
         // nur in LoadFailed, also nur beim Update
         PersonIntent.RetryLoad -> load(checkNotNull(_id))
         PersonIntent.Save -> save(current)
         // verwirft Eingaben: neu = leer, Update = neu laden
         PersonIntent.Cancel -> {
            if (_id == null) _stateFlow.value = PersonUiState()
            else load(_id)
         }
      }
   }

   // auch für Retry
   private fun load(id: String) {
      // vor launch: zweiter Intent sieht den Modus sofort
      _stateFlow.update { it.copy(mode = EditorMode.Loading) }
      viewModelScope.launch {
         delay(_timing.delayRead) // Pause macht Loading sichtbar (Tests: AppTiming = 0)
         _repository.findById(id)
            .onSuccess { person ->
               if (person == null) {
                  failLoad(PersonLoadFailure.NotFound(
                     _strings.getString(R.string.error_person_not_found),
                  ))
               } else {
                  _stateFlow.update { it.copy(form = person.toPersonForm(), mode = EditorMode.Ready) }
               }
            }
            .onFailure {
               // Nutzer: Meldung, Log: technischer Grund
               Alog.e("<-PersonViewModel", "Failed to load person", it)
               failLoad(PersonLoadFailure.Failed(_strings.getString(R.string.error_person_load)))
            }
      }
   }

   // Create oder Update
   private fun save(current: PersonUiState) {
      val form = current.form.normalized()
      updateForm { form } // bereinigte Werte sichtbar, auch wenn die Prüfung scheitert
      _validator.validatePerson(form)?.let { error ->
         Alog.d("<-PersonViewModel", "error: $error") // Feld zeigt den Fehler schon
         return
      }
      val person = form.toPerson() // Write mit genau diesem Snapshot
      setMode(EditorMode.Saving)   // vor launch: zweiter Intent sieht den Modus sofort

      viewModelScope.launch {
         delay(_timing.delayWrite) // Pause macht Saving sichtbar
         val result =
            if (current.isNew) _repository.create(person)
            else _repository.update(person)
         result
            .onSuccess {
               // ohne Snackbar: Meldung nur im Log
               Alog.i("<-PersonViewModel", _strings.getString(R.string.message_person_saved, person.fullName))
               if (current.isNew) {
                  _stateFlow.value = PersonUiState() // neue ID: Felder starten leer (key)
               } else {
                  setMode(EditorMode.Ready)
               }
            }
            .onFailure {
               Alog.e("<-PersonViewModel", _strings.getString(R.string.error_person_save), it)
               setMode(EditorMode.Ready) // Eingaben bleiben: korrigieren, erneut speichern
            }
      }
   }

   // update ist atomar: keine Änderung geht verloren
   private fun updateForm(change: (PersonForm) -> PersonForm) {
      _stateFlow.update { it.copy(form = change(it.form)) }
   }

   private fun setMode(mode: EditorMode) {
      _stateFlow.update { it.copy(mode = mode) }
   }

   private fun failLoad(failure: PersonLoadFailure) {
      _stateFlow.update { it.copy(mode = EditorMode.LoadFailed(failure)) }
   }
}

/*
 * Didaktik
 * Die Daten laufen in eine Richtung. Der Screen meldet einen Intent. Das
 * ViewModel ändert den UiState. Compose zeichnet danach den neuen Zustand.
 * Dieses Muster heißt Unidirectional Data Flow.
 *
 * Beim Tippen übernimmt das ViewModel jeden Text unverändert. Erst Save
 * entfernt Leerzeichen am Rand, prüft das Formular und bildet daraus eine
 * Person.
 *
 * Das Repository liefert ein Result. onSuccess und onFailure behandeln beide
 * Fälle direkt am Aufruf. Ein Ladefehler steht im UiState. Das Ergebnis von
 * Save steht nur im Log.
 *
 * Lernziele
 * - Sie können den Weg vom Intent bis zum neuen UiState verfolgen.
 * - Sie können die Schritte von Save in der richtigen Reihenfolge nennen.
 * - Sie können erlaubte Aktionen aus einem Modus ableiten.
 */
