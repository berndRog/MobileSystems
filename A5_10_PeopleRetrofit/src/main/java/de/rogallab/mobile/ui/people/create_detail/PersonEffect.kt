package de.rogallab.mobile.ui.people.create_detail

enum class BackReason {
   Save,
   Cancel,
}

/**
 * Flüchtige UI-Anforderungen, die der Adapter sammelt und an Host-Callbacks weitergibt
 * Eine Emission fordert Verarbeitung an; sie bestätigt nicht deren Abschluss in der UI.
 */
sealed interface PersonEffect {

   // Eine kurze Informationsmeldung in der UI anzeigen.
   data class ShowMessage(val message: String) : PersonEffect

   // Eine zeitlich begrenzte Fehler-Snackbar anfordern, die früher geschlossen werden kann.
   data class ShowError(val message: String) : PersonEffect


   // Zum vorherigen Screen navigieren; die Navigation-3-Schicht verarbeitet dies.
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
