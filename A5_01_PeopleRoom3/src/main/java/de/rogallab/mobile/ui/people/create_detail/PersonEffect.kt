package de.rogallab.mobile.ui.people.create_detail

enum class BackReason {
   Save,
   Cancel,
}

/**
 * Transient UI requests, collected by the adapter and forwarded to host callbacks.
 * Emission requests handling; it does not acknowledge that the UI has completed it.
 */
sealed interface PersonEffect {

   // Shows a short informational message in the UI.
   data class ShowMessage(val message: String) : PersonEffect

   // Requests a timed error Snackbar that the user may dismiss early.
   data class ShowError(val message: String) : PersonEffect


   // Navigates back to the previous screen. Handled by the Navigation 3 layer.
   data class NavigateBack(
      val reason: BackReason,
   ) : PersonEffect
}

/*
 * Didaktik und Lernziele
 *
 * Meldungen und Navigation sind einmalige Anforderungen statt Formularzustand.
 * BackReason unterscheidet erfolgreiches Speichern von akzeptiertem Abbrechen;
 * der Navigation-Host ordnet diesen Gründen die Rückwärtsanimation zu.
 */
