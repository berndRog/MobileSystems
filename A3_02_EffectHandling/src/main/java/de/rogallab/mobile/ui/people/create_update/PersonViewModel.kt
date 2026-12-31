package de.rogallab.mobile.ui.people.create_update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PersonViewModel(
   personId: String?,                            // null: neue Person (Create)
   private val _repository: IPersonRepository,   // Person lesen und schreiben (Room)
   private val _strings: IStringProvider,        // Texte aus Ressourcen, ohne Context
   private val _validator: PersonValidator,      // dieselben Regeln wie im Screen
   effectDelegate: EffectDelegate<PersonEffect>, // Effects; by reicht sie ohne eigenen Code weiter
   private val _timing: AppTiming,               // Pausen für Loading/Saving (Tests: 0)
) : ViewModel(), IEffectSource<PersonEffect> by effectDelegate {

   private val _id = personId?.toNullableInput() // leere ID = keine ID = neue Person

   // Strings auflösen, Fehler loggen, Effect senden
   private val _effects = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = _strings,
      _errorEffect = { PersonEffect.ShowError(it) },
      _messageEffect = { PersonEffect.ShowMessage(it) },
      _tag = "<-PersonViewModel",
   )

   private val _stateFlow = MutableStateFlow( // ohne id: Create, mit id: Update
      PersonUiState(
         form = if (_id == null) PersonForm() else PersonForm(id = _id),
         isNew = _id == null,
      ),
   )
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
         _effects.launchShowError(error) // noch keine Coroutine: launchShowError startet eine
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
               _effects.showMessage(R.string.message_person_saved, person.fullName)
               if (current.isNew) {
                  _stateFlow.value = PersonUiState() // neue ID: Felder starten leer (key)
               } else {
                  setMode(EditorMode.Ready)
               }
            }
            .onFailure {
               _effects.showError(R.string.error_person_save, it)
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
 * Das ViewModel hat zwei Ausgänge. Der UiState beschreibt, was dauerhaft
 * sichtbar ist: Formular, Modus und Ladefehler. Ein Effect meldet, was genau
 * einmal geschieht: gespeichert oder gescheitert.
 *
 * Ein Ladefehler bleibt im UiState, bis ein neuer Versuch gelingt. Der Screen
 * zeigt ihn zusammen mit dem Button für Retry. Ein Fehler beim Speichern ist
 * ein Effect. Das Formular bleibt dabei ausgefüllt.
 *
 * Es gibt zwei Arten, einen Effect zu senden. showError und showMessage sind
 * suspendierend. Sie passen in eine laufende Coroutine. launchShowError startet
 * selbst eine Coroutine und passt in eine gewöhnliche Funktion.
 *
 * Das Repository liefert ein Result. onSuccess und onFailure behandeln beide
 * Fälle direkt am Aufruf.
 *
 * Lernziele
 * - Sie können zwischen UiState und Effect wählen.
 * - Sie können das Ergebnis eines Write als Effect melden.
 * - Sie können erlaubte Aktionen aus einem Modus ableiten.
 */
