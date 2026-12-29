package de.rogallab.mobile.ui.tdrives.create_update.comp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.CarSelectItem
import de.rogallab.mobile.domain.readmodels.PersonSelectItem
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.components.InputValueString
import de.rogallab.mobile.ui.common.DateTimeText
import de.rogallab.mobile.ui.common.PersonSelectionField
import de.rogallab.mobile.ui.tdrives.create_update.TDriveForm
import de.rogallab.mobile.ui.tdrives.create_update.TDriveIntent
import de.rogallab.mobile.ui.tdrives.create_update.TDriveValidator

@Composable
fun TDriveContent(
   form: TDriveForm,
   people: List<PersonSelectItem>,
   cars: List<CarSelectItem>,
   validator: TDriveValidator,
   onIntent: (TDriveIntent) -> Unit,
   isPeopleLoading: Boolean = false,
   peopleLoadFailure: String? = null,
   isCarsLoading: Boolean = false,
   carsLoadFailure: String? = null,
   modifier: Modifier = Modifier,
) {
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c("<-TDriveContent", "Composition #${nComp.intValue++}") }

   Column(
      modifier = modifier,
      verticalArrangement = Arrangement.spacedBy(12.dp),
   ) {
      if (isPeopleLoading) {
         CircularProgressIndicator()
      } else if (peopleLoadFailure != null) {
         Text(text = peopleLoadFailure)
         Button(onClick = { onIntent(TDriveIntent.RetryPeople) }) {
            Text(stringResource(R.string.action_retry))
         }
      } else {
         PersonSelectionField(
            people = people,
            selectedPersonId = form.personId,
            label = stringResource(R.string.person_selection_label),
            allowNone = false,
            onPersonSelected = { personId ->
               onIntent(TDriveIntent.PersonChange(personId))
            },
         )
      }

      if (isCarsLoading) {
         CircularProgressIndicator()
      } else if (carsLoadFailure != null) {
         Text(text = carsLoadFailure)
         Button(onClick = { onIntent(TDriveIntent.RetryCars) }) {
            Text(stringResource(R.string.action_retry))
         }
      } else {
         CarSelectionField(
            cars = cars,
            selectedCarId = form.carId,
            onCarSelected = { carId ->
               onIntent(TDriveIntent.CarChange(carId))
            },
         )
      }

      InputValueString(
         value = form.startInput,
         onValueChange = { start ->
            onIntent(TDriveIntent.StartChange(start))
         },
         label = stringResource(
            R.string.start,
            DateTimeText.pattern,
         ),
         leadingIcon = Icons.Default.DateRange,
         validate = validator::validateStart,
         keyboardType = KeyboardType.Text,
         imeAction = ImeAction.Next,
      )

      Row(
         modifier = Modifier.fillMaxWidth(),
         verticalAlignment = Alignment.CenterVertically,
      ) {
         Checkbox(
            checked = form.isCompleted,
            onCheckedChange = { isCompleted ->
               onIntent(TDriveIntent.CompletedChange(isCompleted))
            },
         )
         Text(
            text = stringResource(R.string.tdrive_completed),
         )
      }
   }
}
