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
import de.rogallab.mobile.ui.navigation.TopLevel
import de.rogallab.mobile.R

/** Renders tab selection without owning navigation state or changing a back stack. */
@Composable
fun AppBottomNavigation(selectedTopLevel: TopLevel, onTopLevelSelected: (TopLevel) -> Unit) {
   NavigationBar(modifier = Modifier.testTag("newsBottomNavigation")) {
      NavigationBarItem(
         selected = selectedTopLevel == TopLevel.NEWS,
         onClick = { onTopLevelSelected(TopLevel.NEWS) },
         icon = {
            Icon(
               if (selectedTopLevel == TopLevel.NEWS) Icons.Filled.Search else Icons.Outlined.Search,
               contentDescription = stringResource(R.string.nav_news),
            )
         },
         label = { Text(stringResource(R.string.nav_news)) },
      )
      NavigationBarItem(
         selected = selectedTopLevel == TopLevel.ARTICLES,
         onClick = { onTopLevelSelected(TopLevel.ARTICLES) },
         icon = {
            Icon(
               if (selectedTopLevel == TopLevel.ARTICLES) Icons.Filled.Bookmarks else Icons.Outlined.Bookmarks,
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
