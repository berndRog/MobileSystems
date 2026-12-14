package de.rogallab.mobile.ui.people.create_detail

enum class BackReason {
   Save,
   Cancel,
}

sealed interface PersonEffect {

   // Fordert eine kurze Informationsmeldung an.
   data class ShowMessage(val message: String) : PersonEffect

   // Fordert eine Fehlermeldung als Snackbar an.
   data class ShowError(val message: String) : PersonEffect

   // Fordert nach dem Laden der Fahrzeuge das Bottom Sheet an.
   data object ShowCars : PersonEffect

   // Fordert die Rücknavigation zum vorherigen Entry an.
   data class NavigateBack(
      val reason: BackReason,
   ) : PersonEffect
}
