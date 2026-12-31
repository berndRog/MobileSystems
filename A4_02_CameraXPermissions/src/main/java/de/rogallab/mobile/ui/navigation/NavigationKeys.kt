package de.rogallab.mobile.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data object CameraKey : NavKey

// ohne videoUri: Auswahl; mit videoUri: sofort abspielen
@Serializable
data class VideoViewerKey(
   val videoUri: String? = null,
   val entryId: String = UUID.randomUUID().toString(), // trennt Visits mit derselben URI
) : NavKey

/*
 * Didaktik
 * Die Keys funktionieren wie in A4_01. Jedes Ziel hat einen serialisierbaren
 * Key. Die entryId macht jeden Visit des Viewers eindeutig.
 *
 * Lernziele
 * - Sie können ein Ziel mit optionalem Parameter als Key beschreiben.
 */
