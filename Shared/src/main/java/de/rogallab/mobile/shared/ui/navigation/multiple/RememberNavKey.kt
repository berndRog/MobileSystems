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

/**
 * Speichert die Top-Level-Auswahl als konkreten serialisierbaren NavKey. Die
 * Wiederherstellung fällt bei einem lesbaren, unzulässigen Key auf den ersten
 * konfigurierten Key zurück. Fehler beim Deserialisieren werden weitergegeben.
 * @param initialKey Konfigurierter Key für den ersten Zustand
 *    ohne gespeicherte Auswahl.
 * @param topLevelKeys Nicht leere Liste verschiedener Keys. Der Aufrufer
 *    schreibt nur konfigurierte Keys in den zurückgegebenen Zustand.
 */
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

// Für das Speicherformat ist der vorhandene Android-Serializer
// von Navigation 3 zuständig.
internal class TopLevelKeyStateSerializer(
   private val _topLevelKeys: List<TopLevelKey>,
) : KSerializer<TopLevelKey> {
   private val _navKeySerializer = NavKeySerializer<NavKey>()
   override val descriptor: SerialDescriptor = _navKeySerializer.descriptor

   override fun serialize(
      encoder: Encoder,
      value: TopLevelKey,
   ) {
      _navKeySerializer.serialize(encoder, value)
   }

   override fun deserialize(decoder: Decoder): TopLevelKey {
      val restored = _navKeySerializer.deserialize(decoder)
      // Der gespeicherte Wert kann z. B. aus einer früheren
      // Tab-Konfiguration stammen.
      return if (restored is TopLevelKey && restored in _topLevelKeys) restored
      else _topLevelKeys.first()
   }
}

/*
 * Didaktik
 * Gespeichert wird der Key selbst, nie sein Index in der Liste.
 *
 * NavKeySerializer nutzt unter Android den Namen der konkreten Klasse und
 * ihren generierten Serializer. Das klappt auch, wenn die Klasse im App-Modul
 * liegt. Shared braucht deshalb keine eigene Reflection und kein Register
 * für Serializer. TopLevelKey ist ein offenes Interface. Sein eigener
 * polymorpher Serializer wird daher nicht benutzt.
 *
 * Ein lesbarer Key, der hier nicht erlaubt ist, fällt auf den ersten Tab
 * zurück. Beschädigte Daten oder eine fehlende Klasse lösen weiter einen
 * Fehler aus. Die Tests der Apps prüfen die Restoration mit echten Keys.
 *
 * Lernziele
 * - Sie können erklären, warum ein Key und kein Index gespeichert wird.
 * - Sie können erklären, wie Shared Keys aus dem App-Modul speichert.
 */
