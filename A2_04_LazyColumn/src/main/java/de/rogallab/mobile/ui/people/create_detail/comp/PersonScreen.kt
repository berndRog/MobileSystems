package de.rogallab.mobile.ui.people.create_detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.ui.people.create_detail.comp.InputName

// PersonScreen ist zustandslos.
// Werte kommen von oben,
// Ereignisse gehen als Callbacks nach oben.
@Composable
fun PersonScreen(
   firstName: String,                     // State ↓
   onFirstNameChange: (String) -> Unit,   // Event ↑
   lastName: String,                      // State ↓
   onLastNameChange: (String) -> Unit,    // Event ↑
   onSave: () -> Unit,                    // Event ↑
   onCancel: () -> Unit,                  // Event ↑
   modifier: Modifier
) {
   val tag = "<-PersonScreen"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Der Wert entsteht bei jeder Recomposition neu aus den beiden Namen.
   val enableSave = firstName.isNotBlank() && lastName.isNotBlank()

   Column(
      modifier = modifier.padding(top = 8.dp).fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(16.dp)
   ){
      InputName(
         name = firstName,
         onNameChange = { it -> onFirstNameChange(it) },
         label = "Vorname"
      )
      InputName(
         name = lastName,
         onNameChange = { it -> onLastNameChange(it) },
         label = "Nachname"
      )

      Row(
         modifier = Modifier.fillMaxWidth(),
         horizontalArrangement = Arrangement.spacedBy(
            40.dp, Alignment.CenterHorizontally),
      ) {
         OutlinedButton(
            onClick = { onCancel() },
         ) {
            Text(text = "Abbrechen")
         }

         Button(
            onClick = { onSave() },
            enabled = enableSave,
         ) {
            Text(text = "Speichern")
         }
      }
   }
}

/*
 * Didaktik
 * Der PersonScreen kennt weder ViewModel noch StateFlow. Er erhält nur Namen
 * und Callbacks. Deshalb lässt er sich ohne ViewModel testen. In A2_03 nutzen
 * ihn drei Stateholder, hier nur das ViewModel.
 *
 * Ob Speichern aktiv ist, folgt direkt aus den Namen. Dafür braucht es keinen
 * eigenen State.
 *
 * Lernziele
 * - Sie können einen Screen für mehrere Stateholder wiederverwenden.
 * - Sie können einen Wert aus dem State ableiten, statt ihn zu speichern.
 */
