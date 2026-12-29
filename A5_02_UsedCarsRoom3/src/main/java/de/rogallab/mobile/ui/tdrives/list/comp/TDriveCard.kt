package de.rogallab.mobile.ui.tdrives.list.comp

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.ui.common.DateTimeText
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

@Composable
fun TDriveCard(
   driverFullName: String,
   carDisplayName: String,
   start: Instant,
   isCompleted: Boolean,
   modifier: Modifier = Modifier,
) {
   val tag = "<-TDriveCard"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   Card(
      modifier = modifier
         // Fahrer und Auto brauchen zusammen oft zwei Zeilen.
         .height(90.dp)
         .fillMaxWidth(),
      shape = RoundedCornerShape(percent = 10),
   ) {
      Row(
         modifier = Modifier
            .padding(all = 4.dp)
            .fillMaxSize(),
         verticalAlignment = Alignment.CenterVertically,
      ) {
         Column(
            modifier = Modifier
               .weight(1f)
               .padding(start = 8.dp),
         ) {
            Text(
               text = stringResource(R.string.tdrive_card_title, driverFullName, carDisplayName),
               style = MaterialTheme.typography.bodyLarge,
            )
            Text(
               text = DateTimeText.format(start.toLocalDateTime(TimeZone.currentSystemDefault())),
               style = MaterialTheme.typography.bodySmall,
            )
            Text(
               text = stringResource(
                  if (isCompleted) R.string.tdrive_status_completed
                  else R.string.tdrive_status_planned,
               ),
               style = MaterialTheme.typography.bodySmall,
            )
         }
      }
   }
}
