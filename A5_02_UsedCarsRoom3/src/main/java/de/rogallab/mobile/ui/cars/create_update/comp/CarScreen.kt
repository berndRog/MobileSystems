package de.rogallab.mobile.ui.cars.create_update.comp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Euro
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.common.toImageModel
import de.rogallab.mobile.shared.ui.components.InputValueString
import de.rogallab.mobile.shared.ui.images.ImageSelectionButtons
import de.rogallab.mobile.ui.cars.create_update.CarEditorMode
import de.rogallab.mobile.ui.cars.create_update.CarIntent
import de.rogallab.mobile.ui.cars.create_update.CarLoadFailure
import de.rogallab.mobile.ui.cars.create_update.CarUiState
import de.rogallab.mobile.ui.cars.create_update.CarValidator
import de.rogallab.mobile.ui.cars.create_update.MAX_CAR_IMAGE_COUNT
import de.rogallab.mobile.ui.common.PersonSelectionField
import org.koin.compose.koinInject

@Composable
fun CarScreen(
   state: CarUiState,                      // State ↓ (Formular, Modus)
   isActiveDestination: Boolean,           // nur aktiver Entry reagiert (Animation zeigt zwei)
   cameraBusy: Boolean,                    // Kamera läuft extern: nur der Adapter weiß es
   actionsEnabled: Boolean,                // Sperre an einer Stelle: TopAppBar = Screen
   onIntent: (CarIntent) -> Unit,          // Event ↑ (jede Aktion als Intent)
   onSelectPhoto: () -> Unit,              // Event ↑ (Launcher im Adapter: bleiben registriert)
   onTakePhoto: () -> Unit,                // Event ↑
   modifier: Modifier = Modifier,
   validator: CarValidator = koinInject(), // Anzeige; ViewModel prüft vor Save erneut
) {
   val nComp = remember { mutableIntStateOf(1) } // zählt Recompositions (Logcat)
   SideEffect { Alog.c("<-CarScreen", "Composition #${nComp.intValue++}") }

   val form = state.form
   val focusManager = LocalFocusManager.current

   // neue ID: Fokus weg, Tastatur zu (Fokus ist UI-State, nicht im ViewModel)
   LaunchedEffect(form.id) { focusManager.clearFocus() }

   // Box statt Column: Overlay beim Speichern
   Box(modifier = modifier) {
      // nur der Modus entscheidet: keine widersprüchlichen Flags
      when (val mode = state.mode) {
         // kein leeres Formular vor dem Laden
         CarEditorMode.Loading -> CircularProgressIndicator(
            modifier = Modifier.align(Alignment.TopCenter).size(64.dp),
         )
         // Meldung statt Formular; Fehler steckt im Modus
         is CarEditorMode.LoadFailed -> {
            Column(
               modifier = Modifier.align(Alignment.Center).padding(24.dp),
               horizontalAlignment = Alignment.CenterHorizontally,
            ) {
               Text(
                  text = mode.failure.message,
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(bottom = 16.dp),
               )
               // NotFound: Retry hilft nicht, Button führt zurück
               val retry = mode.failure is CarLoadFailure.Failed
               Button(
                  enabled = isActiveDestination,
                  onClick = { onIntent(if (retry) CarIntent.RetryLoad else CarIntent.Cancel) },
               ) {
                  Text(stringResource(if (retry) R.string.action_retry else R.string.action_back))
               }
            }
         }
         // Ready, ImportingImage, Saving: Formular bleibt sichtbar
         else -> {
            // neue ID: Felder vergessen alte Meldungen (rememberSaveable)
            key(form.id) {
               Column(
                  // scrollbar: mit Tastatur und Bild passt nicht alles auf den Screen
                  modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
                     .verticalScroll(rememberScrollState()),
               ) {
                  // Balken statt Overlay: Tippen geht weiter, gesperrt sind nur Bild und Save
                  if (state.mode == CarEditorMode.ImportingImage || cameraBusy) {
                     LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                  }
                  // Eingabe als Intent, Wert im ViewModel; validate beim Verlassen des Felds
                  InputValueString(
                     value = form.manufacturer,
                     onValueChange = { onIntent(CarIntent.ManufacturerChange(it)) },
                     label = stringResource(R.string.manufacturer),
                     leadingIcon = Icons.Default.DirectionsCar,
                     validate = validator::validateManufacturer,
                     keyboardType = KeyboardType.Text,
                     imeAction = ImeAction.Next, // Next: weiter ohne Antippen
                  )
                  InputValueString(
                     value = form.model,
                     onValueChange = { onIntent(CarIntent.ModelChange(it)) },
                     label = stringResource(R.string.model),
                     leadingIcon = Icons.Default.DirectionsCar,
                     validate = validator::validateModel,
                     keyboardType = KeyboardType.Text,
                     imeAction = ImeAction.Next,
                  )
                  InputValueString(
                     value = form.priceInput,
                     onValueChange = { onIntent(CarIntent.PriceChange(it)) },
                     label = stringResource(R.string.price),
                     leadingIcon = Icons.Default.Euro,
                     validate = validator::validatePrice,
                     keyboardType = KeyboardType.Number,
                     imeAction = ImeAction.Done, // letztes Feld: Tastatur zu
                  )
                  val peopleLoadFailure = state.peopleLoadFailure
                  if (state.isPeopleLoading) {
                     CircularProgressIndicator()
                  } else if (peopleLoadFailure != null) {
                     Text(text = peopleLoadFailure)
                     Button(
                        onClick = { onIntent(CarIntent.RetryPeople) },
                        enabled = isActiveDestination,
                     ) {
                        Text(stringResource(R.string.action_retry))
                     }
                  } else {
                     PersonSelectionField(
                        people = state.people,
                        selectedPersonId = form.personId,
                        label = stringResource(R.string.seller),
                        allowNone = false,
                        onPersonSelected = { onIntent(CarIntent.SellerChange(it)) },
                        modifier = Modifier.padding(top = 4.dp),
                     )
                  }
                  // bei acht Bildern: Galerie und Kamera gesperrt
                  ImageSelectionButtons(
                     imagePath = null,
                     enabled = actionsEnabled && form.imagePaths.size < MAX_CAR_IMAGE_COUNT,
                     onSelectPhoto = onSelectPhoto,
                     onTakePhoto = onTakePhoto,
                     onRemovePhoto = {},
                     modifier = Modifier.padding(top = 8.dp),
                  )
                  Text(
                     text = stringResource(R.string.action_manage_car_images, form.imagePaths.size),
                     style = MaterialTheme.typography.bodyMedium,
                  )
                  Text(
                     text = stringResource(R.string.car_images_limit, MAX_CAR_IMAGE_COUNT),
                     style = MaterialTheme.typography.bodySmall,
                  )
                  if (form.imagePaths.isEmpty()) {
                     Text(
                        text = stringResource(R.string.car_images_empty),
                        style = MaterialTheme.typography.bodyMedium,
                     )
                  } else {
                     CarImagePreviewList(
                        imagePaths = form.imagePaths,
                        enabled = actionsEnabled,
                        onRemoveImage = { onIntent(CarIntent.RemoveImage(it)) },
                     )
                  }
                  Row(
                     modifier = Modifier.fillMaxWidth(),
                     horizontalArrangement = Arrangement.spacedBy(40.dp, Alignment.CenterHorizontally),
                  ) {
                     // Cancel auch beim Bildimport, nicht beim Speichern: Ergebnis wäre offen
                     OutlinedButton(
                        onClick = { onIntent(CarIntent.Cancel) },
                        enabled = isActiveDestination && state.mode != CarEditorMode.Saving,
                     ) {
                        Text(stringResource(R.string.action_cancel))
                     }
                     // nur Ready + Hersteller und Modell; die Prüfung macht das ViewModel
                     Button(
                        onClick = { onIntent(CarIntent.Save) },
                        enabled = actionsEnabled && form.manufacturer.isNotEmpty() && form.model.isNotEmpty(),
                     ) {
                        Text(stringResource(R.string.action_save))
                     }
                  }
               }
            }

            // Overlay sperrt alles auf einmal (statt enabled je Feld), halbtransparent
            if (state.mode == CarEditorMode.Saving) {
               Box(
                  modifier = Modifier.matchParentSize()
                     .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                     .clickable( // leeres clickable fängt Berührungen ab
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null, // keine Schaltfläche: kein Ripple
                        onClick = {},
                     ),
                  contentAlignment = Alignment.TopCenter,
               ) {
                  CircularProgressIndicator(modifier = Modifier.padding(top = 24.dp).size(64.dp))
               }
            }
         }
      }
   }
}

@Composable
private fun CarImagePreviewList(
   imagePaths: List<String>,
   enabled: Boolean,
   onRemoveImage: (String) -> Unit,
) {
   Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
   ) {
      imagePaths.forEachIndexed { imageIndex, imagePath ->
         Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
               modifier = Modifier.fillMaxWidth().height(220.dp),
               shape = RoundedCornerShape(12.dp),
            ) {
               AsyncImage(
                  model = imagePath.toImageModel(),
                  contentDescription = stringResource(
                     R.string.car_image_preview_numbered,
                     imageIndex + 1,
                  ),
                  contentScale = ContentScale.Fit,
               )
            }
            IconButton(
               enabled = enabled,
               modifier = Modifier.align(Alignment.TopEnd),
               onClick = { onRemoveImage(imagePath) },
            ) {
               Surface(
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
               ) {
                  Icon(
                     imageVector = Icons.Default.Close,
                     contentDescription = stringResource(R.string.action_remove_car_image),
                     modifier = Modifier.padding(6.dp),
                  )
               }
            }
         }
      }
   }
}
