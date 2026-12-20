package de.rogallab.mobile.ui.count.composables

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.shared.domain.utilities.Alog

// CountScreen1 erzeugt und ändert seinen Zustand selbst.

@Composable
fun CountScreen1(
   initCount: Int,          // State ↓
   modifier: Modifier   // Value
) {
   val tag = "<-CountScreen1"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // remember behält den State über Recompositions hinweg. Ohne remember
   // stünde der Zähler nach jeder Recomposition wieder auf initCount.
   val state: MutableState<Int> = remember { mutableIntStateOf(initCount) }

   Column(
      modifier = modifier
   ) {

      Text(
         text = state.value.toString(),  // liest den State
         textAlign = TextAlign.Center,
         modifier = Modifier
            .border(border = BorderStroke(3.dp, Color.Gray))
            .padding(vertical = 8.dp)
            .fillMaxWidth()
      )

      Button(
         onClick = {
            state.value++
            Alog.d(tag, "${state.value}")
         },  // schreibt den State
         modifier = Modifier
            .padding(vertical = 8.dp)
            .fillMaxWidth()
      ) {
         Text ( text = "Hochzählen" )
      }
   }
}

/*
 * Didaktik
 * Ein State ist ein beobachtbarer Wert. Liest ein Composable state.value,
 * merkt sich Compose diese Abhängigkeit. Ändert sich der Wert, führt Compose
 * genau die betroffenen Composables erneut aus.
 *
 * remember speichert den State in der Composition. Nach einer Drehung des
 * Geräts entsteht die Composition neu. Der Zähler beginnt dann wieder bei
 * initCount.
 *
 * Lernziele
 * - Sie können einen State mit remember und mutableIntStateOf anlegen.
 * - Sie können erklären, wann Compose ein Composable erneut ausführt.
 */
