package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource

/**
 * Zeigt die konfigurierten Tabs in der übergebenen Reihenfolge an.
 * Die Auswahl stammt aus [selectedTopLevel]. Jeder Klick meldet den zugehörigen
 * Key an [onTopLevelSelected], auch bei erneuter Auswahl des aktiven Tabs.
 */
@Composable
fun AppBottomNavigation(
   topLevelKeys: List<TopLevelKey>,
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
 * Didaktik
 * Die App hält die Auswahl und reagiert auf Klicks. Das Composable zeigt
 * nur an und meldet Klicks. So lässt es sich mit festen Keys und einem
 * Callback ohne Navigation testen.
 *
 * Lernziele
 * - Sie können ein zustandsloses Composable mit State Hoisting bauen.
 */
