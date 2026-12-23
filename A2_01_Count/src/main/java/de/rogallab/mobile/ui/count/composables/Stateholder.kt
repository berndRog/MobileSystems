package de.rogallab.mobile.ui.count.composables

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import de.rogallab.mobile.shared.domain.utilities.Alog

// Stateholder hält den Zustand count und gibt ihn an CountScreen3 weiter.
@Composable
fun Stateholder(
   initCount: Int,
   modifier: Modifier
) {
   val tag = "<-Stateholder"
   // nComp zählt, wann Compose diesen Inhalt erneut ausführt (re-composition).
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // rememberSaveable sichert den Zustand count, wenn die Activity neu entsteht.
   // count übersteht dadurch eine Drehung des Geräts.
   var count: Int by rememberSaveable { mutableIntStateOf(initCount) }

   // Nur der Stateholder ändert den Zustand count.
   fun incrementCount() {
      count += 1
      Alog.d(tag, "onIncrementCount() $count")
   }

   CountScreen3(
      count = count,                           // State ↓
      onIncrementCount = { incrementCount() }, // Event ↑
      modifier = modifier
   )

}

/*
 * Didaktik
 * Der Stateholder trennt Zustand und Darstellung. Er hält den Zähler und
 * ändert ihn. CountScreen3 zeigt ihn nur an.
 *
 * remember verliert den Wert bei einer Drehung des Geräts. rememberSaveable
 * legt ihn vorher in einem Bundle ab und liest ihn danach wieder. Das geht
 * nur für einfache Werte. Größere Zustände gehören in ein ViewModel wie bei
 * CountAdapter.
 *
 * Lernziele
 * - Sie können remember und rememberSaveable unterscheiden.
 * - Sie können einen Zustand in ein aufrufendes Composable anheben.
 */
