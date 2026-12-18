package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import de.rogallab.mobile.Globals
import de.rogallab.mobile.shared.ui.effects.SnackbarController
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
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation(snackbarController: SnackbarController) {
   val navigationState = rememberSingleNavigationState(startKey = CameraKey)
   val navigator = remember(navigationState) { SingleNavigator(navigationState) }

   val provider = entryProvider<NavKey> {
      entry<CameraKey> { key ->
         CameraAdapter(
            viewModel = koinViewModel<CameraViewModel>(),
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
            viewModel = koinViewModel<VideoViewerViewModel> { parametersOf(key.videoUri) },
            onNavigateBack = {
               navigator.navigateBack(from = key, reason = PopReason.CANCEL)
            },
         )
      }
   }

   SingleNavDisplay(
      navState = navigationState,
      onSystemBack = navigator::onSystemBack,
      animationDuration = Globals.animationDuration,
      entryProvider = provider,
   )
}
