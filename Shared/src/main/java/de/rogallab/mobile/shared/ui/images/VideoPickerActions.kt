package de.rogallab.mobile.shared.ui.images

import androidx.compose.runtime.Stable

// Stellt die Videoauswahl bereit, ohne den Activity-Result-Launcher offenzulegen.
@Stable
data class VideoPickerActions(
   val selectVideo: () -> Unit,
)