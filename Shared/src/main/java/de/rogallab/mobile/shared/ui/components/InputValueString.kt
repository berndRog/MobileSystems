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
 * Didaktik
 * InputValueString zeigt State Hoisting. Der Wert liegt im UiState des
 * Aufrufers. Das Composable bekommt ihn über value und meldet Änderungen
 * über onValueChange. Der Weg ist immer gleich: UiState -> Composable ->
 * Ereignis -> Intent -> ViewModel.
 *
 * Nur zwei Werte bleiben lokal: hasBeenFocused und showValidation. Sie
 * steuern, wann die Fehlermeldung erscheint. Den Eingabewert ändern sie
 * nicht.
 *
 * onValueChange kommt nur, wenn sich der Text wirklich ändert. Verliert das
 * Feld den Fokus, zeigt es nur die Prüfung an. Es sendet keinen Intent.
 *
 * validate ist eine reine Funktion (String) -> String?. null heißt gültig,
 * ein Text ist die Meldung. Bereinigen kann der Aufrufer in onValueChange,
 * etwa Leerzeichen am Anfang entfernen. Die Komponente ändert die Eingabe
 * nicht.
 *
 * ImeAction.Next springt zum nächsten Feld. ImeAction.Done beendet die
 * Eingabe und nimmt den Fokus weg.
 *
 * Die Komponente nutzt bewusst die TextField-API mit value und
 * onValueChange. Sie zeigt den Datenfluss am deutlichsten. Die neuere API
 * mit TextFieldState bringt mehr Konzepte auf einmal.
 *
 * Die Prüfung in der UI gibt früh Rückmeldung. Vor dem Speichern prüft das
 * ViewModel die Regeln noch einmal.
 *
 * Lernziele
 * - Sie können State Hoisting an einem Eingabefeld erklären.
 * - Sie können lokalen UI-Zustand vom Zustand im UiState unterscheiden.
 * - Sie können Änderung, Bereinigung und Prüfung einer Eingabe trennen.
 */
