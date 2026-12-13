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
 * Didaktik und Lernziele
 *
 * Technische TestKeys trennen fachliche Identität und serialisierte Besuchsidentität.
 * Shared benötigt keine Keys einer konkreten Anwendung.
 */
