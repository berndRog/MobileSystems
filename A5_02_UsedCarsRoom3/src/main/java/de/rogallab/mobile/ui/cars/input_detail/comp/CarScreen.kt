package de.rogallab.mobile.ui.cars.input_detail.comp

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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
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
import de.rogallab.mobile.ui.cars.input_detail.CarIntent
import de.rogallab.mobile.ui.cars.input_detail.CarLoadFailure
import de.rogallab.mobile.ui.cars.input_detail.CarUiState
import de.rogallab.mobile.ui.cars.input_detail.CarValidator
import de.rogallab.mobile.ui.cars.input_detail.MAX_CAR_IMAGE_COUNT
import de.rogallab.mobile.ui.common.EditorMode
import de.rogallab.mobile.ui.tdrives.input_detail.comp.PersonSelectionField
import org.koin.compose.koinInject

@Composable
fun CarScreen(
   state: CarUiState,
   isActiveDestination: Boolean,
   cameraBusy: Boolean,
   actionsEnabled: Boolean,
   onIntent: (CarIntent) -> Unit,
   onSelectImages: () -> Unit,
   onTakePhoto: () -> Unit,
   modifier: Modifier = Modifier,
) {
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c("<-CarScreen", "Composition #${nComp.intValue++}") }

   val failure = state.loadFailure
   Box(modifier = modifier) {
      when (state.mode) {
         EditorMode.Loading -> CircularProgressIndicator(
            modifier = Modifier.align(Alignment.TopCenter).size(64.dp),
         )
         EditorMode.LoadFailed -> {
            checkNotNull(failure)
            Column(
               modifier = Modifier.align(Alignment.Center).padding(24.dp),
               horizontalAlignment = Alignment.CenterHorizontally,
            ) {
               Text(
                  text = failure.message,
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(bottom = 16.dp),
               )
               val retry = failure is CarLoadFailure.Failed
               Button(
                  enabled = isActiveDestination,
                  onClick = { onIntent(if (retry) CarIntent.RetryLoad else CarIntent.Cancel) },
               ) {
                  Text(stringResource(if (retry) R.string.action_retry else R.string.action_back))
               }
            }
         }
         else -> {
            CarFields(
               state = state,
               isActiveDestination = isActiveDestination,
               actionsEnabled = actionsEnabled,
               canCancel = isActiveDestination && state.mode != EditorMode.Saving,
               importing = state.mode == EditorMode.ImportingImage || cameraBusy,
               onIntent = onIntent,
               onSelectImages = onSelectImages,
               onTakePhoto = onTakePhoto,
               modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
                  .verticalScroll(rememberScrollState()),
            )
            if (state.mode == EditorMode.Saving) {
               Box(
                  // Das leere clickable fängt Berührungen während des
                  // Speicherns ab.
                  modifier = Modifier.matchParentSize()
                     .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                     .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                     ),
                  contentAlignment = Alignment.TopCenter,
               ) {
                  CircularProgressIndicator(modifier = Modifier.size(64.dp))
               }
            }
         }
      }
   }
}

@Composable
private fun CarFields(
   state: CarUiState,
   isActiveDestination: Boolean,
   actionsEnabled: Boolean,
   canCancel: Boolean,
   importing: Boolean,
   onIntent: (CarIntent) -> Unit,
   onSelectImages: () -> Unit,
   onTakePhoto: () -> Unit,
   modifier: Modifier,
   validator: CarValidator = koinInject(),
) {
   val form = state.form
   Column(modifier = modifier) {
      if (importing) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
      InputValueString(
         value = form.manufacturer,
         onValueChange = { onIntent(CarIntent.ManufacturerChanged(it)) },
         label = stringResource(R.string.car_field_manufacturer),
         leadingIcon = Icons.Default.DirectionsCar,
         validate = validator::validateManufacturer,
         imeAction = ImeAction.Next,
      )
      InputValueString(
         value = form.model,
         onValueChange = { onIntent(CarIntent.ModelChanged(it)) },
         label = stringResource(R.string.car_field_model),
         leadingIcon = Icons.Default.DirectionsCar,
         validate = validator::validateModel,
         imeAction = ImeAction.Next,
      )
      InputValueString(
         value = form.priceInput,
         onValueChange = { onIntent(CarIntent.PriceChanged(it)) },
         label = stringResource(R.string.car_field_price),
         leadingIcon = Icons.Default.Euro,
         validate = validator::validatePrice,
         keyboardType = KeyboardType.Number,
         imeAction = ImeAction.Done,
      )

      val peopleFailure = state.peopleLoadFailure
      if (state.isPeopleLoading) {
         CircularProgressIndicator()
      } else if (peopleFailure != null) {
         Text(peopleFailure)
         Button(
            enabled = isActiveDestination,
            onClick = { onIntent(CarIntent.RetryPeople) },
         ) {
            Text(stringResource(R.string.action_retry))
         }
      } else {
         PersonSelectionField(
            people = state.people,
            selectedPersonId = form.personId,
            label = stringResource(R.string.car_field_seller),
            allowNone = false,
            onPersonSelected = { onIntent(CarIntent.SellerChanged(it)) },
            modifier = Modifier.padding(top = 4.dp),
         )
      }

      // Bei acht Bildern sind Galerie und Kamera gesperrt.
      ImageSelectionButtons(
         imagePath = null,
         enabled = actionsEnabled && form.imagePaths.size < MAX_CAR_IMAGE_COUNT,
         onSelectPhoto = onSelectImages,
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
            onRemoveImage = { onIntent(CarIntent.ImageRemoved(it)) },
         )
      }

      Row(
         modifier = Modifier.padding(top = 16.dp).fillMaxWidth(),
         horizontalArrangement = Arrangement.spacedBy(40.dp, Alignment.CenterHorizontally),
      ) {
         OutlinedButton(
            onClick = { onIntent(CarIntent.Cancel) },
            enabled = canCancel,
         ) {
            Text(stringResource(R.string.action_cancel))
         }
         Button(
            onClick = { onIntent(CarIntent.Save) },
            enabled = actionsEnabled,
         ) {
            Text(stringResource(R.string.action_save))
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
