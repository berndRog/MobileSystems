package de.rogallab.mobile.ui.people.list

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.entities.Person

@Immutable
data class PeopleUiState(
   val isLoading: Boolean = false,
   val people: List<Person> = emptyList(),
   val loadFailure: String? = null,
   // Diese Person ist gerade wieder erschienen. Die Liste scrollt zu ihr.
   val restoredPersonId: String? = null,
   // Für diese Personen ist Undo noch möglich. Nach einer Drehung zeigt
   // AppNavigation damit die Snackbar erneut.
   val openUndos: List<PeopleEffect.ShowUndo> = emptyList(),
)

/*
 * Didaktik
 * Der UiState enthält alles, was der Screen zeigt. people enthält nur die
 * sichtbaren Personen. Eine ausgeblendete Person fehlt hier, obwohl sie noch in
 * Room steht.
 *
 * restoredPersonId ist ein Auftrag an die Liste. Er gilt nur einmal. Der Screen
 * führt ihn aus und meldet RestoreHandled. Dann setzt das ViewModel den Wert
 * zurück. Ohne diese Meldung würde die Liste später noch einmal scrollen.
 *
 * openUndos überbrückt eine Drehung. Die Snackbar endet mit der Activity, das
 * ViewModel bleibt. Es merkt sich daher, für wen Undo noch möglich ist. Es
 * speichert dafür ShowUndo, weil die Snackbar genau diese Angaben braucht.
 *
 * Lernziele
 * - Sie können sichtbare Daten von gespeicherten Daten unterscheiden.
 * - Sie können einen einmaligen Auftrag im UiState ablegen und bestätigen.
 * - Sie können Zustand ablegen, der eine neue Activity überdauern muss.
 */
