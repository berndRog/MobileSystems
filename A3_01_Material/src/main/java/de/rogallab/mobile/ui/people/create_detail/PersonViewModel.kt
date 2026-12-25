package de.rogallab.mobile.ui.people.create_detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
   private val repository: IPersonRepository,
   private val strings: IStringProvider,
   private val validator: PersonValidator,
) : ViewModel() {

   private val id = personId?.toNullableInput()

   // Der Startwert für den UiState. Ohne id legt der Editor eine neue Person
   // an (Create). Mit id ändert er eine vorhandene Person (Update).
   val personUiState = PersonUiState(
      form = if (id == null) PersonForm() else PersonForm(id = id),
      isNew = id == null
   )

   // Nur das ViewModel ändert den Zustand. Die UI liest ihn über stateFlow.
   private val state = MutableStateFlow(personUiState)
   val stateFlow = state.asStateFlow()

   init {
      // Nur beim Update lädt der Editor zuerst die Person aus Room.
      if (id != null) load(id)
   }

   // onIntent ist der einzige Eingang für Aktionen der UI. Jeder erlaubte
   // Intent führt zu einer privaten Funktion oder Änderung.
   fun onIntent(intent: PersonIntent) {
      val current = state.value
      if (!allows(intent, current)) return
      when (intent) {
         is PersonIntent.FirstNameChange -> updateForm { it.copy(firstName = intent.firstName) }
         is PersonIntent.LastNameChange -> updateForm { it.copy(lastName = intent.lastName) }
         is PersonIntent.EmailChange -> updateForm { it.copy(email = intent.email) }
         is PersonIntent.PhoneChange -> updateForm { it.copy(phone = intent.phone) }
         PersonIntent.RetryLoad -> load(checkNotNull(id))
         PersonIntent.Save -> save(current)
         // Cancel verwirft die Eingaben. Eine neue Person beginnt wieder leer.
         // Eine vorhandene Person liest der Editor noch einmal aus Room.
         // Die neue ID setzt in PersonScreen über key auch die Eingabefelder
         // zurück.
         PersonIntent.Cancel -> {
            if (id == null) state.value = PersonUiState()
            else load(id)
         }
      }
   }

   // Der EditorMode bestimmt, welche Intents erlaubt sind.
   private fun allows(
      intent: PersonIntent,
      current: PersonUiState,
   ): Boolean = when (intent) {
      PersonIntent.Cancel -> current.mode == EditorMode.Ready ||
         current.mode == EditorMode.LoadFailed
      PersonIntent.RetryLoad -> current.mode == EditorMode.LoadFailed &&
         current.loadFailure != null
      else -> current.mode == EditorMode.Ready
   }

   // load überträgt die gespeicherte Person in das Formular. Auch Retry
   // verwendet diese Funktion.
   private fun load(id: String) {
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      state.update { it.copy(mode = EditorMode.Loading, loadFailure = null) }
      viewModelScope.launch {
         // Die Wartezeit macht das Laden sichtbar.
         delay(1000)
         repository.findById(id).onSuccess { person ->
            if (person == null) {
               failLoad(PersonLoadFailure.NotFound(
                  strings.getString(R.string.error_person_not_found),
               ))
            } else {
               state.update { it.copy(form = person.toPersonForm(), mode = EditorMode.Ready) }
            }
         }.onFailure {
            Alog.e("<-PersonViewModel", "Failed to load person", it)
            failLoad(PersonLoadFailure.Failed(strings.getString(R.string.error_person_load)))
         }
      }
   }

   // Create legt eine neue Person an. Update ändert die vorhandene Person.
   private fun save(current: PersonUiState) {
      val form = current.form.normalized()
      updateForm { form }
      validator.validatePerson(form)?.let { error ->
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
         val result = if (current.isNew) repository.create(person)
            else repository.update(person)
         result.onSuccess {
            Alog.i("<-PersonViewModel", strings.getString(R.string.message_person_saved, person.fullName))
            if (current.isNew) {
               // Ein leeres Formular mit neuer ID für die nächste Person.
               // Die neue ID setzt in PersonScreen über key auch die Eingabefelder
               // zurück.
               state.value = PersonUiState()
            } else {
               setMode(EditorMode.Ready)
            }
         }.onFailure {
            Alog.e("<-PersonViewModel", strings.getString(R.string.error_person_save), it)
            setMode(EditorMode.Ready)
         }
      }
   }

   private fun updateForm(change: (PersonForm) -> PersonForm) {
      state.update { it.copy(form = change(it.form)) }
   }

   private fun setMode(mode: EditorMode) {
      state.update { it.copy(mode = mode) }
   }

   private fun failLoad(failure: PersonLoadFailure) {
      // Modus und Fehler wechseln zusammen. Der Screen sieht keinen
      // Zwischenstand.
      state.update { it.copy(mode = EditorMode.LoadFailed, loadFailure = failure) }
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
