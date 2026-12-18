package de.rogallab.mobile.ui.tdrives.input_detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.CarAlreadyBookedException
import de.rogallab.mobile.domain.StartInPastException
import de.rogallab.mobile.domain.readmodels.ICarReadModel
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.shared.ui.network.userMessageOr
import de.rogallab.mobile.ui.common.DateTimeText
import de.rogallab.mobile.ui.common.EditorMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class TDriveViewModel(
   tDriveId: String?,
   private val repository: ITDriveRepository,
   private val personReadModel: IPersonReadModel,
   private val carReadModel: ICarReadModel,
   private val strings: IStringProvider,
   private val validator: TDriveValidator,
   effectDelegate: EffectDelegate<TDriveEffect>,
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<TDriveEffect> by effectDelegate {

   private val id = tDriveId?.takeUnless(String::isBlank)
   // Der Server speichert einen Instant. Das Formular zeigt lokale Zeit.
   private val timeZone = TimeZone.currentSystemDefault()

   private val effectsOut = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = strings,
      _errorEffect = { TDriveEffect.ShowError(it) },
      _tag = "<-TDriveViewModel",
   )

   // Eine neue Probefahrt beginnt zur nächsten vollen Stunde.
   private val defaultStartInput: String =
      DateTimeText.format(nextFullHour(now = Clock.System.now(), timeZone = timeZone))

   // Ohne id legt der Editor eine neue Probefahrt an (Create).
   // Mit id ändert er eine vorhandene Probefahrt (Update).
   private val state = MutableStateFlow(
      TDriveUiState(
         form = if (id == null) TDriveForm(startInput = defaultStartInput) else TDriveForm(id = id),
         isNew = id == null,
      ),
   )
   val stateFlow = state.asStateFlow()

   // Der Entry bleibt bis zum Ende der Exit-Animation bestehen.
   // Der Guard sperrt in dieser Zeit weitere Intents.
   private var isFinished = false

   init {
      readPeople()
      readCars()
      // Nur beim Update lädt der Editor zuerst die Probefahrt vom Server.
      if (id != null) load(id)
   }

   // onIntent ist der einzige Eingang für Aktionen der UI.
   // Jeder erlaubte Intent führt zu einer privaten Funktion oder Änderung.
   fun onIntent(intent: TDriveIntent) {
      val current = state.value
      if (isFinished || !allows(intent, current)) return
      when (intent) {
         is TDriveIntent.PersonChanged -> updateForm { it.copy(personId = intent.personId) }
         is TDriveIntent.CarChanged -> updateForm { it.copy(carId = intent.carId) }
         is TDriveIntent.StartChanged -> updateForm { it.copy(startInput = intent.value) }
         is TDriveIntent.CompletedChanged -> updateForm { it.copy(isCompleted = intent.value) }
         TDriveIntent.RetryLoad -> load(checkNotNull(id))
         TDriveIntent.RetryPeople -> readPeople()
         TDriveIntent.RetryCars -> readCars()
         TDriveIntent.Save -> save(current)
         TDriveIntent.Cancel -> {
            isFinished = true
            effectsOut.launchEmit(TDriveEffect.Cancelled)
         }
      }
   }

   // Der EditorMode bestimmt, welche Intents erlaubt sind.
   private fun allows(
      intent: TDriveIntent,
      current: TDriveUiState,
   ): Boolean = when (intent) {
      TDriveIntent.Cancel -> current.mode != EditorMode.Saving
      TDriveIntent.RetryLoad -> current.mode == EditorMode.LoadFailed &&
         current.loadFailure is TDriveLoadFailure.Failed
      TDriveIntent.RetryPeople -> current.peopleLoadFailure != null
      TDriveIntent.RetryCars -> current.carsLoadFailure != null
      else -> current.mode == EditorMode.Ready
   }

   // load überträgt die gespeicherte Probefahrt in das Formular.
   // Auch Retry verwendet diese Funktion.
   private fun load(id: String) {
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      state.update { it.copy(mode = EditorMode.Loading, loadFailure = null) }
      viewModelScope.launch {
         repository.findById(id).onSuccess { tDrive ->
            if (tDrive == null) {
               failLoad(TDriveLoadFailure.NotFound(
                  strings.getString(R.string.error_test_drive_not_found),
               ))
            } else {
               state.update {
                  it.copy(form = tDrive.toTDriveForm(timeZone), mode = EditorMode.Ready)
               }
            }
         }.onFailure {
            Alog.e("<-TDriveViewModel", "Failed to load test drive", it)
            val fallback = strings.getString(R.string.error_test_drive_load)
            failLoad(TDriveLoadFailure.Failed(it.userMessageOr(fallback, strings)))
         }
      }
   }

   // Die beiden Auswahllisten laden unabhängig voneinander.
   private fun readPeople() {
      state.update { it.copy(isPeopleLoading = true, peopleLoadFailure = null) }
      viewModelScope.launch {
         personReadModel.selectSelectItems().onSuccess { items ->
            state.update { it.copy(people = items, isPeopleLoading = false) }
         }.onFailure {
            val fallback = strings.getString(R.string.error_people_load)
            state.update { state ->
               state.copy(peopleLoadFailure = it.userMessageOr(fallback, strings), isPeopleLoading = false)
            }
         }
      }
   }

   private fun readCars() {
      state.update { it.copy(isCarsLoading = true, carsLoadFailure = null) }
      viewModelScope.launch {
         carReadModel.selectSelectItems().onSuccess { items ->
            state.update { it.copy(cars = items, isCarsLoading = false) }
         }.onFailure {
            val fallback = strings.getString(R.string.error_cars_load)
            state.update { state ->
               state.copy(carsLoadFailure = it.userMessageOr(fallback, strings), isCarsLoading = false)
            }
         }
      }
   }

   // Create legt eine neue Probefahrt an. Update ändert die vorhandene.
   private fun save(current: TDriveUiState) {
      val form = current.form.normalized()
      updateForm { form }
      validator.validateTDrive(form)?.let { error ->
         effectsOut.launchShowError(error)
         return
      }
      // Der Write verwendet genau diesen geprüften Snapshot.
      val tDrive = form.toTDrive(timeZone)
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      setMode(EditorMode.Saving)

      viewModelScope.launch {
         val result = if (current.isNew) repository.create(tDrive)
            else repository.update(tDrive)
         result.onSuccess {
            isFinished = true
            // Der Modus bleibt Saving, bis AppNavigation den Visit schließt.
            effectsOut.emit(TDriveEffect.Saved)
         }.onFailure {
            setMode(EditorMode.Ready)
            if (it is CarAlreadyBookedException) {
               // Das Repository liefert einen Instant. Erst das ViewModel
               // zeigt ihn als lokale Zeit.
               val freeFrom = DateTimeText.format(it.freeFrom.toLocalDateTime(timeZone))
               effectsOut.showError(R.string.error_test_drive_car_booked, it, freeFrom)
            } else if (it is StartInPastException) {
               effectsOut.showError(R.string.error_test_drive_start_in_past, it)
            } else {
               val fallback = strings.getString(R.string.error_test_drive_save)
               effectsOut.showError(it.userMessageOr(fallback, strings), it)
            }
         }
      }
   }

   private fun updateForm(change: (TDriveForm) -> TDriveForm) {
      state.update { it.copy(form = change(it.form)) }
   }

   private fun setMode(mode: EditorMode) {
      state.update { it.copy(mode = mode) }
   }

   private fun failLoad(failure: TDriveLoadFailure) {
      // Modus und Fehler wechseln zusammen. Der Screen sieht keinen
      // Zwischenstand.
      state.update { it.copy(mode = EditorMode.LoadFailed, loadFailure = failure) }
   }
}

/*
 * Didaktik
 * Eine Probefahrt verbindet eine Person mit einem Auto. Der Editor braucht
 * deshalb zwei Auswahllisten. Jede lädt ein ReadModel mit einem Request.
 * Jede hat eine eigene Ladeanzeige und einen eigenen Retry.
 *
 * Der Server speichert die Startzeit in UTC, die App als Instant. Ein
 * Instant ist ein Zeitpunkt ohne Zeitzone. Der Nutzer liest und schreibt
 * lokale Zeit. Die Umrechnung liegt im Mapping, die Zeitzone kennt nur das
 * ViewModel.
 *
 * Save sendet die Probefahrt an den Server. Er prüft den Abstand von 30
 * Minuten und kann sie deshalb ablehnen. Das ViewModel erkennt diesen Fall
 * an der Exception und nennt die nächste freie Startzeit. Auch einen Beginn
 * in der Vergangenheit lehnt der Server ab. Das Formular bleibt in jedem
 * Fall erhalten.
 *
 * Lernziele
 * - Sie können zwei unabhängige Auswahllisten in einem UiState verwalten.
 * - Sie können einen Instant als lokale Zeit anzeigen und einlesen.
 * - Sie können fachliche und technische Fehler unterscheiden.
 */
