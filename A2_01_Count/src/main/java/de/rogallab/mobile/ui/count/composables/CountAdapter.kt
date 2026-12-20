package de.rogallab.mobile.ui.count.composables

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.ui.count.CountViewModel

// Der Adapter verbindet das ViewModel mit dem zustandslosen CountScreen3.

@Composable
fun CountAdapter(
   // viewModel() liefert dasselbe ViewModel, solange die Activity existiert.
   // Das gilt auch nach einer Drehung des Geräts.
   viewModel: CountViewModel = viewModel(),
   modifier: Modifier
) {
   val tag = "<-CountAdapter"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Der Adapter sammelt den StateFlow nur, solange die App sichtbar ist.
   // Jeder neue Wert löst eine Recomposition aus.
   val count: Int
      by viewModel.stateFlow.collectAsStateWithLifecycle()

   CountScreen3(
      count = count,                                     // State ↓
      onIncrementCount = { viewModel.incrementCount() }, // Event ↑
      modifier = modifier
   )


}
