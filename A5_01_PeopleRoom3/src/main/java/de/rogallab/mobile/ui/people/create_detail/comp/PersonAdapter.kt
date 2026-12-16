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
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.shared.ui.images.CameraPickerHandler
import de.rogallab.mobile.shared.ui.images.GalleryPickerHandlerSingle
import de.rogallab.mobile.ui.people.create_detail.EditorMode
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
   onError: (String) -> Unit,
   imageFileStorage: IImageFileStorage = koinInject(),
) {
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c("<-PersonAdapter", "Composition #${nComp.intValue++}") }

   val state by viewModel.stateFlow.collectAsStateWithLifecycle()
   val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
   val pickerError = stringResource(SharedR.string.error_image_save)

   // Der Handler fängt Back auch während eines Write ab.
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

   // Auch bei Loading bleibt der Launcher für gespeicherte Ergebnisse bereit.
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
                  val personId = state.form.id.takeUnless { state.isNew }
                  SnackbarHost(
                     hostState = snackbarHostState,
                     modifier = Modifier.testTag("personSnackbarHost:$personId"),
                  )
               }
            },
         ) { padding ->
            // Der Inhalt soll die Insets nicht erneut einrechnen.
            PersonScreen(
               state = state,
               isActiveDestination = isActiveDestination,
               cameraBusy = camera.isBusy,
               actionsEnabled = actionsEnabled,
               onIntent = viewModel::onIntent,
               onSelectPhoto = gallery.selectFromGallery,
               onTakePhoto = camera.takePhoto,
               modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
            )
         }
      }
   }
}
