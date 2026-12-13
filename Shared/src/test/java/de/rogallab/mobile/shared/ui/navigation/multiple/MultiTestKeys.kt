package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.navigation3.runtime.NavKey
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal data object FirstKey : TopLevelKey {
   override val icon get() = Icons.Default.Home
   override val labelRes get() = android.R.string.ok
}

@Serializable
internal data object SecondKey : TopLevelKey {
   override val icon get() = Icons.Default.Star
   override val labelRes get() = android.R.string.cancel
}

@Serializable
internal data object ThirdKey : TopLevelKey {
   override val icon get() = Icons.Default.Info
   override val labelRes get() = android.R.string.copy
}

@Serializable
internal data class DetailKey(
   val id: String? = null,
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey

internal val topLevelKeys: List<TopLevelKey> = listOf(FirstKey, SecondKey, ThirdKey)

/*
 * Didaktik und Lernziele
 *
 * Technische Keys besitzen keine fachlichen Daten oder App-Ressourcen.
 * Zwei beziehungsweise drei Wurzeln und unabhängige Besuchsidentitäten
 * erlauben Navigationstests ohne Persistenz, Paging oder Feature-ViewModels.
 */
