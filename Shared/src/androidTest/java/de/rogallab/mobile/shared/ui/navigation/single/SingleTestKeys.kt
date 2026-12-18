package de.rogallab.mobile.shared.ui.navigation.single

import androidx.navigation3.runtime.NavKey
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal data object RootKey : NavKey

@Serializable
internal data class DetailKey(
   val entityId: String? = null,
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey

/*
 * Test notes
 *
 * Technical TestKeys separate domain identity and serialized
 * visit identity. Shared needs no keys of a concrete app.
 */
