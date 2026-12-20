package de.rogallab.mobile.ui.people.create_detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import de.rogallab.mobile.shared.domain.utilities.Alog

@Composable
fun PersonAdapterSth(
   modifier: Modifier
) {
   val tag = "<-PersonAdapterSth"
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Observable local state,  state by delegate
   // var firstName by remember { mutableStateOf("") }
   // var lastName  by remember { mutableStateOf("") }

   // Das Formular hält den lokalen Zustand der Eingabefelder.
   var form by remember { mutableStateOf(PersonForm()) }

   PersonScreen(
      firstName = form.firstName,              // State ↓
      onFirstNameChange = { it: String ->        // Event ↑
         Alog.d(tag, "onFirstNameChange: $it")
      // firstName = it
         form = form.copy(firstName = it)   // Unveränderlichen Formularzustand aktualisieren
      },

      lastName = form.lastName,
      onLastNameChange = { it: String ->
         Alog.d(tag, "onLastNameChange: $it")
      // lastName = it
         form = form.copy(lastName = it)  // Unveränderlichen Formularzustand aktualisieren
      },
      onSave = { Alog.d(tag, "onSave clicked ${form.toPerson()}") },
      onCancel = { Alog.d(tag, "onCancel clicked") },
      modifier = modifier
   )

}
