package de.rogallab.mobile.ui.tdrives.create_update

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.shared.domain.utilities.newUuid

// Das Formular hält die Eingaben, auch unfertige. Fahrer und Auto können noch
// fehlen. Die Startzeit bleibt bis zum Speichern ein Text.
@Immutable
data class TDriveForm(
   val id: String = newUuid(),
   val personId: String? = null,      // Fahrer
   val carId: String? = null,
   val startInput: String = "",
   val isCompleted: Boolean = false,
)
