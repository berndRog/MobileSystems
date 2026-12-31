package de.rogallab.mobile.ui.cars.create_update.comp

import android.net.Uri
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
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
import de.rogallab.mobile.shared.ui.images.GalleryPickerActions
import de.rogallab.mobile.shared.ui.images.GalleryPickerHandlerMultiple
import de.rogallab.mobile.shared.ui.images.GalleryPickerHandlerSingle
import de.rogallab.mobile.ui.cars.create_update.CarEditorMode
import de.rogallab.mobile.ui.cars.create_update.CarEffect
import de.rogallab.mobile.ui.cars.create_update.CarIntent
import de.rogallab.mobile.ui.cars.create_update.CarViewModel
import de.rogallab.mobile.ui.cars.create_update.MAX_CAR_IMAGE_COUNT
import org.koin.compose.koinInject
import de.rogallab.mobile.shared.R as SharedR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarAdapter(
   viewModel: CarViewModel,
   snackbarHostState: SnackbarHostState, // State ↓ (Host und Controller gehören der Activity)
   isActiveDestination: Boolean,         // nur aktiver Entry: Eingaben und Meldungen
   onSaved: (String) -> Unit,            // Event ↑ (AppNavigation schließt den Visit)
   onCancelled: () -> Unit,              // Event ↑ (ohne Meldung)
   onError: (String) -> Unit,            // Event ↑ (Fehler an die Snackbar)
   imageFileStorage: IImageFileStorage = koinInject(),
) {
   val nComp = remember { mutableIntStateOf(1) } // zählt Recompositions (Logcat)
   SideEffect { Alog.c("<-CarAdapter", "Composition #${nComp.intValue++}") }

   // sammelt nur, solange die App sichtbar ist
   val state by viewModel.stateFlow.collectAsStateWithLifecycle()
   val pickerError = stringResource(SharedR.string.error_image_save)

   // Back nur beim Speichern sperren: sonst schlösse Back vor Ende des Write
   NavigationBackHandler(
      state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
      isBackEnabled = isActiveDestination && state.mode == CarEditorMode.Saving,
      onBackCompleted = {},
   )
   // sammelt Effects: jeder kommt genau einmal an
   EffectHandler(viewModel.effects) { effect ->
      when (effect) {
         is CarEffect.Saved -> onSaved(effect.displayName)
         CarEffect.Cancelled -> onCancelled()
         is CarEffect.ShowError -> onError(effect.message)
      }
   }

   // Picker außerhalb des Screens: Launcher bleiben registriert
   CarGalleryPickerHandler(
      freeSlots = MAX_CAR_IMAGE_COUNT - state.form.imagePaths.size,
      onImagesSelected = { viewModel.onIntent(CarIntent.GalleryImagesSelected(it)) },
   ) { gallery ->
      CameraPickerHandler(
         imageFileStorage = imageFileStorage,
         onPhotoStored = { viewModel.onIntent(CarIntent.CameraImageTaken(it)) },
         onError = { viewModel.onIntent(CarIntent.ImageFailed(pickerError)) },
      ) { camera ->
         // Sperre an einer Stelle (auch bei laufender Kamera): TopAppBar = Screen
         val actionsEnabled = isActiveDestination && state.mode == CarEditorMode.Ready &&
            !camera.isBusy
         // nach Ladefehler: Pfeil führt nur zurück
         val hasLoadFailed = state.mode is CarEditorMode.LoadFailed

         Scaffold(
            modifier = Modifier.fillMaxSize().imePadding(), // Tastatur verkleinert den Scaffold
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
               TopAppBar(
                  title = {
                     // Titel: Anlegen (Create) oder Ändern (Update)
                     val title = if (state.isNew) R.string.car_create else R.string.car_update
                     Text(stringResource(title))
                  },
                  // Pfeil-Zurück speichert und schließt (wie viele Apps); Cancel ohne Speichern
                  navigationIcon = {
                     IconButton(
                        enabled = actionsEnabled || isActiveDestination && hasLoadFailed,
                        onClick = {
                           val intent = if (hasLoadFailed) CarIntent.Cancel else CarIntent.Save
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
                  val carId = state.form.id.takeUnless { state.isNew }
                  SnackbarHost(
                     hostState = snackbarHostState,
                     modifier = Modifier.testTag("carSnackbarHost:$carId"),
                  )
               }
            },
         ) { innerPadding ->
            val contentModifier = Modifier
               .fillMaxSize()
               .padding(innerPadding)
               .consumeWindowInsets(innerPadding) // Insets nicht doppelt rechnen

            CarScreen(
               state = state,
               isActiveDestination = isActiveDestination,
               cameraBusy = camera.isBusy,
               actionsEnabled = actionsEnabled,
               onIntent = viewModel::onIntent,
               onSelectPhoto = gallery.selectFromGallery,
               onTakePhoto = camera.takePhoto,
               modifier = contentModifier,
            )
         }
      }
   }
}

// beide Galerie-Picker liefern eine Liste von Bildern
@Composable
private fun CarGalleryPickerHandler(
   freeSlots: Int,
   onImagesSelected: (List<Uri>) -> Unit,
   content: @Composable (GalleryPickerActions) -> Unit,
) {
   GalleryPickerHandlerSingle(
      onImageSelected = { onImagesSelected(listOf(it)) },
   ) { singleGallery ->
      // Mehrfach-Picker braucht mindestens zwei freie Plätze
      GalleryPickerHandlerMultiple(
         maxSelectionCount = freeSlots.coerceAtLeast(2),
         onImagesSelected = onImagesSelected,
      ) { multipleGallery ->
         content(if (freeSlots >= 2) multipleGallery else singleGallery)
      }
   }
}

/*
 * Didaktik
 * Der Adapter verbindet CarViewModel, CarScreen und die Technik von Android.
 * Aus den Ergebnissen von Galerie und Kamera macht er Intents.
 *
 * Es gibt zwei Picker für die Galerie. Der Picker für mehrere Bilder verlangt
 * mindestens zwei freie Plätze. Ist nur noch einer frei, öffnet der Adapter den
 * Picker für ein einzelnes Bild. Beide senden denselben Intent.
 *
 * Lernziele
 * - Sie können Ergebnisse mehrerer Picker als einen Intent weitergeben.
 * - Sie können eine Grenze von Android in der UI berücksichtigen.
 */
