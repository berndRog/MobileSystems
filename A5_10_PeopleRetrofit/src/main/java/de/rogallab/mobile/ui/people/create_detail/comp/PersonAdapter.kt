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
 * Verbindet Editor-State, fachliche Effects und Activity-Result-Picker mit PersonViewModel.
 * Host-Callbacks reihen Meldungen ein oder navigieren; dieses Scaffold verwaltet System-Insets und IME.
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

   // Darstellungs-State bei aktivem Lifecycle sammeln. Diese Collection steuert nicht
   // jede Coroutine oder Operation des ViewModel.
   val personUiState by viewModel.stateFlow.collectAsStateWithLifecycle()

   // Das bearbeitbare Formular enthält Rohwerte, unabhängig von der persistierten Person.
   val person = personUiState.form
   val loadFailure = personUiState.loadFailure

   // EffectHandler sammelt während der Komposition über LaunchedEffect, getrennt von
   // Lifecycle-gerechte State-Collection. Host-Callbacks navigieren oder reihen Meldungen ein;
   // dem Scaffold dieses Adapters, das den gemeinsamen Snackbar-State darstellt.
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

   // Activity-Result-Handler komponiert lassen, auch wenn Laden, Fehler oder Save
   // den sichtbaren Inhalt ändern. Ausstehende Picker-Ergebnisse erreichen weiterhin das ViewModel.
   GalleryPickerHandlerSingle(
      onImageSelected = { viewModel.onIntent(PersonIntent.GalleryImageSelected(it)) },
   ) { galleryActions ->
      CameraPickerHandler(
         imageFileStorage = imageFileStorage,
         onPhotoStored = { viewModel.onIntent(PersonIntent.CameraImageTaken(it)) },
         onError = { viewModel.onIntent(PersonIntent.ImageFailed(imageSaveError)) },
      ) { cameraActions ->
         // Sowohl Kameradatei-Vorbereitung als auch Delegate-Arbeit in UI-Guards berücksichtigen.
         val imageBusy = personUiState.isEditingImages || cameraActions.isBusy
         // System Back fordert Cancel an, anders als die Save-Aktion des Toolbar-Pfeils.
         // Back bei laufender Bildverarbeitung lokal konsumieren; das ViewModel erzwingt seine übrigen Closing-Guards.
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
                        enabled = !personUiState.isSaving && !personUiState.isLoading && !imageBusy,
                        // Bei nutzbarem Formular fordert der Toolbar-Pfeil Save an; ein Lade-
                        // Ein Fehler bietet stattdessen Cancel. Keine dieser Aktionen poppt hier den Backstack.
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
               // Initialen Ladezustand anzeigen, bevor das Formular verfügbar ist.
               if (personUiState.isLoading) {
                  CircularProgressIndicator(
                     modifier = Modifier.align(Alignment.TopCenter).size(64.dp),
                  )
               }
               // Dauerhafte Ladefehler ersetzen das Formular: NotFound bietet das Verlassen,
               // während Failed Retry für dieselbe ID ohne weitere Fehler-Snackbar anbietet.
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
               // Aktuelle Werte weitergeben und Callbacks in typisierte Intents übersetzen.
               else {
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
                     // Nur die aktuelle Auswahl anzeigen; ihre Dateilebensdauer verwaltet die Session.
                     imagePath = person.imagePath,
                     // UI-Sperren ergänzen ViewModel-Guards, statt sie zu ersetzen.
                     imageActionsEnabled = !personUiState.isSaving && !imageBusy,
                     // Die Galerie wird an ihren Activity-Result-Handler delegiert.
                     onSelectPhoto = galleryActions.selectFromGallery,
                     // Die Kamera wird an ihren Activity-Result-Handler delegiert.
                     onTakePhoto = cameraActions.takePhoto,
                     // Entfernen über ViewModel und Delegate anfordern. Die Session kann
                     // nicht mehr benötigte lokale Dateien jetzt; die Session von A5_10 schließt Server-URLs von lokaler Löschung aus.
                     onRemovePhoto = { viewModel.onIntent(PersonIntent.RemoveImage(null)) },
                     // Save-/Cancel-Aktionen bleiben ViewModel-Intents.
                     onSave = { viewModel.onIntent(PersonIntent.Save) },
                     onCancel = { viewModel.onIntent(PersonIntent.Cancel) },
                     modifier = Modifier
                        .fillMaxSize().padding(horizontal = 16.dp)
                        .verticalScroll(rememberScrollState())
                  )
                  // Formularinteraktion während der Fortschrittsanzeige konsumieren; Picker-Handler
                  // außerhalb dieses Inhaltszweigs bleiben komponiert.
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
 * AppNavigation besitzt SnackbarHostState, Controller und dessen CoroutineScope.
 * Der Adapter besitzt das Screen-Scaffold mit TopAppBar und SnackbarHost.
 * Nur der aktive Navigationseintrag komponiert einen Host für den gemeinsamen Zustand.
 * Material 3 koordiniert Systemleisten und den an die Tastatur angepassten Scaffold-Bereich.
 * innerPadding wird einmal angewendet und konsumiert; manuelle Abstandsformeln entfallen.
 * imePadding liegt am Scaffold. Das Formular scrollt innerhalb seines Content-Bereichs.
 * SavingOverlay und Interaktionssperre bleiben erhalten. Gallery- und Camera-Handler
 * bleiben auch bei Loading, LoadFailure und Saving außerhalb der Content-Zweige komponiert.

 * Effects übergeben Meldungen und Navigation an Host-Callbacks. Der Screen rendert
 * Zustand und meldet Aktionen zurück, ohne Snackbar- oder Navigationsverwaltung.
 * Ein Scaffold ist ein Layout-Container und keine Architekturgrenze.
 */
