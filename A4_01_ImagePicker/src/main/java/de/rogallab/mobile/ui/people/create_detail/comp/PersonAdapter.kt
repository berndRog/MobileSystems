package de.rogallab.mobile.ui.people.create_detail.comp

import androidx.compose.runtime.collectAsState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.shared.ui.images.CameraPickerHandler
import de.rogallab.mobile.shared.ui.images.GalleryPickerHandlerSingle
import de.rogallab.mobile.ui.people.create_detail.BackReason
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.create_detail.PersonIntent
import de.rogallab.mobile.ui.people.create_detail.PersonLoadFailure
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import org.koin.compose.koinInject
import de.rogallab.mobile.shared.R as SharedR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonAdapter(
   viewModel: PersonViewModel,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onNavigateBack: (BackReason) -> Unit,
   imageFileStorage: IImageFileStorage = koinInject(),
   modifier: Modifier = Modifier,
) {
   val tag = "<-PersonAdapter"
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // PersonUiState beobachten
   val personUiState by viewModel.stateFlow.collectAsStateWithLifecycle()

   // Personendaten
   val person = personUiState.person
   val loadFailure = personUiState.loadFailure

   // Einmalige Effects getrennt vom persistenten UI-State behandeln.
   EffectHandler(viewModel.effects) { personEffect ->
      when (personEffect) {
         is PersonEffect.ShowMessage -> onMessage(personEffect.message)
         is PersonEffect.ShowError -> onError(personEffect.message)
         is PersonEffect.NavigateBack -> onNavigateBack(personEffect.reason)
      }
   }

   // Den Text für Bildfehler in der UI-Schicht auflösen, wenn der Fehler
   // direkt aus der Android-Kamerainteraktion stammt.
   val imageSaveError =
      stringResource(SharedR.string.error_image_save)

   val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()

   // Result-Handler auch während Laden und Speichern komponiert lassen.
   GalleryPickerHandlerSingle(
      onImageSelected = { viewModel.onIntent(PersonIntent.GalleryImageSelected(it)) },
   ) { galleryActions ->
      CameraPickerHandler(
         imageFileStorage = imageFileStorage,
         onPhotoStored = { viewModel.onIntent(PersonIntent.CameraImageTaken(it)) },
         onError = { viewModel.onIntent(PersonIntent.ImageFailed(imageSaveError)) },
      ) { cameraActions ->
         val imageBusy = personUiState.isEditingImages || cameraActions.isBusy
         // Back abfangen, bis die aktuelle Operation sicher abgeschlossen ist.
         NavigationBackHandler(
            state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
            isBackEnabled = lifecycleState.isAtLeast(Lifecycle.State.RESUMED),
            onBackCompleted = {
               if (!imageBusy) viewModel.onIntent(PersonIntent.Cancel)
            },
         )

         Scaffold(
            modifier = modifier.fillMaxSize().imePadding(),
            topBar = {
               TopAppBar(
                  navigationIcon = {
                     IconButton(
                        enabled = !personUiState.isSaving && !personUiState.isLoading && !imageBusy,
                        onClick = {
                           viewModel.onIntent(if (loadFailure == null) PersonIntent.Save else PersonIntent.Cancel)
                        }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                           contentDescription = stringResource(if (loadFailure == null) R.string.action_save else R.string.action_back))
                     }
                  },
                  title = {
                     Text(text = stringResource(if (personUiState.isNew) R.string.person_create
                     else R.string.person_detail))
                  },
               )
            },
            snackbarHost = {
               if (isActiveDestination) {
                  SnackbarHost(snackbarHostState, modifier = Modifier.testTag("personSnackbarHost:${viewModel.personId}"))
               }
            },
         ) { innerPadding ->
            // Initialen Ladezustand anzeigen, bevor das Formular verfügbar ist.
            if (personUiState.isLoading) {
               Box(
                  modifier = Modifier
                     .fillMaxSize()
                     .padding(innerPadding).consumeWindowInsets(innerPadding),
                  contentAlignment = Alignment.TopCenter,
               ) {
                  CircularProgressIndicator(modifier = Modifier.size(64.dp))
               }
            }
            // Screen für Ladefehler
            else if (loadFailure != null) {
               Column(
                  modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding).padding(24.dp),
                  verticalArrangement = Arrangement.Center,
                  horizontalAlignment = Alignment.CenterHorizontally,
               ) {
                  Text(
                     text = loadFailure.message,
                     style = MaterialTheme.typography.bodyLarge,
                     fontWeight = FontWeight.Bold,
                     modifier = Modifier.padding(bottom = 16.dp),
                  )
                  Button(enabled = !imageBusy, onClick = {
                     viewModel.onIntent(
                        if (loadFailure is PersonLoadFailure.NotFound) PersonIntent.Cancel
                        else PersonIntent.RetryLoad
                     )
                  }) {
                     Text(text = stringResource(
                        if (loadFailure is PersonLoadFailure.NotFound) R.string.action_back
                        else R.string.action_retry
                     ))
                  }
               }
            }
            // Personenformular anzeigen
            else {
               Box(
                  modifier = Modifier
                     .fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding),
               ) {

                  // Aktuellen UI-State und alle Benutzeraktionen mit PersonScreen verbinden.
                  PersonScreen(
                     isNew = personUiState.isNew,
                     isLoading = personUiState.isLoading,
                     isSaving = personUiState.isSaving,
                     isEditingImages = imageBusy,
                     firstName = person.firstName,
                     onFirstNameChange = { viewModel.onIntent(PersonIntent.FirstNameChange(it)) },
                     lastName = person.lastName,
                     onLastNameChange = { viewModel.onIntent(PersonIntent.LastNameChange(it)) },
                     email = person.email,
                     onEmailChange = { viewModel.onIntent(PersonIntent.EmailChange(it)) },
                     phone = person.phone,
                     onPhoneChange = { viewModel.onIntent(PersonIntent.PhoneChange(it)) },

                     // Der aktuelle Bildpfad wird zur Anzeige an den Screen übergeben.
                     imagePath = person.imagePath,
                     // Bildaktionen während der Vorbereitung einer Kameradatei deaktivieren.
                     imageActionsEnabled = !personUiState.isSaving && !imageBusy,
                     // Die Galerie wird an ihren Activity-Result-Handler delegiert.
                     onSelectPhoto = galleryActions.selectFromGallery,
                     // Die Kamera wird an ihren Activity-Result-Handler delegiert.
                     onTakePhoto = cameraActions.takePhoto,
                     // Beim Entfernen eines Bilds kann eine physische Datei gelöscht werden.
                     onRemovePhoto = { viewModel.onIntent(PersonIntent.RemoveImage(null)) },

                     // Save-/Cancel-Aktionen bleiben ViewModel-Intents.
                     onSave = { viewModel.onIntent(PersonIntent.Save) },
                     onCancel = { viewModel.onIntent(PersonIntent.Cancel) },

                     modifier = Modifier
                        .fillMaxSize().padding(horizontal = 16.dp)
                        .verticalScroll(rememberScrollState())
                  )

                  if (personUiState.isSaving) {
                     Box(
                        modifier = Modifier
                           .matchParentSize()
                           .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                           .clickable(
                              interactionSource = remember { MutableInteractionSource() },
                              indication = null,
                              onClick = {},
                           ),
                        contentAlignment = Alignment.TopCenter,
                     ) {
                        CircularProgressIndicator(
                           modifier = Modifier.padding(top = 24.dp).size(64.dp),
                        )
                     }
                  }
               }
            }
         }
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * Der Adapter besitzt Screen-Scaffold, TopAppBar und aktiven SnackbarHost.
 * AppNavigation behält gemeinsamen State, Controller und dessen CoroutineScope.
 * imePadding begrenzt das gesamte Scaffold: Formular und Snackbar bleiben
 * oberhalb der Tastatur. innerPadding wird einmal angewendet und konsumiert.
 * Die Box im Formularzweig ist für SavingOverlay und Interaktionssperre nötig;
 * Loading verwendet eine Box zur Ausrichtung. Reine Padding-Wrapper entfallen.
 * Gallery- und Camera-Handler bleiben außerhalb aller Content-Zweige komponiert.
 * Bildsession, Save/Cancel und Datenversorgung werden nicht verändert.
 */
