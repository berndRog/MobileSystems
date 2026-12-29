package de.rogallab.mobile.ui.people.create_update

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.readmodels.SellerCarItem

@Immutable
data class PersonUiState(
   val form: PersonForm = PersonForm(),
   // Ohne ID: neue Person (Create). Mit ID: vorhandene Person (Update).
   val isNew: Boolean = true,
   // Was der Editor gerade tut. LoadFailed trägt den Ladefehler.
   val mode: PersonEditorMode = PersonEditorMode.Ready,
   // Die Autos lädt erst der Button "Angebotene Fahrzeuge".
   val cars: List<SellerCarItem> = emptyList(),
   val isCarsLoading: Boolean = false,
)

/*
 * Didaktik
 * In A2_04 enthielt der UiState nur das Formular. Ab A3_01 kann derselbe
 * Editor anlegen und ändern. Er muss eine vorhandene Person zuerst laden.
 *
 * isNew legt das ViewModel einmal beim Start fest. Ohne ID legt der Editor
 * eine Person an (Create), mit ID ändert er sie (Update). Der Adapter wählt
 * damit den Titel, Save wählt create() oder update().
 *
 * mode beschreibt, was der Editor gerade tut: laden, bearbeiten, speichern
 * oder einen Ladefehler zeigen. Der Screen und die erlaubten Intents richten
 * sich danach.
 *
 * Ein eigenes Feld für den Ladefehler gibt es nicht. Der Modus LoadFailed
 * trägt ihn. Der Fehler ist State und kein Effect: Er ersetzt das Formular
 * und bleibt sichtbar, bis der Nutzer reagiert.
 *
 * Lernziele
 * - Sie können erklären, welche Felder der UiState für Create und Update
 *   braucht.
 * - Sie können begründen, warum ein Ladefehler State ist und kein Effect.
 */
