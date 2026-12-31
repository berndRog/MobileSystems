package de.rogallab.mobile.ui.people.create_update

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.usecases.PersonUcSave
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.shared.ui.network.userMessageOr
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import de.rogallab.mobile.shared.R as SharedR

class PersonViewModel(
   personId: String?,                            // null: neue Person (Create)
   private val _repository: IPersonRepository,   // Person lesen (Webservice)
   private val _personUcSave: PersonUcSave,      // Bild hochladen, dann Person speichern
   private val _storage: IImageFileStorage,      // Bilder in den App-Speicher kopieren
   private val _strings: IStringProvider,        // Texte aus Ressourcen, ohne Context
   private val _validator: PersonValidator,      // dieselben Regeln wie im Screen
   effectDelegate: EffectDelegate<PersonEffect>, // Effects; by reicht sie ohne eigenen Code weiter
) : ViewModel(), IEffectSource<PersonEffect> by effectDelegate {

   private val _id = personId?.toNullableInput() // leere ID = keine ID = neue Person

   // Strings auflösen, Fehler loggen, Effect senden
   private val _effects = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = _strings,
      _errorEffect = { PersonEffect.ShowError(it) },
      _tag = "<-PersonViewModel",
   )

   private val _stateFlow = MutableStateFlow( // ohne id: Create, mit id: Update
      PersonUiState(
         form = if (_id == null) PersonForm() else PersonForm(id = _id),
         isNew = _id == null,
      ),
   )
   val stateFlow = _stateFlow.asStateFlow()

   private var _isFinished = false // Entry lebt bis Ende der Exit-Animation: Guard sperrt

   init {
      if (_id != null) load(_id) // nur Update lädt zuerst vom Server
   }

   // einziger Eingang: Dispatcher für UI-Aktionen
   fun onIntent(intent: PersonIntent) {
      val current = _stateFlow.value
      if (_isFinished || !current.mode.allows(intent)) return
      when (intent) {
         is PersonIntent.FirstNameChange -> updateForm { it.copy(firstName = intent.firstName) }
         is PersonIntent.LastNameChange -> updateForm { it.copy(lastName = intent.lastName) }
         is PersonIntent.EmailChange -> updateForm { it.copy(email = intent.email) }
         is PersonIntent.PhoneChange -> updateForm { it.copy(phone = intent.phone) }
         is PersonIntent.GalleryImageSelected -> importImage(intent.sourceUri)
         is PersonIntent.CameraImageTaken -> // Picker hat die Datei schon gespeichert und geprüft
            updateForm { it.copy(imagePath = intent.imagePath) }
         is PersonIntent.ImageFailed -> _effects.launchShowError(intent.message)
         PersonIntent.RemoveImage -> updateForm { it.copy(imagePath = null) }
         // nur in LoadFailed, also nur beim Update
         PersonIntent.RetryLoad -> load(checkNotNull(_id))
         PersonIntent.Save -> save(current)
         // Cancel schließt ohne Write
         PersonIntent.Cancel -> {
            _isFinished = true // erst sperren, dann melden
            _effects.launchEmit(PersonEffect.Cancelled)
         }
      }
   }

   // auch für Retry
   private fun load(id: String) {
      // vor launch: zweiter Intent sieht den Modus sofort
      _stateFlow.update { it.copy(mode = EditorMode.Loading) }
      viewModelScope.launch {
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
               // Netzwerkfehler: genauerer Text als der Fallback
               val fallback = _strings.getString(R.string.error_person_load)
               failLoad(PersonLoadFailure.Failed(it.userMessageOr(fallback, _strings)))
            }
      }
   }

   // Galerie liefert nur eine URI: Kopie in den App-Speicher, Pfad ins Formular
   private fun importImage(uri: Uri) {
      setMode(EditorMode.ImportingImage) // vor launch: zweiter Intent sieht den Modus sofort
      viewModelScope.launch {
         _storage.copyImageToAppStorage(uri)
            .onSuccess { path -> updateForm { it.copy(imagePath = path) } }
            .onFailure {
               // nach Cancel: kein Fehler mehr auf der Liste
               if (!_isFinished) _effects.showError(SharedR.string.error_image_save, it)
            }
         setMode(EditorMode.Ready) // auch nach Fehler: Formular bleibt bedienbar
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
         _personUcSave(person = person, isNew = current.isNew)
            .onSuccess {
               _isFinished = true // erst sperren, dann melden
               // bleibt Saving bis der Visit zu ist
               _effects.emit(PersonEffect.Saved(person.fullName))
            }
            .onFailure {
               setMode(EditorMode.Ready) // Eingaben bleiben: korrigieren, erneut speichern
               val fallback = _strings.getString(R.string.error_person_save)
               _effects.showError(it.userMessageOr(fallback, _strings), it)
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
 * Das ViewModel ist die Mitte des MVI-Musters. Der Adapter sendet einen Intent.
 * Der EditorMode prüft mit allows, ob der Intent erlaubt ist. Danach ändert
 * das ViewModel den UiState, und Compose zeichnet den Screen neu.
 *
 * Der UiState beschreibt, was dauerhaft sichtbar ist. Dazu gehören Formular,
 * Modus und Ladefehler.
 *
 * Fehlermeldungen und Anweisungen zur Navigation gelten nur einmal. Das
 * ViewModel sendet sie als Effects an den Adapter zurück. ShowError zeigt eine
 * Fehlermeldung. Saved und Cancelled führen zurück zur Liste. Nach Saved
 * erscheint dort die Erfolgsmeldung.
 *
 * Repository, Use Case und Storage liefern ein Result. onSuccess und onFailure
 * behandeln beide Fälle direkt am Aufruf. Cancellation ist kein Fehler. Sie
 * beendet die Coroutine und erreicht keinen der beiden Zweige.
 *
 * Save läuft in einer festen Reihenfolge: aufbereiten, prüfen, sperren,
 * schreiben. Nur ein Erfolg schließt den Editor. Nach einem Fehler bleibt das
 * Formular erhalten.
 *
 * Das Formular hält nur den Bildpfad. Erst Save lädt ein lokales Bild hoch
 * und speichert die Person auf dem Server. Danach löscht der Use Case die
 * lokale Datei. Cancel ändert nichts. Eine schon gewählte Datei bleibt dann
 * liegen. Das nimmt dieses Projekt bewusst in Kauf.
 *
 * Lernziele
 * - Sie können Intents, UiState, Effects und Result in einem ViewModel
 *   verbinden.
 * - Sie können erlaubte Aktionen aus einem Modus ableiten.
 * - Sie können den gespeicherten Bildpfad vom Lebenslauf der Datei trennen.
 */
