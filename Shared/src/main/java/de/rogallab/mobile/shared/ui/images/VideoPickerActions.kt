package de.rogallab.mobile.shared.ui.images

import androidx.compose.runtime.Stable

// Stellt die Videoauswahl als Callback bereit und kapselt
// den Activity Result Launcher.
@Stable
data class VideoPickerActions(
   val selectVideo: () -> Unit,
)