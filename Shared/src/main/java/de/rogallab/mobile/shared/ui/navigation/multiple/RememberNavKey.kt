package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavKeySerializer
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

// Eine typisierte Auswahl speichern; die Anwendung liefert die erlaubten konkreten Keys.
@Composable
fun rememberNavKey(
   initialKey: TopLevelKey,
   topLevelKeys: List<TopLevelKey>,
): MutableState<TopLevelKey> {
   require(topLevelKeys.isNotEmpty()) { "Configure at least one top-level destination." }
   require(topLevelKeys.distinct().size == topLevelKeys.size) { "Top-level keys must be distinct." }
   require(initialKey in topLevelKeys) { "The initial key must be configured." }
   val serializer = remember(topLevelKeys) {
      TopLevelKeyStateSerializer(topLevelKeys.toList())
   }
   return rememberSerializable(stateSerializer = serializer) {
      mutableStateOf(initialKey)
   }
}

// Das Speicherformat an den vorhandenen Android-Serializer von Navigation 3 delegieren.
internal class TopLevelKeyStateSerializer(
   private val topLevelKeys: List<TopLevelKey>,
) : KSerializer<TopLevelKey> {
   private val navKeySerializer = NavKeySerializer<NavKey>()
   override val descriptor: SerialDescriptor = navKeySerializer.descriptor

   override fun serialize(
      encoder: Encoder,
      value: TopLevelKey,
   ) {
      navKeySerializer.serialize(encoder, value)
   }

   override fun deserialize(decoder: Decoder): TopLevelKey {
      val restored = navKeySerializer.deserialize(decoder)
      // Ein lesbarer, aber nicht konfigurierter Key ist keine gültige ausgewählte Destination.
      return if (restored is TopLevelKey && restored in topLevelKeys) restored
      else topLevelKeys.first()
   }
}

/*
 * Didaktik und Lernziele
 *
 * Gespeichert wird ein konkreter Key, niemals dessen Listenindex.
 * NavKeySerializer verwendet unter Android den konkreten Klassennamen und
 * dessen generierten Serializer, auch wenn die Klasse im App-Modul liegt.
 * Shared implementiert keine eigene Reflection und keine Serializer-Registry.
 * Die offene TopLevelKey-Schnittstelle wird nicht durch ihren eigenen
 * polymorphen Standardserializer gespeichert; die explizite Delegation bleibt.
 * Ein lesbarer, aber hier unzulässiger Key fällt auf die erste Wurzel zurück.
 * Beschädigte Daten oder fehlende Key-Klassen werfen weiterhin ihren Fehler.
 * Anwendungstests prüfen die Restoration mit konkreten Keys über Modulgrenzen.
 */
