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
   personId: String?,
   private val _repository: IPersonRepository,
   private val _strings: IStringProvider,
   private val _validator: PersonValidator,
   private val _timing: AppTiming,
) : ViewModel() {

   // Eine leere ID gilt wie keine ID. Dann legt der Editor eine neue
   // Person an.
   private val _id = personId?.toNullableInput()

   // Der Startwert für den UiState. Ohne id legt der Editor eine neue Person
   // an (Create). Mit id ändert er eine vorhandene Person (Update).
   val personUiState = PersonUiState(
      form = if (_id == null) PersonForm() else PersonForm(id = _id),
      isNew = _id == null
   )

   // Nur das ViewModel ändert den Zustand. Die UI liest ihn über stateFlow.
   private val _stateFlow = MutableStateFlow(personUiState)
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
         // Das Feld zeigt den Fehler, sobald es den Fokus verliert. Hier genügt
         // das Log.
         Alog.d("<-PersonViewModel", "error: $error")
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
         result.onSuccess {
            // Ohne Snackbar erscheinen Meldungen in diesem Projekt nur im Log.
            Alog.i("<-PersonViewModel", _strings.getString(R.string.message_person_saved, person.fullName))
            if (current.isNew) {
               // Ein leeres Formular mit neuer ID für die nächste Person.
               // Die neue ID setzt in PersonScreen über key auch die
               // Eingabefelder zurück.
               _stateFlow.value = PersonUiState()
            } else {
               setMode(EditorMode.Ready)
            }
         }.onFailure {
            Alog.e("<-PersonViewModel", _strings.getString(R.string.error_person_save), it)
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
