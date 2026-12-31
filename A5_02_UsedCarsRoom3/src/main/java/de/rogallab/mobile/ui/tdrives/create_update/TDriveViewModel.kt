package de.rogallab.mobile.ui.tdrives.create_update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.CarAlreadyBookedException
import de.rogallab.mobile.domain.readmodels.ICarReadModel
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.domain.usecases.TDriveUcSave
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.ui.common.DateTimeText
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class TDriveViewModel(
   tDriveId: String?,                              // null: neue Probefahrt (Create)
   private val _repository: ITDriveRepository,     // Probefahrt lesen und schreiben (Room)
   private val _tDriveUcSave: TDriveUcSave,        // Zeitabstand prüfen, dann speichern (Use Case)
   private val _personReadModel: IPersonReadModel, // Fahrer für die Auswahl
   private val _carReadModel: ICarReadModel,       // Autos für die Auswahl
   private val _strings: IStringProvider,          // Texte aus Ressourcen, ohne Context
   private val _validator: TDriveValidator,        // dieselben Regeln wie im Screen
   effectDelegate: EffectDelegate<TDriveEffect>,   // Effects; by reicht sie weiter
   private val _timing: AppTiming,                 // Pausen für Loading/Saving (Tests: 0)
) : ViewModel(), IEffectSource<TDriveEffect> by effectDelegate {

   private val _id = tDriveId?.takeUnless(String::isBlank)
   // Room speichert Instant, Formular zeigt lokale Zeit
   private val _timeZone = TimeZone.currentSystemDefault()

   // Strings auflösen, Fehler loggen, Effect senden
   private val _effects = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = _strings,
      _errorEffect = { TDriveEffect.ShowError(it) },
      _tag = "<-TDriveViewModel",
   )

   // neue Probefahrt beginnt jetzt, auf Minuten gekürzt
   private val _defaultStartInput: String =
      Clock.System.now()
         .toLocalDateTime(_timeZone)
         .let { now -> LocalDateTime(now.date, LocalTime(now.hour, now.minute)) }
         .let(DateTimeText::format)

   private val _stateFlow = MutableStateFlow( // ohne id: Create, mit id: Update
      TDriveUiState(
         form = if (_id == null) TDriveForm(startInput = _defaultStartInput) else TDriveForm(id = _id),
         isNew = _id == null,
      ),
   )
   val stateFlow = _stateFlow.asStateFlow()

   private var _isFinished = false // Entry lebt bis Ende der Exit-Animation: Guard sperrt
   private var _peopleObservation: Job? = null
   private var _carsObservation: Job? = null

   init {
      observePeople()
      observeCars()
      if (_id != null) load(_id) // nur Update lädt zuerst aus Room
   }

   // einziger Eingang: Dispatcher für UI-Aktionen
   fun onIntent(intent: TDriveIntent) {
      val current = _stateFlow.value
      if (_isFinished || !current.mode.allows(intent)) return
      if (intent == TDriveIntent.RetryPeople && current.peopleLoadFailure == null) return
      if (intent == TDriveIntent.RetryCars && current.carsLoadFailure == null) return
      when (intent) {
         is TDriveIntent.PersonChange -> updateForm { it.copy(personId = intent.personId) }
         is TDriveIntent.CarChange -> updateForm { it.copy(carId = intent.carId) }
         is TDriveIntent.StartChange -> updateForm { it.copy(startInput = intent.start) }
         is TDriveIntent.CompletedChange -> updateForm { it.copy(isCompleted = intent.isCompleted) }
         // nur in LoadFailed, also nur beim Update
         TDriveIntent.RetryLoad -> load(checkNotNull(_id))
         TDriveIntent.RetryPeople -> observePeople()
         TDriveIntent.RetryCars -> observeCars()
         TDriveIntent.Save -> save(current)
         // Cancel schließt ohne Write
         TDriveIntent.Cancel -> {
            _isFinished = true // erst sperren, dann melden
            _effects.launchEmit(TDriveEffect.Cancelled)
         }
      }
   }

   // auch für Retry
   private fun load(id: String) {
      // vor launch: zweiter Intent sieht den Modus sofort
      _stateFlow.update { it.copy(mode = TDriveEditorMode.Loading) }
      viewModelScope.launch {
         delay(_timing.delayRead)
         _repository.findById(id)
            .onSuccess { tDrive ->
               if (tDrive == null) {
                  failLoad(TDriveLoadFailure.NotFound(
                     _strings.getString(R.string.error_tdrive_not_found),
                  ))
               } else {
                  _stateFlow.update {
                     it.copy(form = tDrive.toTDriveForm(_timeZone), mode = TDriveEditorMode.Ready)
                  }
               }
            }
            .onFailure {
               Alog.e("<-TDriveViewModel", "Failed to load test drive", it)
               failLoad(TDriveLoadFailure.Failed(_strings.getString(R.string.error_tdrive_load)))
            }
      }
   }

   // neue Personen ändern nur die Auswahl, nicht das Formular
   private fun observePeople() {
      _peopleObservation?.cancel() // alte Beobachtung beenden
      _stateFlow.update { it.copy(isPeopleLoading = true, peopleLoadFailure = null) }
      _peopleObservation = viewModelScope.launch {
         delay(_timing.delayRead)
         _personReadModel.observeSelectItems().collect { result ->
            result
               .onSuccess { items ->
                  _stateFlow.update { it.copy(people = items, isPeopleLoading = false) }
               }
               .onFailure {
                  Alog.e("<-TDriveViewModel", "Failed to observe people", it)
                  val message = _strings.getString(R.string.error_people_load)
                  _stateFlow.update { it.copy(peopleLoadFailure = message, isPeopleLoading = false) }
               }
         }
      }
   }

   // Autos laden unabhängig von den Personen
   private fun observeCars() {
      _carsObservation?.cancel() // alte Beobachtung beenden
      _stateFlow.update { it.copy(isCarsLoading = true, carsLoadFailure = null) }
      _carsObservation = viewModelScope.launch {
         delay(_timing.delayRead)
         _carReadModel.observeSelectItems().collect { result ->
            result
               .onSuccess { items ->
                  _stateFlow.update { it.copy(cars = items, isCarsLoading = false) }
               }
               .onFailure {
                  Alog.e("<-TDriveViewModel", "Failed to observe cars", it)
                  val message = _strings.getString(R.string.error_cars_load)
                  _stateFlow.update { it.copy(carsLoadFailure = message, isCarsLoading = false) }
               }
         }
      }
   }

   // Create oder Update
   private fun save(current: TDriveUiState) {
      val form = current.form.normalized()
      updateForm { form } // bereinigte Werte sichtbar, auch wenn die Prüfung scheitert
      _validator.validateTDrive(form)?.let { error ->
         _effects.launchShowError(error) // noch keine Coroutine: launchShowError startet eine
         return
      }
      val tDrive = form.toTDrive(_timeZone) // Write mit genau diesem Snapshot
      setMode(TDriveEditorMode.Saving)      // vor launch: zweiter Intent sieht den Modus sofort

      viewModelScope.launch {
         delay(_timing.delayWrite) // Pause macht Saving sichtbar
         _tDriveUcSave(tDrive = tDrive, isNew = current.isNew)
            .onSuccess {
               _isFinished = true                // erst sperren, dann melden
               _effects.emit(TDriveEffect.Saved) // bleibt Saving bis der Visit zu ist
            }
            .onFailure {
               setMode(TDriveEditorMode.Ready)
               if (it is CarAlreadyBookedException) {
                  // Use Case liefert Instant; erst das ViewModel zeigt lokale Zeit
                  val freeFrom = DateTimeText.format(it.freeFrom.toLocalDateTime(_timeZone))
                  _effects.showError(R.string.error_tdrive_car_booked, it, freeFrom)
               } else {
                  _effects.showError(R.string.error_tdrive_save, it)
               }
            }
      }
   }

   // update ist atomar: keine Änderung geht verloren
   private fun updateForm(change: (TDriveForm) -> TDriveForm) {
      _stateFlow.update { it.copy(form = change(it.form)) }
   }

   private fun setMode(mode: TDriveEditorMode) {
      _stateFlow.update { it.copy(mode = mode) }
   }

   private fun failLoad(failure: TDriveLoadFailure) {
      _stateFlow.update { it.copy(mode = TDriveEditorMode.LoadFailed(failure)) }
   }
}

/*
 * Didaktik
 * Eine Probefahrt verbindet eine Person mit einem Auto. Der Editor braucht
 * deshalb zwei Auswahllisten. Beide kommen als Flow aus einem ReadModel. Jede
 * hat eine eigene Ladeanzeige und einen eigenen Retry.
 *
 * Room speichert die Startzeit als Instant. Ein Instant ist ein Zeitpunkt ohne
 * Zeitzone. Der Nutzer liest und schreibt lokale Zeit. Die Umrechnung liegt im
 * Mapping, die Zeitzone kennt nur das ViewModel.
 *
 * Save läuft über TDriveUcSave. Er kann die Probefahrt aus einem fachlichen
 * Grund ablehnen. Das ViewModel unterscheidet diesen Fall an der Exception und
 * nennt die nächste freie Startzeit. Das Formular bleibt in jedem Fall
 * erhalten.
 *
 * Lernziele
 * - Sie können zwei unabhängige Auswahllisten in einem UiState verwalten.
 * - Sie können einen Instant als lokale Zeit anzeigen und einlesen.
 * - Sie können fachliche und technische Fehler unterscheiden.
 */
