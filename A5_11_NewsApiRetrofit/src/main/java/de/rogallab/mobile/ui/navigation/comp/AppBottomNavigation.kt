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

/** Renders tab selection without owning navigation state or changing a back stack. */
@Composable
fun AppBottomNavigation(
   selectedTopLevel: TopLevelKey,
   onTopLevelSelected: (TopLevelKey) -> Unit,
) {
   NavigationBar(modifier = Modifier.testTag("newsBottomNavigation")) {
      topLevelKeys.forEach { key ->
         val selected = key == selectedTopLevel
         val label = stringResource(key.labelRes)
         NavigationBarItem(
            selected = selected,
            onClick = { onTopLevelSelected(key) },
            icon = {
               Icon(
                  imageVector = if (selected) key.selectedIcon else key.unselectedIcon,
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
 * Die Einträge werden aus topLevelKeys erzeugt; Icons und Texte liefert der Key.
 * Auswahl und Wechsel-Callback kommen aus AppNavigation; diese Komponente
 * kennt weder Backstacks noch fachliche ViewModels.
 */
