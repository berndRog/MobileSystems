package de.rogallab.mobile.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data object PeopleKey : NavKey

// Ohne personId öffnet der Key ein leeres Formular.
@Serializable
data class PersonKey(
   val personId: String? = null,
   // entryId unterscheidet zwei Visits derselben Person. State Restoration
   // stellt sie wieder her.
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey
