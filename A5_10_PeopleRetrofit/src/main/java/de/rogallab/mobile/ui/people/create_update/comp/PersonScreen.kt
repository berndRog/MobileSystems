package de.rogallab.mobile.ui.people.create_update.comp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.components.InputValueString
import de.rogallab.mobile.shared.ui.images.ImageSelection
import de.rogallab.mobile.ui.people.create_update.EditorMode
import de.rogallab.mobile.ui.people.create_update.PersonIntent
import de.rogallab.mobile.ui.people.create_update.PersonLoadFailure
import de.rogallab.mobile.ui.people.create_update.PersonUiState
import de.rogallab.mobile.ui.people.create_update.PersonValidator
import org.koin.compose.koinInject

@Composable
fun PersonScreen(
   state: PersonUiState,                      // State ↓ (Formular, Modus)
   isActiveDestination: Boolean,              // nur aktiver Entry reagiert (Animation zeigt zwei)
   cameraBusy: Boolean,                       // Kamera läuft extern: nur der Adapter weiß es
   actionsEnabled: Boolean,                   // Sperre an einer Stelle: TopAppBar = Screen
   onIntent: (PersonIntent) -> Unit,          // Event ↑ (jede Aktion als Intent)
   onSelectPhoto: () -> Unit,                 // Event ↑ (Launcher im Adapter: bleiben registriert)
   onTakePhoto: () -> Unit,                   // Event ↑
   modifier: Modifier = Modifier,
   validator: PersonValidator = koinInject(), // Anzeige; ViewModel prüft vor Save erneut
) {
   val nComp = remember { mutableIntStateOf(1) } // zählt Recompositions (Logcat)
   SideEffect { Alog.c("<-PersonScreen", "Composition #${nComp.intValue++}") }

   val form = state.form
   val focusManager = LocalFocusManager.current

   // neue ID: Fokus weg, Tastatur zu (Fokus ist UI-State, nicht im ViewModel)
   LaunchedEffect(form.id) { focusManager.clearFocus() }

   // Box statt Column: Overlay beim Speichern
   Box(modifier = modifier) {
      // nur der Modus entscheidet: keine widersprüchlichen Flags
      when (val mode = state.mode) {
         // kein leeres Formular vor dem Laden
         EditorMode.Loading -> CircularProgressIndicator(
            modifier = Modifier.align(Alignment.TopCenter).size(64.dp),
         )
         // Meldung statt Formular; Fehler steckt im Modus
         is EditorMode.LoadFailed -> {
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
               val retry = mode.failure is PersonLoadFailure.Failed
               Button(
                  enabled = isActiveDestination, // Entry im Schließen: Klick wirkungslos
                  onClick = { onIntent(if (retry) PersonIntent.RetryLoad else PersonIntent.Cancel) },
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
                  if (state.mode == EditorMode.ImportingImage || cameraBusy) {
                     LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                  }
                  // Eingabe als Intent, Wert im ViewModel; validate beim Verlassen des Felds
                  InputValueString(
                     value = form.firstName,
                     onValueChange = { onIntent(PersonIntent.FirstNameChange(it)) },
                     label = stringResource(R.string.firstname),
                     leadingIcon = Icons.Default.AccountCircle,
                     validate = validator::validateFirstName,
                     keyboardType = KeyboardType.Text,
                     imeAction = ImeAction.Next, // Next: weiter ohne Antippen
                  )
                  InputValueString(
                     value = form.lastName,
                     onValueChange = { onIntent(PersonIntent.LastNameChange(it)) },
                     label = stringResource(R.string.lastname),
                     leadingIcon = Icons.Default.Person,
                     validate = validator::validateLastName,
                     keyboardType = KeyboardType.Text,
                     imeAction = ImeAction.Next,
                  )
                  InputValueString(
                     value = form.email,
                     onValueChange = { onIntent(PersonIntent.EmailChange(it)) },
                     label = stringResource(R.string.email),
                     leadingIcon = Icons.Default.Email,
                     validate = validator::validateEmail,
                     keyboardType = KeyboardType.Email, // @ und Punkt direkt
                     imeAction = ImeAction.Next,
                  )
                  InputValueString(
                     value = form.phone,
                     onValueChange = { onIntent(PersonIntent.PhoneChange(it)) },
                     label = stringResource(R.string.phone),
                     leadingIcon = Icons.Default.Phone,
                     validate = validator::validatePhone,
                     keyboardType = KeyboardType.Phone, // vor allem Ziffern
                     imeAction = ImeAction.Done,        // letztes Feld: Tastatur zu
                  )
                  ImageSelection(
                     // Name für Screenreader
                     fullName = "${form.firstName} ${form.lastName}".trim(),
                     imagePath = form.imagePath,
                     imageActionsEnabled = actionsEnabled, // eine Bildaktion zur Zeit
                     height = 200.dp,
                     onSelectPhoto = onSelectPhoto,
                     onTakePhoto = onTakePhoto,
                     onRemovePhoto = { onIntent(PersonIntent.RemoveImage) },
                  )
                  Row(
                     modifier = Modifier.fillMaxWidth(),
                     horizontalArrangement = Arrangement.spacedBy(40.dp, Alignment.CenterHorizontally),
                  ) {
                     // Cancel auch beim Bildimport, nicht beim Speichern: Ergebnis wäre offen
                     OutlinedButton(
                        onClick = { onIntent(PersonIntent.Cancel) },
                        enabled = isActiveDestination && state.mode != EditorMode.Saving,
                     ) {
                        Text(stringResource(R.string.action_cancel))
                     }
                     // nur Ready + beide Namen; die Prüfung macht das ViewModel
                     Button(
                        onClick = { onIntent(PersonIntent.Save) },
                        enabled = actionsEnabled && form.firstName.isNotEmpty() && form.lastName.isNotEmpty(),
                     ) {
                        Text(stringResource(R.string.action_save))
                     }
                  }
               }
            }

            // Overlay sperrt alles auf einmal (statt enabled je Feld), halbtransparent
            if (state.mode == EditorMode.Saving) {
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

/*
 * Didaktik
 * Der Screen ist reine Darstellung. Er erhält den UiState und zeichnet ihn.
 * Eingaben meldet er als Intents. Eigene Formularwerte hält er nicht. Dieses
 * Muster heißt State Hoisting.
 *
 * Der EditorMode entscheidet, was sichtbar ist: Fortschritt, Fehlertext oder
 * Formular. Weil immer genau ein Modus gilt, genügt ein when.
 *
 * Deaktivierte Buttons helfen dem Nutzer. Sie ersetzen aber keine Prüfung. Über
 * einen Intent entscheidet immer das ViewModel.
 *
 * Hier führt Save zurück zur Liste. key(form.id) und LaunchedEffect(form.id)
 * stehen trotzdem da, wie in A3_01 und A3_02. Erhält der Screen ein Formular
 * mit neuer ID, beginnen Fokus und sichtbare Meldungen der Felder von vorn.
 * Beides ist UI-Zustand, den das ViewModel nicht kennt.
 *
 * Lernziele
 * - Sie können lokalen UI-Zustand mit key an die Identität der Daten binden.
 * - Sie können die Darstellung aus einem Modus ableiten.
 * - Sie können einen Screen ohne eigenen fachlichen Zustand aufbauen.
 */
