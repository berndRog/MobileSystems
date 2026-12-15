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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.consumeWindowInsets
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

/**
 * Verbindet Editorzustand, Effects und Activity Result Picker mit dem
 * PersonViewModel. Host-Callbacks melden Navigation und Snackbar-Anforderungen.
 * Das Scaffold berücksichtigt Systemleisten und IME.
 */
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

   // Der Adapter sammelt den UiState entsprechend seinem Lifecycle.
   // Die Operationen des ViewModels haben ihre eigene Lebensdauer.
   val personUiState by viewModel.stateFlow.collectAsStateWithLifecycle()

   // Das Formular zeigt die Rohwerte des Editors.
   val person = personUiState.form
   val loadFailure = personUiState.loadFailure
   val isClosing = personUiState.isClosing

   // EffectHandler sammelt Effects während der Composition.
   // Die Host-Callbacks melden Navigation oder fordern eine Snackbar an.
   // Der lokale SnackbarHost zeigt den gemeinsamen Zustand an.
   EffectHandler(viewModel.effects) { personEffect ->
      when (personEffect) {
         is PersonEffect.ShowMessage -> onMessage(personEffect.message)
         is PersonEffect.ShowError -> onError(personEffect.message)
         is PersonEffect.NavigateBack -> onNavigateBack(personEffect.reason)
      }
   }

   // Der Adapter löst Fehlertexte für diejenigen Kameraoperationen auf,
   // die direkt in der Android-Kamerainteraktion fehlschlagen.
   val imageSaveError =
      stringResource(SharedR.string.error_image_save)

   val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()

   // Die Activity Result Handler bleiben auch während Laden,
   // Fehleranzeige, Speichern und Closing komponiert, damit ausstehende
   // Ergebnisse ankommen können.
   GalleryPickerHandlerSingle(
      onImageSelected = { viewModel.onIntent(PersonIntent.GalleryImageSelected(it)) },
   ) { galleryActions ->
      CameraPickerHandler(
         imageFileStorage = imageFileStorage,
         onPhotoStored = { viewModel.onIntent(PersonIntent.CameraImageTaken(it)) },
         onError = { viewModel.onIntent(PersonIntent.ImageFailed(imageSaveError)) },
      ) { cameraActions ->
         // Der Busy-Zustand umfasst Dateivorbereitung und Bildbearbeitung.
         val imageBusy = personUiState.isEditingImages || cameraActions.isBusy
         // System Back sendet Cancel. Der Toolbar-Pfeil sendet
         // bei nutzbarem Formular Save.
         // Der Handler bleibt während Closing aktiv, damit NavDisplay den
         // Editor nicht vor dem Abschluss von Discard schließen kann.
         NavigationBackHandler(
            state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
            isBackEnabled = lifecycleState.isAtLeast(Lifecycle.State.RESUMED),
            onBackCompleted = {
               if (!imageBusy) viewModel.onIntent(PersonIntent.Cancel)
            },
         )

         Scaffold(
            modifier = modifier.fillMaxSize().imePadding(),
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
               TopAppBar(
                  navigationIcon = {
                     IconButton(
                        enabled = !isClosing && !personUiState.isSaving &&
                           !personUiState.isLoading && !imageBusy,
                        // Bei nutzbarem Formular fordert
                        // der Toolbar-Pfeil Save an.
                        // Bei Ladefehler kann der Editor stattdessen
                        // über Cancel verlassen werden.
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
                  SnackbarHost(hostState = snackbarHostState, modifier = Modifier.testTag("personSnackbarHost:${viewModel.personId}"))
               }
            },
         ) { innerPadding ->
            Box(
               modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding),
            ) {
               // Während des initialen Ladens erscheint
               // die Fortschrittsanzeige.
               if (personUiState.isLoading) {
                  CircularProgressIndicator(
                     modifier = Modifier.align(Alignment.TopCenter).size(64.dp),
                  )
               }
               // Ein Ladefehler ersetzt das Formular.
               // NotFound bietet das Verlassen an.
               // Failed ermöglicht Retry mit derselben ID und zeigt den Fehler
               // dauerhaft im UiState.
               else if (loadFailure != null) {
                  Column(
                     modifier = Modifier.fillMaxSize().padding(24.dp),
                     verticalArrangement = Arrangement.Center,
                     horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                     Text(
                        text = loadFailure.message,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 16.dp),
                     )
                     Button(enabled = !isClosing && !imageBusy, onClick = {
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
               // Das Formular bleibt auch während Closing sichtbar.
               else {
                  // Der Adapter übergibt die Werte und übersetzt
                  // Formulareingaben in Intents.
                  PersonScreen(
                     isNew = personUiState.isNew,
                     isLoading = personUiState.isLoading,
                     isSaving = personUiState.isSaving,
                     isEditingImages = imageBusy,
                     isClosing = isClosing,
                     firstName = person.firstName,
                     onFirstNameChange = { viewModel.onIntent(PersonIntent.FirstNameChange(it)) },
                     lastName = person.lastName,
                     onLastNameChange = { viewModel.onIntent(PersonIntent.LastNameChange(it)) },
                     email = person.email,
                     onEmailChange = { viewModel.onIntent(PersonIntent.EmailChange(it)) },
                     phone = person.phone,
                     onPhoneChange = { viewModel.onIntent(PersonIntent.PhoneChange(it)) },
                     // Die UI zeigt die aktuelle Bildauswahl.
                     // Die Editor-Session verwaltet die Dateien.
                     imagePath = person.imagePath,
                     // Die deaktivierten Buttons ergänzen
                     // die Guards des ViewModels.
                     imageActionsEnabled = !personUiState.isSaving && !imageBusy,
                     // Der Activity Result Handler öffnet den Galerie-Picker.
                     onSelectPhoto = galleryActions.selectFromGallery,
                     // Der Activity Result Handler startet die Kameraaufnahme.
                     onTakePhoto = cameraActions.takePhoto,
                     // Das Delegate verarbeitet die Abwahl eines Bildes
                     // über das ViewModel.
                     // Neu hinzugekommene Dateien können sofort bereinigt
                     // werden. Originale bleiben bis zum Commit erhalten.
                     onRemovePhoto = { viewModel.onIntent(PersonIntent.RemoveImage(null)) },
                     // Save und Cancel werden als Intents an
                     // das ViewModel gemeldet.
                     onSave = { viewModel.onIntent(PersonIntent.Save) },
                     onCancel = { viewModel.onIntent(PersonIntent.Cancel) },
                     modifier = Modifier
                        .fillMaxSize().padding(horizontal = 16.dp)
                        .verticalScroll(rememberScrollState())
                  )
                  // Die Fortschrittsanzeige blockiert Eingaben in das Formular.
                  // Die Picker-Handler außerhalb dieses Inhalts
                  // bleiben komponiert.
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
 * AppNavigation besitzt SnackbarHostState, Controller und dessen
 * CoroutineScope. Der Adapter besitzt das Screen-Scaffold mit TopAppBar
 * und SnackbarHost. Nur der aktive Navigationseintrag komponiert einen Host
 * für den gemeinsamen Zustand. Material 3 koordiniert Systemleisten
 * und den an die Tastatur angepassten Scaffold-Bereich. innerPadding wird
 * einmal angewendet und konsumiert; manuelle Abstandsformeln entfallen.
 * imePadding liegt am Scaffold. Das Formular scrollt innerhalb seines
 * Content-Bereichs. SavingOverlay und Interaktionssperre bleiben erhalten.
 * Gallery- und Camera-Handler bleiben auch bei Loading, LoadFailure und Saving
 * außerhalb der Content-Zweige komponiert.

 * Effects übergeben Meldungen und Navigation an Host-Callbacks.
 * Der Screen rendert Zustand und meldet Aktionen zurück,
 * ohne Snackbar- oder Navigationsverwaltung. Ein Scaffold
 * ist ein Layout-Container und keine Architekturgrenze.
 */
