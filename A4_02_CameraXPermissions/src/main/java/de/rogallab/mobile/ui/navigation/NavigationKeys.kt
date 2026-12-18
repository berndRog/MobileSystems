package de.rogallab.mobile.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data object CameraKey : NavKey

// Ohne videoUri startet der Viewer mit der Auswahl. Mit videoUri spielt er
// dieses Video sofort ab, etwa die letzte Aufnahme.
@Serializable
data class VideoViewerKey(
   val videoUri: String? = null,
   // entryId unterscheidet zwei Visits mit derselben URI. State Restoration
   // stellt sie wieder her.
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey

/*
 * Didaktik
 * Die Keys funktionieren wie in A4_01. Jedes Ziel hat einen serialisierbaren
 * Key. Die entryId macht jeden Visit des Viewers eindeutig.
 *
 * Lernziele
 * - Sie können ein Ziel mit optionalem Parameter als Key beschreiben.
 */
