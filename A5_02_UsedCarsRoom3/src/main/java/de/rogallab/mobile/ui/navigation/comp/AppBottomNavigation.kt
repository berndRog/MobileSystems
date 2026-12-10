package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import de.rogallab.mobile.ui.navigation.*

/** Pure selection UI. History and stack mutations belong to AppNavigation. */
@Composable
fun AppBottomNavigation(
   selectedTopLevel: TopLevel,
   onTopLevelSelected: (TopLevel) -> Unit,
) {
   NavigationBar(modifier = Modifier.testTag("bottomNavigationBar")) {
      TopLevel.entries.forEach { owner ->
         val item = when (owner) {
            TopLevel.PEOPLE -> PeopleTopLevel
            TopLevel.CARS -> CarsTopLevel
            TopLevel.TDRIVES -> TDrivesTopLevel
         }
         val selected = selectedTopLevel == owner
         val label = stringResource(item.labelResourceId)
         NavigationBarItem(
            selected = selected,
            onClick = { onTopLevelSelected(owner) },
            icon = {
               Icon(if (selected) item.iconActive else item.iconOutlined, contentDescription = label)
            },
            label = { Text(label) },
         )
      }
   }
}
