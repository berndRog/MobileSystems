package de.rogallab.mobile.ui.people.create_detail

sealed interface PersonEffect {

   // Eine kurze Informationsmeldung in der UI anzeigen.
   data class ShowMessage(val message: String) : PersonEffect

   // Eine Fehlermeldung anzeigen, die bestätigt werden muss.
   data class ShowError(val message: String) : PersonEffect

}

/*
 * Didaktik und Lernziele
 *
 * - Einmalige Meldungen sind Effects; A3_02 verwendet noch keinen Backstack.
 */
