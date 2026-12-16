package de.rogallab.mobile.ui.people.create_detail.comp

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.navigationevent.NavigationEventInfo
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.ui.people.create_detail.EditorMode
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.create_detail.PersonIntent
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonAdapter(
   viewModel: PersonViewModel,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   onSaved: (String) -> Unit,
   onCancelled: () -> Unit,
   onError: (String) -> Unit,
) {
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c("<-PersonAdapter", "Composition #${nComp.intValue++}") }

   val state by viewModel.stateFlow.collectAsStateWithLifecycle()
   val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()

   // Der Handler bleibt beim Speichern aktiv. Sonst würde Back den Visit vor
   // dem Ende des Write schließen.
   NavigationBackHandler(
      state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
      isBackEnabled = isActiveDestination && lifecycle.isAtLeast(Lifecycle.State.RESUMED),
      onBackCompleted = { viewModel.onIntent(PersonIntent.Cancel) },
   )
   EffectHandler(viewModel.effects) { effect ->
      when (effect) {
         is PersonEffect.Saved -> onSaved(effect.fullName)
         PersonEffect.Cancelled -> onCancelled()
         is PersonEffect.ShowError -> onError(effect.message)
      }
   }

   // Die Picker liegen außerhalb des PersonScreen. So bleiben ihre Launcher
   // bei jedem Moduswechsel registriert.
   // Ein Ergebnis während Loading verwirft das ViewModel.
   val actionsEnabled = isActiveDestination && state.mode == EditorMode.Ready
   val failure = state.loadFailure

   Scaffold(
      modifier = Modifier.fillMaxSize().imePadding(),
      containerColor = MaterialTheme.colorScheme.surface,
      topBar = {
         TopAppBar(
            title = {
               val title = if (state.isNew) R.string.person_create else R.string.person_detail
               Text(stringResource(title))
            },
            navigationIcon = {
               IconButton(
                  enabled = actionsEnabled || isActiveDestination && failure != null,
                  onClick = {
                     val intent = if (failure == null) PersonIntent.Save else PersonIntent.Cancel
                     viewModel.onIntent(intent)
                  },
               ) {
                  val action = if (failure == null) R.string.action_save else R.string.action_back
                  Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(action))
               }
            },
         )
      },
      snackbarHost = {
         if (isActiveDestination) {
            val personId = state.person.id.takeUnless { state.isNew }
            SnackbarHost(
               hostState = snackbarHostState,
               modifier = Modifier.testTag("personSnackbarHost:$personId"),
            )
         }
      },
   ) { padding ->
      // consumeWindowInsets verhindert, dass der Inhalt die Insets ein
      // zweites Mal einrechnet.
      PersonScreen(
         state = state,
         isActiveDestination = isActiveDestination,

         actionsEnabled = actionsEnabled,
         onIntent = viewModel::onIntent,


         modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
      )
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Der Adapter verarbeitet zwei Datenrichtungen unabhängig voneinander:
 *   State zum Screen und einmalige Effects zur übergeordneten UI.
 *
 * - ShowError reicht der Adapter an den SnackbarController weiter.
 *   Saved und Cancelled meldet er an AppNavigation.
 *
 * - Im Formular erzeugen Toolbar-Pfeil und Save-Button PersonIntent.Save;
 *   der Cancel-Button erzeugt PersonIntent.Cancel. Bei einem Ladefehler führt
 *   der Toolbar-Pfeil zurück. Der Fehlerzustand bietet je nach Ursache einen
 *   Rückweg oder Retry. Während Save läuft, bleiben die Aktionen gesperrt.
 *
 * Lernziele:
 *
 * - State, Intent und Effect in einem Adapter verbinden.
 * - Meldungen und Navigation als getrennte Effect-Arten behandeln.
 */
