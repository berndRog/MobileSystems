package de.rogallab.mobile.ui.people.create_detail

enum class BackReason {
   Save,
   Cancel,
}

/**
 * Einmalige UI-Anforderungen, die der Adapter sammelt und an den Host
 * weitergibt. Der Versand bestätigt noch keine Verarbeitung
 * oder sichtbare Anzeige.
 */
sealed interface PersonEffect {

   // Fordert eine kurze Informationsmeldung an.
   data class ShowMessage(val message: String) : PersonEffect

   // Fordert eine Fehlermeldung an, die der Benutzer vorzeitig schließen kann.
   data class ShowError(val message: String) : PersonEffect


   // Fordert die Rücknavigation zum vorherigen Entry an.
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
