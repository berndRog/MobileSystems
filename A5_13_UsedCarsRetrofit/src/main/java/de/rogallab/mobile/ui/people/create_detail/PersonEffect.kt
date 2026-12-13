package de.rogallab.mobile.ui.people.create_detail

enum class BackReason {
   Save,
   Cancel,
}

sealed interface PersonEffect {

   // Eine kurze Informationsmeldung in der UI anzeigen.
   data class ShowMessage(val message: String) : PersonEffect

   // Eine Fehlermeldung anzeigen, die bestätigt werden muss.
   data class ShowError(val message: String) : PersonEffect

   // Bottom Sheet der angebotenen Fahrzeuge nach deren Laden öffnen.
   data object ShowCars : PersonEffect

   // Zum vorherigen Screen navigieren; die Navigation-3-Schicht verarbeitet dies.
   data class NavigateBack(
      val reason: BackReason,
   ) : PersonEffect
}
