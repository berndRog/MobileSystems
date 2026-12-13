package de.rogallab.mobile.ui.count

import androidx.lifecycle.ViewModel
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class CountViewModel: ViewModel() {

   // MutableStateFlow mit dem initialen CountUiState definieren.
   private val _stateFlow: MutableStateFlow<Int> = MutableStateFlow(0)  // Factory-Methode

   // MutableStateFlow der UI als lesenden StateFlow bereitstellen.
   val stateFlow: StateFlow<Int> = _stateFlow.asStateFlow()

   // Zähler erhöhen und MutableStateFlow aktualisieren.
   // mit einem neuen CountUiState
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