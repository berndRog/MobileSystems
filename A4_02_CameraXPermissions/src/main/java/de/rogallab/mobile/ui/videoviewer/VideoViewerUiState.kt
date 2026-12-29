package de.rogallab.mobile.ui.videoviewer

import android.net.Uri

// Ohne videoUri zeigt der Viewer die Auswahl, sonst den Player.
data class VideoViewerUiState(
   val videoUri: Uri? = null,
)