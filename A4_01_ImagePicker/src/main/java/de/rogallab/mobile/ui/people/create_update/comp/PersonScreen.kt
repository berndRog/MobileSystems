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
   state: PersonUiState,
   // Während einer Animation sind zwei Entries zu sehen. Nur der aktive
   // Entry darf Eingaben auslösen. Sonst reagiert ein Editor, der gerade
   // geschlossen wird.
   isActiveDestination: Boolean,
   // Die Kamera-App läuft außerhalb dieser App. Ob sie gerade arbeitet,
   // weiß nur der CameraPickerHandler im Adapter, nicht das ViewModel.
   cameraBusy: Boolean,
   // Der Adapter berechnet die Sperre an einer Stelle. TopAppBar und
   // Screen sperren so immer dieselben Aktionen.
   actionsEnabled: Boolean,
   onIntent: (PersonIntent) -> Unit,
   // Die Launcher der Picker liegen im Adapter. So bleiben sie bei jedem
   // Moduswechsel registriert. Der Screen ruft nur ihre Funktionen auf.
   onSelectPhoto: () -> Unit,
   onTakePhoto: () -> Unit,
   modifier: Modifier = Modifier,
   // Der Screen prüft jedes Feld für die Anzeige. Vor dem Speichern prüft
   // das ViewModel mit denselben Regeln noch einmal.
   validator: PersonValidator = koinInject(),
) {
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c("<-PersonScreen", "Composition #${nComp.intValue++}") }

   val form = state.form
   val focusManager = LocalFocusManager.current

   // Neues Formular (neue ID): Kein Feld behält den Fokus, die Tastatur
   // schließt. Der Fokus ist UI-Zustand. Das ViewModel kennt ihn nicht und
   // kann ihn deshalb nicht zurücksetzen.
   LaunchedEffect(form.id) { focusManager.clearFocus() }

   // Box statt Column: Beim Speichern liegt ein Overlay über dem Formular.
   Box(modifier = modifier) {
      // Allein der Modus entscheidet, was sichtbar ist. Mehrere Flags im
      // UiState könnten sich widersprechen, ein Modus nicht.
      when (val mode = state.mode) {
         // Noch keine Daten: Ein leeres Formular würde zu Eingaben
         // verleiten, die das Laden danach überschreibt.
         EditorMode.Loading -> CircularProgressIndicator(
            modifier = Modifier.align(Alignment.TopCenter).size(64.dp),
         )
         // Ohne Person gibt es nichts zu bearbeiten. Die Meldung ersetzt
         // deshalb das Formular.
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
               // NotFound: Ein neuer Versuch findet die Person auch nicht.
               // Der Button führt dann zurück. Nur Failed bietet Retry an.
               val retry = mode.failure is PersonLoadFailure.Failed
               Button(
                  // Beim Schließen ist der Entry noch kurz sichtbar. Ein
                  // Klick darf dann nichts mehr auslösen.
                  enabled = isActiveDestination,
                  onClick = { onIntent(if (retry) PersonIntent.RetryLoad else PersonIntent.Cancel) },
               ) {
                  Text(stringResource(if (retry) R.string.action_retry else R.string.action_back))
               }
            }
         }
         // Ready, ImportingImage und Saving zeigen das Formular. Auch beim
         // Import und beim Speichern bleibt sichtbar, was gespeichert wird.
         else -> {
            // Jedes Feld merkt sich mit rememberSaveable, ob seine Meldung
            // sichtbar ist. Die neue ID setzt diesen Zustand zurück. Sonst
            // stünde eine alte Meldung im nächsten Formular.
            key(form.id) {
               Column(
                  // Mit Tastatur und Bild passt das Formular nicht immer auf
                  // den Bildschirm. Durch Scrollen bleibt jedes Feld
                  // erreichbar.
                  modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
                     .verticalScroll(rememberScrollState()),
               ) {
                  // Ein Balken statt Overlay: Während des Bildimports darf
                  // man weiter tippen (EditorMode.allows). Gesperrt sind nur
                  // Bild und Save.
                  if (state.mode == EditorMode.ImportingImage || cameraBusy) {
                     LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                  }
                  // Jedes Feld meldet seine Eingabe als Intent. Den Wert
                  // hält das ViewModel. Save schreibt genau diesen Stand.
                  // validate zeigt einen Fehler schon nach dem Verlassen
                  // des Felds, nicht erst beim Speichern.
                  // Next springt ins nächste Feld. So füllt man das
                  // Formular aus, ohne jedes Feld anzutippen.
                  InputValueString(
                     value = form.firstName,
                     onValueChange = { onIntent(PersonIntent.FirstNameChange(it)) },
                     label = stringResource(R.string.firstname),
                     leadingIcon = Icons.Default.AccountCircle,
                     validate = validator::validateFirstName,
                     keyboardType = KeyboardType.Text,
                     imeAction = ImeAction.Next,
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
                     // Die E-Mail-Tastatur bietet @ und Punkt direkt an.
                     keyboardType = KeyboardType.Email,
                     imeAction = ImeAction.Next,
                  )
                  InputValueString(
                     value = form.phone,
                     onValueChange = { onIntent(PersonIntent.PhoneChange(it)) },
                     label = stringResource(R.string.phone),
                     leadingIcon = Icons.Default.Phone,
                     validate = validator::validatePhone,
                     // Die Telefontastatur zeigt vor allem Ziffern.
                     keyboardType = KeyboardType.Phone,
                     // Done beim letzten Feld schließt die Tastatur. Ein
                     // nächstes Feld gibt es nicht.
                     imeAction = ImeAction.Done,
                  )
                  ImageSelection(
                     // Der Name beschreibt das Bild für den Screenreader.
                     fullName = "${form.firstName} ${form.lastName}".trim(),
                     imagePath = form.imagePath,
                     // Nur eine Bildaktion zur Zeit. Ein zweiter Import
                     // würde das Ergebnis des ersten überschreiben.
                     imageActionsEnabled = actionsEnabled,
                     height = 200.dp,
                     onSelectPhoto = onSelectPhoto,
                     onTakePhoto = onTakePhoto,
                     onRemovePhoto = { onIntent(PersonIntent.RemoveImage) },
                  )
                  Row(
                     modifier = Modifier.fillMaxWidth(),
                     horizontalArrangement = Arrangement.spacedBy(40.dp, Alignment.CenterHorizontally),
                  ) {
                     // Cancel geht auch beim Bildimport. Niemand soll auf
                     // ein Bild warten müssen, das er nicht mehr will.
                     // Beim Speichern nicht: Sonst wäre offen, ob die Person
                     // gespeichert ist.
                     OutlinedButton(
                        onClick = { onIntent(PersonIntent.Cancel) },
                        enabled = isActiveDestination && state.mode != EditorMode.Saving,
                     ) {
                        Text(stringResource(R.string.action_cancel))
                     }
                     // Ohne Vor- und Nachname kann Save nicht gelingen. Der
                     // Button zeigt das sofort. Die eigentliche Prüfung
                     // macht das ViewModel.
                     Button(
                        onClick = { onIntent(PersonIntent.Save) },
                        enabled = actionsEnabled && form.firstName.isNotEmpty() && form.lastName.isNotEmpty(),
                     ) {
                        Text(stringResource(R.string.action_save))
                     }
                  }
               }
            }

            // Ein Overlay sperrt alle Felder und Buttons auf einmal. Jedes
            // Element einzeln zu sperren wäre mehr Code, und ein neues Feld
            // würde leicht vergessen. Halbtransparent, damit das Formular
            // sichtbar bleibt.
            if (state.mode == EditorMode.Saving) {
               Box(
                  // Das leere clickable fängt Berührungen während des
                  // Speicherns ab. indication = null: Das Overlay ist keine
                  // Schaltfläche und zeigt deshalb keinen Ripple.
                  modifier = Modifier.matchParentSize()
                     .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                     .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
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
