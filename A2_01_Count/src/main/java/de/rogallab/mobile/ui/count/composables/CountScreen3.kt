package de.rogallab.mobile.ui.count.composables

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.shared.domain.utilities.Alog

// CountScreen3 ist zustandslos.
// Stateholder oder CountAdapter liefern den Zustand (State)
// Oder reagieren auf den Klick (Event ↑).

@Composable
fun CountScreen3(
   count: Int,                                  // State ↓
   onIncrementCount: () -> Unit,                // Event ↑
   modifier: Modifier                           // Value
) {

   val tag = "<-CountScreen3"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   Column(modifier = modifier) {
      Text(
         text = "$count",                 // zeigt den count an (State ↓)
         textAlign = TextAlign.Center,
         modifier = Modifier
            .border(border = BorderStroke(3.dp, Color.Gray))
            .padding(vertical = 8.dp)
            .fillMaxWidth()
      )

      Button(
         onClick = { onIncrementCount() },// meldet den Klick (Event ↑)
         modifier = Modifier
            .padding(vertical = 8.dp)
            .fillMaxWidth()
      ) {
         Text(text = "Hochzählen")
      }
   }

}

/*
 * Didaktik
 * CountScreen3 hält keinen Zustand. Der Wert kommt als Parameter von oben.
 * Der Klick geht als Callback nach oben. Dieses Muster heißt State Hoisting.
 * Der Datenfluss läuft nur in eine Richtung: State nach unten, Events nach
 * oben.
 *
 * Wer den Zustand hält, entscheidet der Aufrufer. Stateholder und CountAdapter
 * nutzen denselben Screen. Auch der Compose-Test ruft ihn direkt mit einem
 * eigenen Wert auf.
 *
 * Lernziele
 * - Sie können ein Composable zustandslos schreiben.
 * - Sie können State Hoisting an diesem Beispiel erklären.
 */
