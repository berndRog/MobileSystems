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
   personId: String?,
   private val _repository: IPersonRepository,
   private val _strings: IStringProvider,
   private val _validator: PersonValidator,
   effectDelegate: EffectDelegate<PersonEffect>,
   private val _timing: AppTiming,
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<PersonEffect> by effectDelegate {

   // Eine leere ID gilt wie keine ID. Dann legt der Editor eine neue
   // Person an.
   private val _id = personId?.toNullableInput()

   // Der Dispatcher löst String-Ressourcen auf, schreibt Fehler ins Log und
   // sendet den Effect.
   private val _effects = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = _strings,
      _errorEffect = { PersonEffect.ShowError(it) },
      _messageEffect = { PersonEffect.ShowMessage(it) },
      _tag = "<-PersonViewModel",
   )

   // Ohne id legt der Editor eine neue Person an (Create). Mit id ändert er
   // eine vorhandene Person (Update).
   private val _stateFlow = MutableStateFlow(
      PersonUiState(
         form = if (_id == null) PersonForm() else PersonForm(id = _id),
         isNew = _id == null,
      ),
   )
   val stateFlow = _stateFlow.asStateFlow()

   init {
      // Nur beim Update lädt der Editor zuerst die Person aus Room.
      if (_id != null) load(_id)
   }

   // onIntent ist der einzige Eingang für Aktionen der UI. Jeder erlaubte
   // Intent führt zu einer privaten Funktion oder Änderung.
   fun onIntent(intent: PersonIntent) {
      val current = _stateFlow.value
      if (!current.mode.allows(intent)) return
      when (intent) {
         is PersonIntent.FirstNameChange -> updateForm { it.copy(firstName = intent.firstName) }
         is PersonIntent.LastNameChange -> updateForm { it.copy(lastName = intent.lastName) }
         is PersonIntent.EmailChange -> updateForm { it.copy(email = intent.email) }
         is PersonIntent.PhoneChange -> updateForm { it.copy(phone = intent.phone) }
         // allows lässt RetryLoad nur in LoadFailed zu. Diesen Modus gibt
         // es nur beim Update. Eine ID ist dann immer vorhanden.
         PersonIntent.RetryLoad -> load(checkNotNull(_id))
         PersonIntent.Save -> save(current)
         // Cancel verwirft die Eingaben. Eine neue Person beginnt wieder leer.
         // Eine vorhandene Person liest der Editor noch einmal aus Room.
         // Die neue ID setzt in PersonScreen über key auch die Eingabefelder
         // zurück.
         PersonIntent.Cancel -> {
            if (_id == null) _stateFlow.value = PersonUiState()
            else load(_id)
         }
      }
   }

   // load überträgt die gespeicherte Person in das Formular. Auch Retry
   // verwendet diese Funktion.
   private fun load(id: String) {
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      _stateFlow.update { it.copy(mode = EditorMode.Loading) }
      viewModelScope.launch {
         // Room antwortet fast sofort. Die Pause macht Loading sichtbar.
         // Tests setzen sie über AppTiming auf 0.
         delay(_timing.delayRead)
         _repository.findById(id).onSuccess { person ->
            if (person == null) {
               failLoad(PersonLoadFailure.NotFound(
                  _strings.getString(R.string.error_person_not_found),
               ))
            } else {
               _stateFlow.update { it.copy(form = person.toPersonForm(), mode = EditorMode.Ready) }
            }
         }.onFailure {
            // Die Meldung ist für den Nutzer. Den technischen Grund zeigt
            // nur das Log.
            Alog.e("<-PersonViewModel", "Failed to load person", it)
            failLoad(PersonLoadFailure.Failed(_strings.getString(R.string.error_person_load)))
         }
      }
   }

   // Create legt eine neue Person an. Update ändert die vorhandene Person.
   private fun save(current: PersonUiState) {
      val form = current.form.normalized()
      // Das Formular zeigt die bereinigten Werte, auch wenn die Prüfung
      // danach scheitert. So sieht der Nutzer, was geprüft wurde.
      updateForm { form }
      _validator.validatePerson(form)?.let { error ->
         // Hier läuft noch keine Coroutine. launchShowError startet eine.
         _effects.launchShowError(error)
         return
      }
      // Der Write verwendet genau diesen geprüften Snapshot.
      val person = form.toPerson()
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      setMode(EditorMode.Saving)

      viewModelScope.launch {
         // Wie beim Laden: Die Pause macht Saving sichtbar.
         delay(_timing.delayWrite)
         val result = if (current.isNew) _repository.create(person)
         else _repository.update(person)
         result
            .onSuccess {
               _effects.showMessage(R.string.message_person_saved, person.fullName)
               if (current.isNew) {
                  // Ein leeres Formular mit neuer ID für die nächste Person.
                  // Die neue ID setzt in PersonScreen über key auch die
                  // Eingabefelder zurück.
                  _stateFlow.value = PersonUiState()
               } else {
                  setMode(EditorMode.Ready)
               }
            }
            .onFailure {
               _effects.showError(R.string.error_person_save, it)
               // Zurück nach Ready: Die Eingaben bleiben erhalten. Der Nutzer
               // kann sie korrigieren und erneut speichern.
               setMode(EditorMode.Ready)
            }
      }
   }

   // update liest und schreibt den State in einem Schritt. Zwei schnelle
   // Änderungen überschreiben sich so nicht gegenseitig.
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
