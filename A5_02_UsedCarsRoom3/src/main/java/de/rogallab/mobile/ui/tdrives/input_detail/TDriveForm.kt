package de.rogallab.mobile.ui.tdrives.input_detail

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.shared.domain.utilities.newUuid

// Formularmodell zum Anlegen und Bearbeiten einer Probefahrt.
// Fahrer und Fahrzeug können in den Rohwerten noch fehlen.
// Die Startzeit bleibt bis zum Mapping als Eingabetext erhalten.
@Immutable
data class TDriveForm(
   val id: String = newUuid(),
   val personId: String? = null,      // Fahrer
   val carId: String? = null,
   val startInput: String = "",
   val isCompleted: Boolean = false,
)
