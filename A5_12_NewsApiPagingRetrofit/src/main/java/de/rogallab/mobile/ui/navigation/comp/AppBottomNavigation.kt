package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import de.rogallab.mobile.ui.navigation.TopLevelKey
import de.rogallab.mobile.ui.navigation.topLevelKeys

// Selection and navigation operations remain with the caller.
@Composable
fun AppBottomNavigation(
   selectedTopLevel: TopLevelKey,
   onTopLevelSelected: (TopLevelKey) -> Unit,
) {
   NavigationBar(modifier = Modifier.testTag("bottomNavigationBar")) {
      topLevelKeys.forEach { key ->
         val selected = key == selectedTopLevel
         val label = stringResource(key.labelRes)
         NavigationBarItem(
            selected = selected,
            onClick = { onTopLevelSelected(key) },
            icon = {
               Icon(
                  imageVector = key.icon,
                  contentDescription = label,
               )
            },
            label = { Text(label) },
         )
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * Die Einträge werden aus topLevelKeys erzeugt; Icon und Text liefert der Key.
 * selected steuert die Material-3-Hervorhebung; das Icon bleibt unverändert.
 * Auswahl und Wechsel-Callback kommen aus AppNavigation; diese Komponente
 * kennt weder Backstacks noch fachliche ViewModels.
 */
