package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import de.rogallab.mobile.R

/** Renders tab selection without owning navigation state or changing a back stack. */
@Composable
fun NewsBottomNavigation(selectedTab: Int, onTabSelected: (Int) -> Unit) {
   NavigationBar(modifier = Modifier.testTag("newsBottomNavigation")) {
      NavigationBarItem(
         selected = selectedTab == 0,
         onClick = { onTabSelected(0) },
         icon = {
            Icon(
               if (selectedTab == 0) Icons.Filled.Search else Icons.Outlined.Search,
               contentDescription = stringResource(R.string.nav_news),
            )
         },
         label = { Text(stringResource(R.string.nav_news)) },
      )
      NavigationBarItem(
         selected = selectedTab == 1,
         onClick = { onTabSelected(1) },
         icon = {
            Icon(
               if (selectedTab == 1) Icons.Filled.Bookmarks else Icons.Outlined.Bookmarks,
               contentDescription = stringResource(R.string.nav_saved),
            )
         },
         label = { Text(stringResource(R.string.nav_saved)) },
      )
   }
}

/*
 * Didaktik und Lernziele
 *
 * Beide Listenadapter verwenden dieselbe zustandslose BottomNavigation.
 * Auswahl und Wechsel-Callback kommen aus AppNavigation; diese Komponente
 * kennt weder Backstacks noch fachliche ViewModels.
 */
