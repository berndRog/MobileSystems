package de.rogallab.mobile.shared.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import de.rogallab.mobile.shared.domain.utilities.Alog

/**
 * Zeigt eine einzeilige Eingabe, deren Wert der Aufrufer hält.
 * Das Composable blendet die Validierungsmeldung beim Tippen aus und zeigt
 * sie nach Fokusverlust oder den IME-Aktionen Next und Done wieder an,
 * sofern ein Fehler vorliegt.
 *
 * @param value Aktueller Text aus dem Zustand des Aufrufers.
 * @param onValueChange Callback bei geändertem Eingabetext.
 * @param label Beschriftung des Eingabefelds.
 * @param leadingIcon Optionales Icon am Anfang des Felds.
 * @param validate Reine Prüffunktion. Gibt bei gültiger Eingabe null zurück,
 *    sonst die Meldung.
 * @param keyboardType Angeforderter Typ der Bildschirmtastatur.
 * @param imeAction Aktion der Bildschirmtastatur. Next bewegt den Fokus
 *    und Done entfernt ihn.
 * @param modifier Modifier für das gesamte Eingabefeld.
 */
@Composable
fun InputValueString(
   value: String,
   onValueChange: (String) -> Unit,
   modifier: Modifier = Modifier,
   label: String,
   leadingIcon: ImageVector? = null,
   validate: (String) -> String? = { null },
   keyboardType: KeyboardType = KeyboardType.Text,
   imeAction: ImeAction = ImeAction.Done,
) {
   val tag = "<-InputValueString"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   val focusManager = LocalFocusManager.current

   // Prüfung bei Fokusverlust setzt voraus, dass das Feld vorher Fokus hatte.
   // onFocusChanged kann schon während der ersten Composition laufen.
   var hasBeenFocused by rememberSaveable { mutableStateOf(false) }

   // Dieser Zustand steuert nur, ob die Validierung sichtbar ist.
   // Den eigentlichen Eingabewert hält weiterhin der Aufrufer.
   var showValidation by rememberSaveable { mutableStateOf(false) }

   // Das Ergebnis der Prüffunktion bestimmt die Anzeige:
   // - null bedeutet, dass kein Fehler vorliegt.
   // - Ein String enthält die Fehlermeldung.
   // validate bleibt eine reine Funktion. Sie ändert keinen Zustand.
   val errorMessage: String? = if (showValidation) validate(value) else null
   val isError = errorMessage != null

   OutlinedTextField(
      modifier = modifier
         .fillMaxWidth()
         .onFocusChanged { focusState ->
            when {
               focusState.isFocused -> hasBeenFocused = true
               hasBeenFocused -> showValidation = true
            }
         },

      value = value,

      onValueChange = { newValue ->

         // Beim Tippen verschwindet eine vorhandene Fehlermeldung.
         // Beim Fokusverlust oder bei Next und Done wird erneut geprüft.
         showValidation = false

         // Nur ein geänderter Text wird an den Aufrufer gemeldet.
         // Die Validierung löst selbst keinen Eingabe-Callback aus.
         if (newValue != value) {
            onValueChange(newValue)
         }
      },

      label = {
         Text(text = label)
      },

      textStyle = MaterialTheme.typography.bodyLarge,

      // Das Feld hat bereits eine Beschriftung. Das Icon ist dekorativ.
      // Ohne eigene Content Description kündigt der Screenreader
      // das Icon nicht zusätzlich an.

      leadingIcon = leadingIcon?.let { icon -> {
            Icon(imageVector = icon,  null)
         }
      },

      singleLine = true,

      keyboardOptions = KeyboardOptions(
         keyboardType = keyboardType,
         imeAction = imeAction,
      ),

      keyboardActions = KeyboardActions(
         onNext = {
            showValidation = true

            // FocusDirection.Next folgt der logischen Fokusreihenfolge.
            // Das nächste Eingabefeld muss daher räumlich nicht
            // unter dem aktuellen liegen.
            focusManager.moveFocus(
               focusDirection = FocusDirection.Next,
            )
         },

         onDone = {
            showValidation = true
            focusManager.clearFocus()
         },
      ),

      isError = isError,

      supportingText = errorMessage?.let { message ->
         {
            Text(
               text = message,
               color = MaterialTheme.colorScheme.error,
            )
         }
      },

      trailingIcon = errorMessage?.let { message ->
         {
            Icon(
               imageVector = Icons.Filled.Error,
               contentDescription = message,
               tint = MaterialTheme.colorScheme.error,
            )
         }
      },
   )
}
/*
 * ============================================================================
 * LERNZIELE UND DIDAKTISCHE HINWEISE
 * ============================================================================
 *
 * Lernziele
 * ----------
 *
 * Die Studierenden können nach der Bearbeitung dieses Beispiels:
 *
 * 1. State Hoisting erklären und anwenden.
 *
 *    Der fachlich relevante Eingabewert wird nicht im Composable
 *    gespeichert. Er wird über `value` übergeben und über `onValueChange`
 *    verändert.
 *
 *    Datenfluss:
 *
 *       UiState
 *          |
 *          v
 *       InputValueString
 *          |
 *          v
 *       UI-Ereignis
 *          |
 *          v
 *       Intent
 *          |
 *          v
 *       ViewModel
 *
 *
 * 2. fachlichen Zustand und lokalen UI-Zustand unterscheiden.
 *
 *    Fachlicher beziehungsweise formularbezogener Zustand:
 *
 *       value
 *
 *    Lokaler Darstellungszustand:
 *
 *       hasBeenFocused
 *       showValidation
 *
 *    Der lokale Zustand steuert ausschließlich, wann eine Fehlermeldung
 *    angezeigt wird. Er verändert nicht den fachlichen Eingabewert.
 *
 *
 * 3. Wertänderung und Validierung als getrennte Vorgänge behandeln.
 *
 *    `onValueChange` wird nur aufgerufen, wenn sich die Eingabe tatsächlich
 *    geändert hat.
 *
 *    Die Validierung bei Fokusverlust löst keine künstliche Wertänderung und
 *    damit auch keinen unnötigen Intent an das ViewModel aus.
 *
 *
 * 4. eine reine Validierungsfunktion formulieren.
 *
 *    Die Funktion
 *
 *       (String) -> String?
 *
 *    liefert:
 *
 *       null                 -> Eingabe ist gültig
 *       "Error message"      -> Eingabe ist ungültig
 *
 *    Die Validierungsfunktion verändert selbst keinen Zustand und verursacht
 *    keine Seiteneffekte.
 *
 *
 * 5. Eingabebereinigung und Validierung unterscheiden.
 *
 *    Diese Komponente führt keine Eingabetransformation aus. Der Aufrufer kann
 *    den neuen Wert in `onValueChange` vor dem Speichern bereinigen. Beispiele:
 *
 *       - nicht erlaubte Zeichen entfernen,
 *       - Telefonnummern auf erlaubte Zeichen begrenzen,
 *       - Leerzeichen am Anfang entfernen.
 *
 *    `validate` beurteilt den aktuell über `value` übergebenen Wert. Ob dieser
 *    zuvor bereinigt wurde, entscheidet der Aufrufer.
 *
 *
 * 6. Tastaturaktionen und Fokussteuerung einsetzen.
 *
 *    `ImeAction.Next` verschiebt den Fokus zum logisch nächsten Eingabefeld.
 *    `ImeAction.Done` beendet die Eingabe und entfernt den Fokus.
 *
 *
 * Didaktische Reduktion
 * ---------------------
 *
 * Die Komponente verwendet weiterhin die value-basierte TextField-API:
 *
 *       value: String
 *       onValueChange: (String) -> Unit
 *
 * Diese Variante zeigt den unidirektionalen Datenfluss besonders deutlich und
 * lässt sich direkt mit UiState, Intent und ViewModel verbinden.
 *
 * Neuere state-based TextField-APIs bieten zusätzliche Möglichkeiten für
 * komplexe Eingabetransformationen. Für die Einführung in State Hoisting,
 * UDF/UDI und formularbezogene Validierung würde diese zusätzliche Abstraktion
 * jedoch zunächst mehr Konzepte gleichzeitig einführen.
 *
 *
 * Didaktische Reihenfolge
 * -----------------------
 *
 * Empfohlene Einführung in mehreren Schritten:
 *
 *    1. einfaches OutlinedTextField,
 *    2. State Hoisting mit value und onValueChange,
 *    3. KeyboardType und ImeAction,
 *    4. Validierung und Fehlermeldung,
 *    5. Validierung bei Fokusverlust,
 *    6. Eingabebereinigung im aufrufenden ViewModel,
 *    7. Wiederverwendung für Name, E-Mail und Telefonnummer.
 *
 *
 * Verantwortlichkeiten
 * ---------------------
 *
 * Das Composable übernimmt:
 *
 *    - Darstellung,
 *    - lokale Sichtbarkeit der Fehlermeldung,
 *    - Tastaturkonfiguration,
 *    - Fokussteuerung,
 *    - Weitergabe geänderter Eingaben an den Aufrufer.
 *
 * Das ViewModel übernimmt:
 *
 *    - den dauerhaften Formularzustand,
 *    - die Verarbeitung von Intents,
 *    - formularübergreifende Regeln,
 *    - die Entscheidung, ob gespeichert werden darf.
 *
 * Die abschließende Prüfung vor dem Speichern liegt beim aufrufenden
 * ViewModel beziehungsweise bei einer dafür vorgesehenen Domain-Komponente:
 *
 *    - fachliche Invarianten,
 *    - Normalisierung fachlicher Werte, sofern erforderlich.
 *
 *
 * Wichtige Erkenntnis
 * -------------------
 *
 * Eine Validierung in der UI gibt früh Rückmeldung. Vor dem Speichern prüft
 * das aufrufende ViewModel die fachlichen Regeln abschließend.
 * ============================================================================
 */
