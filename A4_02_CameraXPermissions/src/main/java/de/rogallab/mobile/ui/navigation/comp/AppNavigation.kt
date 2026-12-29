package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavDisplay
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavigator
import de.rogallab.mobile.shared.ui.navigation.single.rememberSingleNavigationState
import de.rogallab.mobile.ui.camerax.CameraViewModel
import de.rogallab.mobile.ui.camerax.comp.CameraAdapter
import de.rogallab.mobile.ui.navigation.CameraKey
import de.rogallab.mobile.ui.navigation.VideoViewerKey
import de.rogallab.mobile.ui.videoviewer.VideoViewerViewModel
import de.rogallab.mobile.ui.videoviewer.comp.VideoViewerAdapter
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation() {
   val timing = koinInject<AppTiming>()
   val navigationState = rememberSingleNavigationState(startKey = CameraKey)
   val navigator = remember(navigationState) { SingleNavigator(navigationState) }

   // Beide Entries teilen dieselbe Snackbar. So bleibt die Meldung sichtbar.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(snackbarHostState)

   // Jeder Entry kennt seinen Key. from = key verhindert, dass ein alter
   // Visit den Backstack ändert, etwa bei einem doppelten Klick.
   val provider = entryProvider<NavKey> {
      entry<CameraKey> { key ->
         CameraAdapter(
            viewModel = koinViewModel<CameraViewModel>(),
            snackbarHostState = snackbarHostState,
            isActiveDestination = navigationState.isActive(key),
            onMessage = snackbarController::showMessage,
            onError = snackbarController::showError,
            onOpenViewer = { videoUri ->
               navigator.navigateTo(
                  from = key,
                  destination = VideoViewerKey(videoUri = videoUri),
               )
            },
         )
      }

      entry<VideoViewerKey> { key ->
         VideoViewerAdapter(
            // Der Key übergibt die URI an das ViewModel dieses Visits.
            viewModel = koinViewModel<VideoViewerViewModel> { parametersOf(key.videoUri) },
            snackbarHostState = snackbarHostState,
            isActiveDestination = navigationState.isActive(key),
            onNavigateBack = {
               navigator.navigateBack(from = key, reason = PopReason.CANCEL)
            },
         )
      }
   }

   SingleNavDisplay(
      navState = navigationState,
      onSystemBack = navigator::onSystemBack,
      animationDuration = timing.animationDuration,
      entryProvider = provider,
   )
}

/*
 * Didaktik
 * A4_02 verwendet dieselbe Single Navigation aus Shared wie A4_01. Der
 * Navigator prüft bei jedem Aufruf mit from, ob der Visit noch oben liegt.
 * Ein zweiter Klick auf „Zurück zur Kamera“ während der Animation bleibt so
 * ohne Wirkung. Ein leerer Backstack kann nicht entstehen.
 *
 * AppNavigation hält denselben SnackbarHostState für Kamera und Viewer.
 * So bleiben Meldungen der Kamera auch beim Wechsel sichtbar.
 *
 * Die Animationsdauer kommt über AppTiming aus Koin. Tests setzen eine kurze
 * Dauer ein.
 *
 * Lernziele
 * - Sie können die Navigation aus Shared in einer neuen App einsetzen.
 */
