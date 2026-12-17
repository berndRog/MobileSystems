package de.rogallab.mobile.ui.people.list

sealed interface PeopleEffect {
   data class ShowMessage(val message: String) : PeopleEffect
   data class ShowError(val message: String) : PeopleEffect

   // Ohne personId öffnet sich ein leeres Formular.
   data class NavigateTo(val personId: String? = null) : PeopleEffect
}

/*
 * Didaktik
 * Ein Effect beschreibt ein einmaliges Ereignis für die UI. Das ViewModel sagt,
 * was geschehen soll. Wie das aussieht, entscheiden Adapter und AppNavigation.
 *
 * Auch die Navigation ist ein Effect. NavigateTo nennt nur die Person. Das
 * ViewModel kennt weder Backstack noch NavKey. Es lässt sich deshalb ohne
 * Navigation testen.
 *
 * Lernziele
 * - Sie können Navigation als Effect eines ViewModels modellieren.
 */
