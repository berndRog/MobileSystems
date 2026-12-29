package de.rogallab.mobile.ui.camerax

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import de.rogallab.mobile.shared.ui.permissions.findActivity
import de.rogallab.mobile.R

// Fragt Kamera und Mikrofon an. Der Inhalt erscheint erst mit Kamerarecht.
// Das Mikrofon ist optional.
@Composable
fun CameraAndAudioPermissionsHandler(
   modifier: Modifier = Modifier,
   content: @Composable (audioGranted: Boolean) -> Unit,
) {
   val context = LocalContext.current

   fun isGranted(permission: String) =
      ContextCompat.checkSelfPermission(context, permission) ==
         PackageManager.PERMISSION_GRANTED

   var cameraGranted by remember { mutableStateOf(isGranted(Manifest.permission.CAMERA)) }
   var audioGranted by remember { mutableStateOf(isGranted(Manifest.permission.RECORD_AUDIO)) }

   // false nach dauerhafter Ablehnung. Android zeigt dann keinen Dialog mehr.
   var canAskAgain by rememberSaveable { mutableStateOf(true) }
   var hasRequestedPermissions by rememberSaveable { mutableStateOf(false) }

   fun refresh() {
      cameraGranted = isGranted(Manifest.permission.CAMERA)
      audioGranted = isGranted(Manifest.permission.RECORD_AUDIO)
   }

   val permissions = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)

   val launcher = rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestMultiplePermissions(),
   ) {
      refresh()
      if (!cameraGranted) {
         canAskAgain = context.findActivity()?.let {
            ActivityCompat.shouldShowRequestPermissionRationale(
               it,
               Manifest.permission.CAMERA,
            )
         } ?: false
      }
   }

   // Der Nutzer kann aus den Einstellungen zurückkommen.
   LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
      refresh()
   }

   // Die automatische Anfrage bleibt auch nach einer Neuerstellung einmalig.
   LaunchedEffect(Unit) {
      if (!cameraGranted && !hasRequestedPermissions) {
         hasRequestedPermissions = true
         launcher.launch(permissions)
      }
   }

   // Der Modifier gilt einmal für den Container um beide Zweige.
   Box(
      modifier = modifier.fillMaxSize(),
   ) {
      // Kamera erlaubt
      if (cameraGranted) {
         content(audioGranted)
      }
      // Kamera noch nicht erlaubt
      else {
         Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
         ) {
            Text(
               text = stringResource(R.string.permission_camera_rationale_preview),
               textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            if (canAskAgain) {
               Button(
                  onClick = {
                     launcher.launch(permissions)
                  },
               ) {
                  Text(stringResource(R.string.action_grant_permission))
               }
            } else {
               Button(
                  onClick = {
                     context.startActivity(
                        Intent(
                           Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                           Uri.fromParts("package", context.packageName, null),
                        ),
                     )
                  },
               ) {
                  Text(stringResource(R.string.action_open_settings))
               }
            }
         }
      }
   }
}

/*
 * Didaktik
 * Gefährliche Berechtigungen fragt die App zur Laufzeit an. Der Handler
 * kennt drei Fälle: erlaubt, abgelehnt und dauerhaft abgelehnt. Im letzten
 * Fall hilft nur der Weg in die Einstellungen.
 *
 * Nach einer Drehung startet LaunchedEffect erneut. rememberSaveable merkt
 * sich deshalb, dass schon gefragt wurde. Ein zweiter Dialog erscheint nicht.
 *
 * Nach der Rückkehr aus den Einstellungen prüft ON_RESUME die Rechte neu.
 *
 * Lernziele
 * - Sie können Berechtigungen zur Laufzeit anfragen und alle Antworten
 *   behandeln.
 * - Sie können Zustand über eine Drehung mit rememberSaveable erhalten.
 */
