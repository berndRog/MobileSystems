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
   tDriveId: String?,
   private val _repository: ITDriveRepository,
   private val _tDriveUcSave: TDriveUcSave,
   private val _personReadModel: IPersonReadModel,
   private val _carReadModel: ICarReadModel,
   private val _strings: IStringProvider,
   private val _validator: TDriveValidator,
   effectDelegate: EffectDelegate<TDriveEffect>,
   private val _timing: AppTiming,
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<TDriveEffect> by effectDelegate {

   private val _id = tDriveId?.takeUnless(String::isBlank)
   // Room speichert einen Instant. Das Formular zeigt lokale Zeit.
   private val _timeZone = TimeZone.currentSystemDefault()

   private val _effects = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = _strings,
      _errorEffect = { TDriveEffect.ShowError(it) },
      _tag = "<-TDriveViewModel",
   )

   // Eine neue Probefahrt beginnt jetzt, auf Minuten gekürzt.
   private val _defaultStartInput: String =
      Clock.System.now()
         .toLocalDateTime(_timeZone)
         .let { now -> LocalDateTime(now.date, LocalTime(now.hour, now.minute)) }
         .let(DateTimeText::format)

   // Ohne id legt der Editor eine neue Probefahrt an (Create).
   // Mit id ändert er eine vorhandene Probefahrt (Update).
   private val _stateFlow = MutableStateFlow(
      TDriveUiState(
         form = if (_id == null) TDriveForm(startInput = _defaultStartInput) else TDriveForm(id = _id),
         isNew = _id == null,
      ),
   )
   val stateFlow = _stateFlow.asStateFlow()

   // Der Entry bleibt bis zum Ende der Exit-Animation bestehen.
   // Der Guard sperrt in dieser Zeit weitere Intents.
   private var _isFinished = false
   private var _peopleObservation: Job? = null
   private var _carsObservation: Job? = null

   init {
      observePeople()
      observeCars()
      // Nur beim Update lädt der Editor zuerst die Probefahrt aus Room.
      if (_id != null) load(_id)
   }

   // onIntent ist der einzige Eingang für Aktionen der UI.
   // Jeder erlaubte Intent führt zu einer privaten Funktion oder Änderung.
   fun onIntent(intent: TDriveIntent) {
      val current = _stateFlow.value
      if (_isFinished || !current.mode.allows(intent)) return
      if (intent == TDriveIntent.RetryPeople && current.peopleLoadFailure == null) return
      if (intent == TDriveIntent.RetryCars && current.carsLoadFailure == null) return
      when (intent) {
         is TDriveIntent.PersonChanged -> updateForm { it.copy(personId = intent.personId) }
         is TDriveIntent.CarChanged -> updateForm { it.copy(carId = intent.carId) }
         is TDriveIntent.StartChanged -> updateForm { it.copy(startInput = intent.value) }
         is TDriveIntent.CompletedChanged -> updateForm { it.copy(isCompleted = intent.value) }
         TDriveIntent.RetryLoad -> load(checkNotNull(_id))
         TDriveIntent.RetryPeople -> observePeople()
         TDriveIntent.RetryCars -> observeCars()
         TDriveIntent.Save -> save(current)
         TDriveIntent.Cancel -> {
            _isFinished = true
            _effects.launchEmit(TDriveEffect.Cancelled)
         }
      }
   }

   // load überträgt die gespeicherte Probefahrt in das Formular.
   // Auch Retry verwendet diese Funktion.
   private fun load(id: String) {
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      _stateFlow.update { it.copy(mode = TDriveEditorMode.Loading) }
      viewModelScope.launch {
         delay(_timing.delayRead)
         _repository.findById(id).onSuccess { tDrive ->
            if (tDrive == null) {
               failLoad(TDriveLoadFailure.NotFound(
                  _strings.getString(R.string.error_test_drive_not_found),
               ))
            } else {
               _stateFlow.update {
                  it.copy(form = tDrive.toTDriveForm(_timeZone), mode = TDriveEditorMode.Ready)
               }
            }
         }.onFailure {
            Alog.e("<-TDriveViewModel", "Failed to load test drive", it)
            failLoad(TDriveLoadFailure.Failed(_strings.getString(R.string.error_test_drive_load)))
         }
      }
   }

   // Neue Personen aus Room ändern nur die Auswahl, nicht das Formular.
   private fun observePeople() {
      // Retry beendet zuerst die alte Beobachtung.
      _peopleObservation?.cancel()
      _stateFlow.update { it.copy(isPeopleLoading = true, peopleLoadFailure = null) }
      _peopleObservation = viewModelScope.launch {
         delay(_timing.delayRead)
         _personReadModel.observeSelectItems().collect { result ->
            result.onSuccess { items ->
               _stateFlow.update { it.copy(people = items, isPeopleLoading = false) }
            }.onFailure {
               Alog.e("<-TDriveViewModel", "Failed to observe people", it)
               val message = _strings.getString(R.string.error_people_load)
               _stateFlow.update { it.copy(peopleLoadFailure = message, isPeopleLoading = false) }
            }
         }
      }
   }

   // Die Autos laden unabhängig von den Personen.
   private fun observeCars() {
      // Retry beendet zuerst die alte Beobachtung.
      _carsObservation?.cancel()
      _stateFlow.update { it.copy(isCarsLoading = true, carsLoadFailure = null) }
      _carsObservation = viewModelScope.launch {
         delay(_timing.delayRead)
         _carReadModel.observeSelectItems().collect { result ->
            result.onSuccess { items ->
               _stateFlow.update { it.copy(cars = items, isCarsLoading = false) }
            }.onFailure {
               Alog.e("<-TDriveViewModel", "Failed to observe cars", it)
               val message = _strings.getString(R.string.error_cars_load)
               _stateFlow.update { it.copy(carsLoadFailure = message, isCarsLoading = false) }
            }
         }
      }
   }

   // Create legt eine neue Probefahrt an. Update ändert die vorhandene.
   private fun save(current: TDriveUiState) {
      val form = current.form.normalized()
      updateForm { form }
      _validator.validateTDrive(form)?.let { error ->
         _effects.launchShowError(error)
         return
      }
      // Der Write verwendet genau diesen geprüften Snapshot.
      val tDrive = form.toTDrive(_timeZone)
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      setMode(TDriveEditorMode.Saving)

      viewModelScope.launch {
         delay(_timing.delayWrite)
         _tDriveUcSave(tDrive = tDrive, isNew = current.isNew).onSuccess {
            _isFinished = true
            // Der Modus bleibt Saving, bis AppNavigation den Visit schließt.
            _effects.emit(TDriveEffect.Saved)
         }.onFailure {
            setMode(TDriveEditorMode.Ready)
            if (it is CarAlreadyBookedException) {
               // Der Use Case liefert einen Instant. Erst das ViewModel
               // zeigt ihn als lokale Zeit.
               val freeFrom = DateTimeText.format(it.freeFrom.toLocalDateTime(_timeZone))
               _effects.showError(R.string.error_test_drive_car_booked, it, freeFrom)
            } else {
               _effects.showError(R.string.error_test_drive_save, it)
            }
         }
      }
   }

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
