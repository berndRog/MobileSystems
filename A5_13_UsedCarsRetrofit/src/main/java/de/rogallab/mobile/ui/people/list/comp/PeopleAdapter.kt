package de.rogallab.mobile.ui.people.list.comp

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.shared.ui.navigation.multiple.AppBottomNavigation
import de.rogallab.mobile.shared.ui.navigation.multiple.TopLevelKey
import de.rogallab.mobile.ui.navigation.topLevelKeys
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleUiState
import de.rogallab.mobile.ui.people.list.PeopleViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeopleAdapter(
   viewModel: PeopleViewModel,
   snackbarHostState: SnackbarHostState, // State ↓ (Host und Controller gehören der Activity)
   isActiveDestination: Boolean,                      // nur aktiver Entry: Eingaben und Meldungen
   selectedTopLevel: TopLevelKey,                     // State ↓ (aktiver Tab)
   onTopLevelSelected: (TopLevelKey) -> Unit,         // Event ↑ (Tab wechseln)
   onMessage: (String) -> Unit,                       // Event ↑ (Text an die Snackbar)
   onError: (String) -> Unit,                         // Event ↑ (Fehler an die Snackbar)
   onConfirmRemove: (String, String, String) -> Unit, // Event ↑ (Rückfrage über die Snackbar)
   onNavigateTo: (String?) -> Unit,                   // Event ↑ (Ziel an AppNavigation)
   modifier: Modifier = Modifier,
) {
   val tag = "<-PeopleAdapter"
   val nComp = remember { mutableIntStateOf(1) } // zählt Recompositions (Logcat)
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // sammelt nur, solange die App sichtbar ist
   val peopleUiState: PeopleUiState
      by viewModel.stateFlow.collectAsStateWithLifecycle()

   // REST meldet keine Änderungen: neu laden, sobald die Liste aktiv wird
   LaunchedEffect(viewModel, isActiveDestination) {
      if (isActiveDestination) viewModel.onIntent(PeopleIntent.Read)
   }

   // sammelt Effects: jeder kommt genau einmal an
   EffectHandler(viewModel.effects) { peopleEffect ->
      when (peopleEffect) {
         is PeopleEffect.ShowMessage -> onMessage(peopleEffect.message)
         is PeopleEffect.ShowError -> onError(peopleEffect.message)
         is PeopleEffect.ConfirmRemove -> onConfirmRemove(
            peopleEffect.message,
            peopleEffect.actionLabel,
            peopleEffect.personId,
         )
         is PeopleEffect.NavigateTo -> onNavigateTo(peopleEffect.personId)
      }
   }

   val activity = LocalActivity.current // einziger Screen: Exit beendet die Activity

   Scaffold(
      modifier = modifier.fillMaxSize(),
      containerColor = colorScheme.surface,
      topBar = {
         TopAppBar(
            navigationIcon = {
               IconButton(onClick = {
                  Alog.d(tag, "Exit Application")
                  activity?.finish()
               }) {
                  Icon(imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                     contentDescription = "Exit")
               }
            },
            title = { Text(text = stringResource(R.string.people_list)) }
         )
      },
      snackbarHost = { // nur aktiver Entry: Meldung sonst doppelt
         if (isActiveDestination) {
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.testTag("peopleSnackbarHost"))
         }
      },
      bottomBar = {
         AppBottomNavigation(
            topLevelKeys = topLevelKeys,
            selectedTopLevel = selectedTopLevel,
            onTopLevelSelected = onTopLevelSelected,
         )
      },
      floatingActionButton = {
         ExtendedFloatingActionButton(
            modifier = Modifier
               .testTag("peopleCreateFab"),
            containerColor = colorScheme.secondary,
            onClick = { viewModel.onIntent(PeopleIntent.Create) },
            // Text beschreibt die Aktion: Icon ohne contentDescription
            icon = {
               Icon(imageVector = Icons.Default.Add,
                  contentDescription = null)
            },
            text = { Text(text = stringResource(R.string.action_create)) },
         )
      },
   ) { innerPadding ->
      val contentModifier = Modifier.fillMaxSize()
         .padding(innerPadding).consumeWindowInsets(innerPadding) // Insets nicht doppelt rechnen
      // Callbacks statt ViewModel: Screen hängt nur an Parametern
      PeopleScreen(
         state = peopleUiState,
         onRetry = { viewModel.onIntent(PeopleIntent.RetryLoad) },
         onUpdate = { viewModel.onIntent(PeopleIntent.Update(it)) },
         // Wischen löscht nicht sofort: erst die Rückfrage
         onRemove = { viewModel.onIntent(PeopleIntent.RequestRemove(it)) },
         modifier = contentModifier,
      )
   }
}

/*
 * Didaktik
 * Der Adapter verbindet PeopleViewModel und PeopleScreen. Er sammelt den
 * UiState und gibt ihn an den Screen weiter. Aus den Callbacks des Screens
 * macht er Intents. Wischen zum Löschen wird so zu RequestRemove.
 *
 * Der UiState wird nur gesammelt, solange die App sichtbar ist. Das spart
 * Arbeit im Hintergrund. Eine REST-Liste aktualisiert sich nicht von selbst.
 * Deshalb sendet der Adapter Read, sobald die Liste aktiv wird.
 *
 * Das Scaffold ordnet TopAppBar, FAB und Snackbar an. Es hält die Abstände
 * zwischen ihnen selbst ein. Der Adapter gibt nur das innerPadding an den
 * Inhalt weiter.
 *
 * Die BottomNavigation steht nur im Scaffold der drei Listen. Ein Editor hat
 * keine. Der Nutzer verlässt ihn über Save, Cancel oder Back.
 *
 * Lernziele
 * - Sie können UiState, Effects und Scaffold in einem Adapter verbinden.
 * - Sie können erklären, wozu collectAsStateWithLifecycle dient.
 * - Sie können die BottomNavigation in ein Scaffold einsetzen.
 */
