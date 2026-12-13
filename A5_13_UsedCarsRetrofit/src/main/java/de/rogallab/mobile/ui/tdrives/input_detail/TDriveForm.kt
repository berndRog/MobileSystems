package de.rogallab.mobile.ui.tdrives.input_detail

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.shared.domain.utilities.newUuid

// UI-Modell zum Anlegen und Bearbeiten einer Probefahrt.
// Hält rohe Eingabewerte; Fahrer und Fahrzeug können noch fehlen,
// und der Startzeitpunkt ist der Text des Eingabefelds.
@Immutable
data class TDriveForm(
   val id: String = newUuid(),
   val personId: String? = null,      // driver
   val carId: String? = null,
   val startInput: String = "",
   val isCompleted: Boolean = false,
)
