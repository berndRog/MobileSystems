package de.rogallab.mobile.ui.people.create_detail

sealed interface PersonEffect {
   data class ShowError(val message: String) : PersonEffect
   // ShowCars öffnet das BottomSheet mit den geladenen Autos.
   data object ShowCars : PersonEffect
   // Saved und Cancelled beenden den Visit. AppNavigation wählt dazu den
   // passenden PopReason.
   data class Saved(val fullName: String) : PersonEffect
   data object Cancelled : PersonEffect
}

enum class BackReason { Save, Cancel }
