package de.rogallab.mobile.ui.count

import androidx.lifecycle.ViewModel
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class CountViewModel: ViewModel() {

   // Nur das ViewModel ändert den Zähler. Deshalb bleibt der MutableStateFlow
   // privat.
   private val _stateFlow: MutableStateFlow<Int> = MutableStateFlow(0)

   // Die UI erhält eine Sicht, die sie nur lesen kann.
   val stateFlow: StateFlow<Int> = _stateFlow.asStateFlow()

   // update liest den alten Wert und setzt den neuen in einem Schritt.
   fun incrementCount() {
      _stateFlow.update { count: Int ->
         count + 1
      }
      Alog.d(TAG, "incrementCount() count=${_stateFlow.value}")
   }

   override fun onCleared() {
      super.onCleared()
   }

   companion object {
      private const val TAG = "<-CountViewModel"
   }

}

/*
 * Didaktik
 * Das ViewModel hält den Zähler außerhalb von Compose. Es lebt länger als die
 * Activity. Nach einer Drehung des Geräts entsteht eine neue Activity, das
 * ViewModel bleibt dasselbe. Der Zählerstand bleibt deshalb erhalten.
 *
 * Der StateFlow hat immer einen aktuellen Wert. Jeder neue Wert erreicht alle,
 * die ihn beobachten. Der Adapter macht daraus einen State für Compose.
 *
 * Lernziele
 * - Sie können einen Zustand mit StateFlow im ViewModel halten.
 * - Sie können erklären, warum der Zähler im ViewModel eine Drehung übersteht.
 */
