package de.rogallab.mobile.ui.cars.input_detail

sealed interface CarEffect {
   data class ShowError(val message: String) : CarEffect
   // Saved und Cancelled beenden den Visit. AppNavigation wählt dazu den
   // passenden PopReason.
   data class Saved(val displayName: String) : CarEffect
   data object Cancelled : CarEffect
}
