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
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Variante mit zwei einzelnen States:
   // var firstName by remember { mutableStateOf("") }
   // var lastName  by remember { mutableStateOf("") }

   // Hier hält ein einziger State das ganze Formular.
   var form by remember { mutableStateOf(PersonForm()) }

   PersonScreen(
      firstName = form.firstName,              // State ↓
      onFirstNameChange = { it: String ->      // Event ↑
         Alog.d(tag, "onFirstNameChange: $it")
         // firstName = it
         form = form.copy(firstName = it)      // copy erzeugt ein neues Formular
      },

      lastName = form.lastName,
      onLastNameChange = { it: String ->
         Alog.d(tag, "onLastNameChange: $it")
      // lastName = it
         form = form.copy(lastName = it)      // copy erzeugt ein neues Formular
      },
      onSave = { Alog.d(tag, "onSave clicked ${form.toPerson()}") },
      onCancel = { Alog.d(tag, "onCancel clicked") },
      modifier = modifier
   )

}

/*
 * Didaktik
 * In dieser Variante hält der Adapter das Formular selbst. PersonForm ist
 * unveränderlich. Jede Eingabe erzeugt mit copy ein neues Formular. Der State
 * erhält damit einen neuen Wert, und Compose zeichnet den Screen neu.
 *
 * remember verliert das Formular bei einer Drehung des Geräts. Die beiden
 * ViewModel-Varianten behalten es.
 *
 * Lernziele
 * - Sie können ein Formular als unveränderliches Objekt in einem State halten.
 */
