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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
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
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.shared.ui.images.CameraPickerHandler
import de.rogallab.mobile.shared.ui.images.GalleryPickerHandlerSingle
import de.rogallab.mobile.ui.common.EditorMode
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.create_detail.PersonIntent
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import org.koin.compose.koinInject
import de.rogallab.mobile.shared.R as SharedR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonAdapter(
   viewModel: PersonViewModel,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   onSaved: (String) -> Unit,
   onCancelled: () -> Unit,
   onNavigateToCar: (String) -> Unit,
   onError: (String) -> Unit,
   imageFileStorage: IImageFileStorage = koinInject(),
) {
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c("<-PersonAdapter", "Composition #${nComp.intValue++}") }

   val state by viewModel.stateFlow.collectAsStateWithLifecycle()
   val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
   val pickerError = stringResource(SharedR.string.error_image_save)
   // Das BottomSheet ist reine Darstellung. Der Wert gehört deshalb nicht in
   // den UiState.
   var showCars by remember { mutableStateOf(false) }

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
         PersonEffect.ShowCars -> showCars = true
         is PersonEffect.ShowError -> onError(effect.message)
      }
   }

   // Die Picker liegen außerhalb des PersonScreen. So bleiben ihre Launcher
   // bei jedem Moduswechsel registriert.
   // Ein Ergebnis während Loading verwirft das ViewModel.
   GalleryPickerHandlerSingle(
      onImageSelected = { viewModel.onIntent(PersonIntent.GalleryImageSelected(it)) },
   ) { gallery ->
      CameraPickerHandler(
         imageFileStorage = imageFileStorage,
         onPhotoStored = { viewModel.onIntent(PersonIntent.CameraImageTaken(it)) },
         onError = { viewModel.onIntent(PersonIntent.ImageFailed(pickerError)) },
      ) { camera ->
         val actionsEnabled = isActiveDestination && state.mode == EditorMode.Ready &&
            !camera.isBusy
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
                  SnackbarHost(
                     hostState = snackbarHostState,
                     modifier = Modifier.testTag("snackbarHost"),
                  )
               }
            },
         ) { padding ->
            // consumeWindowInsets verhindert, dass der Inhalt die Insets ein
            // zweites Mal einrechnet.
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
               modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
            )
         }
      }
   }
}

/*
 * Didaktik
 * Der Adapter steht zwischen ViewModel und Screen. Er sammelt den UiState und
 * gibt ihn an den PersonScreen weiter. Eingaben gehen als Intents zurück an
 * das ViewModel. So bleibt der Datenfluss in beide Richtungen sichtbar.
 *
 * Der Adapter bündelt außerdem die Technik, die Android vorgibt. Galerie und
 * Kamera sind eigene Activities. Ihre Ergebnisse kommen später über einen
 * Callback an. Der Adapter macht daraus Intents. Das ViewModel braucht
 * deshalb keine Kenntnis von Activities.
 *
 * Einmalige Ereignisse meldet das ViewModel als Effects, zum Beispiel Saved
 * oder Cancelled. Der Adapter navigiert nicht selbst. Er ruft nur die
 * Callbacks von AppNavigation auf.
 *
 * Jeder Screen besitzt sein eigenes Scaffold. Deshalb liegen TopAppBar und
 * SnackbarHost hier und nicht in AppNavigation. Während einer Animation sind
 * zwei Entries sichtbar. Nur der aktive Entry zeigt dann Meldungen.
 *
 * Lernziele
 * - Sie können die Aufgaben von ViewModel, Adapter und Screen unterscheiden.
 * - Sie können Ergebnisse von Galerie und Kamera als Intents weitergeben.
 * - Sie können begründen, warum der Adapter nicht selbst navigiert.
 */
