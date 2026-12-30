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
import de.rogallab.mobile.shared.ui.images.GalleryPickerHandlerSingle
import de.rogallab.mobile.ui.people.create_update.EditorMode
import de.rogallab.mobile.ui.people.create_update.PersonEffect
import de.rogallab.mobile.ui.people.create_update.PersonIntent
import de.rogallab.mobile.ui.people.create_update.PersonViewModel
import org.koin.compose.koinInject
import de.rogallab.mobile.shared.R as SharedR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonAdapter(
   viewModel: PersonViewModel,
   // AppNavigation besitzt SnackbarHostState und Controller. Eine Meldung
   // übersteht so den Wechsel zwischen Liste und Editor.
   snackbarHostState: SnackbarHostState,
   // Während einer Animation sind zwei Entries zu sehen. Nur der aktive
   // Entry darf Eingaben auslösen und Meldungen zeigen.
   isActiveDestination: Boolean,
   // Der Adapter navigiert nicht selbst. AppNavigation schließt den Visit.
   onSaved: (String) -> Unit,
   onCancelled: () -> Unit,
   onError: (String) -> Unit,
   imageFileStorage: IImageFileStorage = koinInject(),
) {
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c("<-PersonAdapter", "Composition #${nComp.intValue++}") }

   val state by viewModel.stateFlow.collectAsStateWithLifecycle()
   val pickerError = stringResource(SharedR.string.error_image_save)

   // Der Handler ist nur beim Speichern aktiv und verwirft Back. Sonst würde
   // Back den Visit vor dem Ende des Write schließen. In allen anderen
   // Zuständen übernimmt NavDisplay die Geste und zeigt die Vorschau.
   NavigationBackHandler(
      state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
      isBackEnabled = isActiveDestination && state.mode == EditorMode.Saving,
      onBackCompleted = {},
   )
   // EffectHandler sammelt die Effects. Jeder Effect kommt genau einmal an.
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
         // Nach einem Ladefehler gibt es nichts zu speichern. Der Pfeil führt
         // dann nur zurück.
         val hasLoadFailed = state.mode is EditorMode.LoadFailed

         Scaffold(
            // imePadding: Die Tastatur verkleinert den Scaffold. Felder und
            // Buttons bleiben darüber sichtbar.
            modifier = Modifier.fillMaxSize().imePadding(),
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
               TopAppBar(
                  title = {
                     // Der Titel zeigt, ob der Editor anlegt oder ändert.
                     val title = if (state.isNew) R.string.person_create else R.string.person_update
                     Text(stringResource(title))
                  },
                  // Wie in vielen Android-Apps speichert der Pfeil und schließt
                  // den Editor. Ohne Speichern schließt ihn Cancel.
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
            // Nur der aktive Entry zeigt die Snackbar. Während einer Animation
            // stünde dieselbe Meldung sonst zweimal auf dem Bildschirm.
            snackbarHost = {
               if (isActiveDestination) {
                  val personId = state.form.id.takeUnless { state.isNew }
                  SnackbarHost(
                     hostState = snackbarHostState,
                     modifier = Modifier.testTag("personSnackbarHost:$personId"),
                  )
               }
            },
         ) { innerPadding ->
            // consumeWindowInsets verhindert, dass der Inhalt die Insets ein
            // zweites Mal einrechnet.
            val contentModifier = Modifier
               .fillMaxSize()
               .padding(innerPadding)
               .consumeWindowInsets(innerPadding)

            // Der Screen erhält Callbacks statt des ViewModels. So hängt er nur
            // von seinen Parametern ab.
            PersonScreen(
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
