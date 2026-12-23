package de.rogallab.mobile.ui.people.create_detail.comp

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import de.rogallab.mobile.shared.domain.utilities.Alog

// Ein Textfeld für einen Namen. Den Text hält der Aufrufer.

@Composable
fun InputName(
   name: String,                     // State ↓
   onNameChange: (String) -> Unit,   // Event ↑
   label: String = "Name"
) {
   val tag = "<-InputName"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   TextField(
      modifier = Modifier
         .fillMaxWidth(),
      // Das Feld zeigt immer value. Eine Eingabe erscheint erst, wenn der
      // Aufrufer den neuen Namen zurückgibt.
      value = name,                                        // State ↓
      onValueChange = { it: String ->
         Alog.d("<-InputName", "onValueChange: $it")
         onNameChange(it)                    // Event ↑

      },
      label = { Text(text = label) },
      singleLine = true,
      // Die Längenprüfung zeigt, wie ein Feld einen Fehler anzeigt.
      isError =  name.length > 20,
      supportingText = {
         if (name.length > 20) {
            Text("Zu lang (maximal 20 Zeichen)")
         }
      }
   )
}

/*
 * Didaktik
 * Ein TextField speichert seinen Text nicht selbst. Es zeigt value an und
 * meldet jede Eingabe über onValueChange. Erst der Aufrufer übernimmt den
 * neuen Text. Bei der nächsten Recomposition erscheint er im Feld.
 *
 * InputName gibt beides weiter. Wo der Text liegt, entscheidet der Aufrufer:
 * im Adapter oder im ViewModel. Dasselbe Feld dient für Vor- und Nachnamen.
 *
 * Lernziele
 * - Sie können ein TextField über value und onValueChange steuern.
 * - Sie können ein wiederverwendbares Eingabefeld zustandslos schreiben.
 */
