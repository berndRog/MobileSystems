package de.rogallab.mobile.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@kotlinx.serialization.Serializable
data object CameraKey : NavKey

// videoUri == null: Der Viewer startet mit der Auswahl.
// videoUri != null: Der Viewer spielt dieses Video sofort ab, etwa die letzte Aufnahme.
@Serializable
data class VideoViewerKey(val videoUri: String? = null) : NavKey