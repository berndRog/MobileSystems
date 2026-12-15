package de.rogallab.mobile.ui.people.create_detail

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.shared.domain.utilities.newUuid

/**
 * Hält die unverarbeiteten Eingaben des Editors.
 * Die Textfelder verwenden nicht-nullbare Kontaktwerte. Beim Mapping
 * des validierten Formulars werden leere optionale Angaben zu null.
 * Die ID bleibt bei Bearbeitung und Retry erhalten.
 */
@Immutable
data class PersonForm(
   val id: String = newUuid(),
   val firstName: String = "",
   val lastName: String = "",
   val email: String = "",
   val phone: String = "",
   val imagePath: String? = null,
)

/*
 * Didaktik und Lernziele
 *
 * Das Formular trennt unvollständige Rohwerte von der Domain-Entität.
 * Führende, nachgestellte und innere Leerzeichen bleiben während der Eingabe
 * bestehen. Erst Save normalisiert und validiert einen Formular-Snapshot.
 */
