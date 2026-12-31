package de.rogallab.mobile.ui.people.create_update.comp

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.navigationevent.NavigationEventInfo
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.shared.ui.images.CameraPickerHandler
import de.rogallab.mobile.shared.ui.images.GalleryPickerHandlerSingle
import de.rogallab.mobile.ui.people.create_update.PersonEditorMode
import de.rogallab.mobile.ui.people.create_update.PersonEffect
import de.rogallab.mobile.ui.people.create_update.PersonIntent
import de.rogallab.mobile.ui.people.create_update.PersonViewModel
import org.koin.compose.koinInject
import de.rogallab.mobile.shared.R as SharedR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonAdapter(
   viewModel: PersonViewModel,
   snackbarHostState: SnackbarHostState, // State ↓ (Host und Controller gehören der Activity)
   isActiveDestination: Boolean,         // nur aktiver Entry: Eingaben und Meldungen
   onSaved: (String) -> Unit,            // Event ↑ (AppNavigation schließt den Visit)
   onCancelled: () -> Unit,              // Event ↑ (ohne Meldung)
   onNavigateToCar: (String) -> Unit,    // Event ↑ (Auto öffnen)
   onError: (String) -> Unit,            // Event ↑ (Fehler an die Snackbar)
   imageFileStorage: IImageFileStorage = koinInject(),
) {
   val nComp = remember { mutableIntStateOf(1) } // zählt Recompositions (Logcat)
   SideEffect { Alog.c("<-PersonAdapter", "Composition #${nComp.intValue++}") }

   // sammelt nur, solange die App sichtbar ist
   val state by viewModel.stateFlow.collectAsStateWithLifecycle()
   val pickerError = stringResource(SharedR.string.error_image_save)
   var showCars by remember { mutableStateOf(false) } // nur Darstellung: nicht im UiState

   // Back nur beim Speichern sperren: sonst schlösse Back vor Ende des Write
   NavigationBackHandler(
      state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
      isBackEnabled = isActiveDestination && state.mode == PersonEditorMode.Saving,
      onBackCompleted = {},
   )
   // sammelt Effects: jeder kommt genau einmal an
   EffectHandler(viewModel.effects) { effect ->
      when (effect) {
         is PersonEffect.Saved -> onSaved(effect.fullName)
         PersonEffect.Cancelled -> onCancelled()
         PersonEffect.ShowCars -> showCars = true
         is PersonEffect.ShowError -> onError(effect.message)
      }
   }

   // Picker außerhalb des Screens: Launcher bleiben registriert
   GalleryPickerHandlerSingle(
      onImageSelected = { viewModel.onIntent(PersonIntent.GalleryImageSelected(it)) },
   ) { gallery ->
      CameraPickerHandler(
         imageFileStorage = imageFileStorage,
         onPhotoStored = { viewModel.onIntent(PersonIntent.CameraImageTaken(it)) },
         onError = { viewModel.onIntent(PersonIntent.ImageFailed(pickerError)) },
      ) { camera ->
         // Sperre an einer Stelle (auch bei laufender Kamera): TopAppBar = Screen
         val actionsEnabled = isActiveDestination && state.mode == PersonEditorMode.Ready &&
            !camera.isBusy
         // nach Ladefehler: Pfeil führt nur zurück
         val hasLoadFailed = state.mode is PersonEditorMode.LoadFailed

         Scaffold(
            modifier = Modifier.fillMaxSize().imePadding(), // Tastatur verkleinert den Scaffold
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
               TopAppBar(
                  title = {
                     // Titel: Anlegen (Create) oder Ändern (Update)
                     val title = if (state.isNew) R.string.person_create else R.string.person_update
                     Text(stringResource(title))
                  },
                  // Pfeil-Zurück speichert und schließt (wie viele Apps); Cancel ohne Speichern
                  navigationIcon = {
                     IconButton(
                        enabled = actionsEnabled || isActiveDestination && hasLoadFailed,
                        onClick = {
                           val intent = if (hasLoadFailed) PersonIntent.Cancel else PersonIntent.Save
                           viewModel.onIntent(intent)
                        },
                     ) {
                        val action = if (hasLoadFailed) R.string.action_back else R.string.action_save
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(action))
                     }
                  },
               )
            },
            snackbarHost = { // nur aktiver Entry: Meldung sonst doppelt
               if (isActiveDestination) {
                  val personId = state.form.id.takeUnless { state.isNew }
                  SnackbarHost(
                     hostState = snackbarHostState,
                     modifier = Modifier.testTag("personSnackbarHost:$personId"),
                  )
               }
            },
         ) { innerPadding ->
            val contentModifier = Modifier
               .fillMaxSize()
               .padding(innerPadding)
               .consumeWindowInsets(innerPadding) // Insets nicht doppelt rechnen

            // Callbacks statt ViewModel: Screen hängt nur an Parametern
            PersonScreen(
               state = state,
               isActiveDestination = isActiveDestination,
               cameraBusy = camera.isBusy,
               actionsEnabled = actionsEnabled,
               onIntent = viewModel::onIntent,
               onSelectPhoto = gallery.selectFromGallery,
               onTakePhoto = camera.takePhoto,
               showCars = showCars,
               onDismissCars = { showCars = false },
               onCarClick = { carId ->
                  showCars = false
                  onNavigateToCar(carId)
               },
               modifier = contentModifier,
            )
         }
      }
   }
}

/*
 * Didaktik
 * Der Adapter steht zwischen ViewModel und Screen. Er sammelt den UiState und
 * gibt ihn an den PersonScreen weiter. Eingaben gehen als Intents zurück an das
 * ViewModel. So bleibt der Datenfluss in beide Richtungen sichtbar.
 *
 * Einmalige Ereignisse meldet das ViewModel als Effects, zum Beispiel Saved
 * oder Cancelled. Der Adapter navigiert nicht selbst. Er ruft nur die Callbacks
 * von AppNavigation auf.
 *
 * Jeder Screen besitzt sein eigenes Scaffold. Deshalb liegen TopAppBar und
 * SnackbarHost hier und nicht in AppNavigation. Während einer Animation sind
 * zwei Entries sichtbar. Nur der aktive Entry zeigt dann Meldungen.
 *
 * Der Adapter bündelt außerdem die Technik, die Android vorgibt. Galerie und
 * Kamera sind eigene Activities. Ihre Ergebnisse kommen später über einen
 * Callback an. Der Adapter macht daraus Intents. Das ViewModel braucht
 * deshalb keine Kenntnis von Activities.
 *
 * Lernziele
 * - Sie können die Aufgaben von ViewModel, Adapter und Screen unterscheiden.
 * - Sie können begründen, warum der Adapter nicht selbst navigiert.
 * - Sie können Ergebnisse von Galerie und Kamera als Intents weitergeben.
 */
