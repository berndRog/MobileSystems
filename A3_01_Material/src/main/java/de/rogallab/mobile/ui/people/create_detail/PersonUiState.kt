package de.rogallab.mobile.ui.people.create_detail

import androidx.compose.runtime.Immutable

@Immutable
data class PersonUiState(
   val form: PersonForm = PersonForm(),
   // true wenn id == null -> Create), false -> Update
   val isNew: Boolean = true,
   // Was tut der Editor gerade: laden, bearbeiten, speichern oder Ladefehler zeigen.
   val mode: EditorMode = EditorMode.Ready,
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
 * Der Modus LoadFailed trägt den Ladefehler. Der Screen zeigt die Meldung
 * an, bis der Nutzer Retry oder Cancel wählt.
 *
 * Lernziele
 * - Sie können erklären, welche Felder der UiState für Create und Update
 *   braucht.
 * - Sie können begründen, warum ein Ladefehler State ist und kein Effect.
 */
