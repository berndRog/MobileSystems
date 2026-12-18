package de.rogallab.mobile.ui.people.list.comp

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   selectedTopLevel: TopLevelKey,
   onTopLevelSelected: (TopLevelKey) -> Unit,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onConfirmRemove: (String, String, String) -> Unit,
   onNavigateTo: (String?) -> Unit,
   modifier: Modifier = Modifier,
) {
   val tag = "<-PeopleAdapter"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Der Adapter sammelt den UiState nur, solange die App sichtbar ist.
   val peopleUiState: PeopleUiState
   by viewModel.stateFlow.collectAsStateWithLifecycle()
   val loadFailure = peopleUiState.loadFailure

   // REST liefert keine Änderungen von selbst. Die Liste lädt neu, sobald
   // sie aktiv wird, auch nach der Rückkehr aus dem Editor.
   LaunchedEffect(viewModel, isActiveDestination) {
      if (isActiveDestination) viewModel.onIntent(PeopleIntent.Read)
   }

   // AppNavigation hält Snackbar und Navigator. Deshalb gibt der Adapter die
   // Effects über Callbacks weiter.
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

   val activity = LocalActivity.current

   Scaffold(
      modifier = modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.surface,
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
      snackbarHost = {
         if (isActiveDestination) {
            SnackbarHost(snackbarHostState, modifier = Modifier.testTag("snackbarHost"))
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
            modifier = Modifier.testTag("peopleCreateFab"),
            containerColor = colorScheme.secondary,
            onClick = { viewModel.onIntent(PeopleIntent.Create)
            },
            icon = {
               Icon(imageVector = Icons.Default.Add,
                  contentDescription = null)
            },
            text = { Text(text = stringResource(R.string.action_create))
            },
         )
      },
   ) { innerPadding ->
      // consumeWindowInsets verhindert, dass der Inhalt die Insets ein
      // zweites Mal einrechnet.
      val contentModifier = Modifier.fillMaxSize()
         .padding(innerPadding).consumeWindowInsets(innerPadding)
      // Ein Fehler bleibt auch während Retry sichtbar. Die große Ladeanzeige
      // erscheint nur bei leerer Liste. Sonst bleibt die Liste beim Neuladen
      // stehen und behält ihre Scrollposition.
      if (loadFailure != null) {
         Column(
            modifier = contentModifier.padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
         ) {
            Text(text = loadFailure)
            Button(
               enabled = !peopleUiState.isLoading,
               onClick = { viewModel.onIntent(PeopleIntent.RetryLoad) },
            ) {
               if (peopleUiState.isLoading) {
                  CircularProgressIndicator(
                     modifier = Modifier.size(20.dp),
                     strokeWidth = 2.dp,
                  )
               } else {
                  Text(text = stringResource(R.string.action_retry))
               }
            }
         }
      } else if (peopleUiState.isLoading && peopleUiState.listItems.isEmpty()) {
         Box(modifier = contentModifier, contentAlignment = Alignment.TopCenter) {
            CircularProgressIndicator(modifier = Modifier.size(64.dp))
         }
      } else {
         PeopleScreen(
            people = peopleUiState.listItems,
            onDetail = { personId ->
               viewModel.onIntent(PeopleIntent.Detail(personId))
            },
            onDelete = { personId ->
               viewModel.onIntent(PeopleIntent.RequestRemove(personId))
            },
            modifier = contentModifier
               .padding(horizontal = 16.dp),
         )
      }
   }
}

/*
 * Didaktik
 * Der Adapter verbindet PeopleViewModel und PeopleScreen. Er sammelt den
 * UiState und wählt zwischen Ladeanzeige, Fehlertext und Liste. Aktionen des
 * Screens gibt er als Intents weiter.
 *
 * Der UiState wird nur gesammelt, solange die App sichtbar ist. Das spart
 * Arbeit im Hintergrund. Eine REST-Liste aktualisiert sich nicht von selbst.
 * Deshalb sendet der Adapter Read, sobald die Liste aktiv wird.
 *
 * Die BottomNavigation steht nur im Scaffold der drei Listen. Ein Editor hat
 * keine. Der Nutzer verlässt ihn über Save, Cancel oder Back.
 *
 * Lernziele
 * - Sie können UiState, Effects und Scaffold in einem Adapter verbinden.
 * - Sie können die BottomNavigation in ein Scaffold einsetzen.
 */
