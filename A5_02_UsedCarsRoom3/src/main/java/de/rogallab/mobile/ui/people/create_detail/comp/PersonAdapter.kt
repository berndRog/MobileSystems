package de.rogallab.mobile.ui.people.create_detail.comp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.R as SharedR
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.shared.ui.images.CameraPickerHandler
import de.rogallab.mobile.shared.ui.images.GalleryPickerHandlerSingle
import de.rogallab.mobile.ui.people.create_detail.BackReason
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.create_detail.PersonIntent
import de.rogallab.mobile.ui.people.create_detail.PersonLoadFailure
import de.rogallab.mobile.ui.people.create_detail.PersonUiState
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonAdapter(
   viewModel: PersonViewModel,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onNavigateBack: (BackReason) -> Unit,
   onNavigateToCar: (String) -> Unit,
   imageFileStorage: IImageFileStorage = koinInject(),
   modifier: Modifier = Modifier,
) {
   val tag = "<-PersonAdapter"
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   val personUiState: PersonUiState
      by viewModel.stateFlow.collectAsStateWithLifecycle()

   val person = personUiState.form
   val loadFailure = personUiState.loadFailure
   var showCars by remember { mutableStateOf(false) }

   EffectHandler(viewModel.effects) { personEffect ->
      when (personEffect) {
         is PersonEffect.ShowMessage -> onMessage(personEffect.message)
         is PersonEffect.ShowError -> onError(personEffect.message)
         PersonEffect.ShowCars -> showCars = true
         is PersonEffect.NavigateBack -> onNavigateBack(personEffect.reason)
      }
   }

   val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
   val imageSaveError = stringResource(SharedR.string.error_image_save)

   // Keep picker callbacks alive while Save or image processing hides the form.
   GalleryPickerHandlerSingle(
      onImageSelected = { viewModel.onIntent(PersonIntent.GalleryImageSelected(it)) },
   ) { galleryActions ->
      CameraPickerHandler(
         imageFileStorage = imageFileStorage,
         onPhotoStored = { viewModel.onIntent(PersonIntent.CameraImageTaken(it)) },
         onError = { viewModel.onIntent(PersonIntent.ImageFailed(imageSaveError)) },
      ) { cameraActions ->
         val imageBusy = personUiState.isEditingImages || cameraActions.isBusy

         // Consume Back while busy so NavDisplay cannot bypass cleanup.
         NavigationBackHandler(
            state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
            isBackEnabled = lifecycleState.isAtLeast(Lifecycle.State.RESUMED),
            onBackCompleted = {
               if (!imageBusy) viewModel.onIntent(PersonIntent.Cancel)
            },
         )

         // AppNavigation owns system insets and the bottom navigation bar.
         Column(
            modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
         ) {
            TopAppBar(
               windowInsets = WindowInsets(0),
               navigationIcon = {
                  IconButton(
                     enabled = !personUiState.isSaving && !personUiState.isLoading && !imageBusy,
                     onClick = {
                        viewModel.onIntent(if (loadFailure == null) PersonIntent.Save else PersonIntent.Cancel)
                     },
                  ) {
                     Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(
                           if (loadFailure == null) R.string.action_save else R.string.action_back
                        ),
                     )
                  }
               },
               title = {
                  Text(
                     text = if (personUiState.isNew)
                        stringResource(R.string.person_create)
                     else
                        stringResource(R.string.person_detail),
                  )
               },
            )
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
               if (personUiState.isLoading || personUiState.isSaving) {
                  CircularProgressIndicator(modifier = Modifier.align(Alignment.TopCenter).size(64.dp))
               }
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
               else {
                  PersonScreen(
                     isNew = personUiState.isNew,
                     isLoading = personUiState.isLoading,
                     isSaving = personUiState.isSaving,
                     isEditingImages = imageBusy,
                     firstName = person.firstName,
                     onFirstNameChange = {
                        viewModel.onIntent(PersonIntent.FirstNameChange(it))
                     },
                     lastName = person.lastName,
                     onLastNameChange = {
                        viewModel.onIntent(PersonIntent.LastNameChange(it))
                     },
                     email = person.email,
                     onEmailChange = {
                        viewModel.onIntent(PersonIntent.EmailChange(it))
                     },
                     phone = person.phone,
                     onPhoneChange = {
                        viewModel.onIntent(PersonIntent.PhoneChange(it))
                     },
                     imagePath = person.imagePath,
                     imageActionsEnabled = !imageBusy,
                     onSelectPhoto = galleryActions.selectFromGallery,
                     onTakePhoto = cameraActions.takePhoto,
                     onRemovePhoto = {
                        viewModel.onIntent(PersonIntent.RemoveImage(null))
                     },
                     cars = personUiState.cars,
                     isCarsLoading = personUiState.isCarsLoading,
                     carsLoadFailure = personUiState.carsLoadFailure,
                     onRetryCars = { viewModel.onIntent(PersonIntent.RetryCars) },
                     showCars = showCars,
                     onCarsRequested = {
                        viewModel.onIntent(PersonIntent.CarsRequested)
                     },
                     onDismissCars = {
                        showCars = false
                     },
                     onCarClick = { carId ->
                        showCars = false
                        onNavigateToCar(carId)
                     },
                     onSave = { viewModel.onIntent(PersonIntent.Save) },
                     onCancel = { viewModel.onIntent(PersonIntent.Cancel) },
                     modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .imePadding().verticalScroll(rememberScrollState()),
                  )
               }
            }
         }
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation besitzt das einzige Scaffold, BottomNavigation und SnackbarHost.
 * Der Adapter verbindet ViewModel, Effects und Benutzeraktionen mit dem Screen.
 * TopAppBar und Lade- und Speicheranzeige liegen in Column und gewichteter Content-Box.
 * System-Inset-Padding wird nur im Navigations-Scaffold angewendet und konsumiert.
 * imePadding begrenzt den Formular-Viewport vor dem vertikalen Scrollen.
 * Back-Guards und gegebenenfalls Picker bleiben unabhängig vom Content komponiert.
 * Zusätzliche Navigationsbereiche benötigen keine eigenen Scaffolds.
 */
