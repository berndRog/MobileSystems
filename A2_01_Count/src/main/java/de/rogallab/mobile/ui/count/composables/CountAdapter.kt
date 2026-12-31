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

// verbindet ViewModel und zustandslosen CountScreen3

@Composable
fun CountAdapter(
   // dasselbe ViewModel, solange die Activity lebt (auch nach Drehung)
   viewModel: CountViewModel = viewModel(),
   modifier: Modifier
) {
   val tag = "<-CountAdapter"
   val nComp = remember { mutableIntStateOf(1) } // zählt Recompositions (Logcat)
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // sammelt nur, solange die App sichtbar ist; neuer Wert → Recomposition
   val count: Int
      by viewModel.stateFlow.collectAsStateWithLifecycle()

   CountScreen3(
      count = count,                                     // State ↓
      onIncrementCount = { viewModel.incrementCount() }, // Event ↑
      modifier = modifier
   )


}
