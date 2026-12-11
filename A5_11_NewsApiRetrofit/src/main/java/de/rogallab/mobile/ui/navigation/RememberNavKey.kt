package de.rogallab.mobile.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavKeySerializer
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

// Persist the selected key through Saved Instance State, independently of tab order.
@Composable
fun rememberNavKey(initialKey: TopLevelKey): MutableState<TopLevelKey> {
   require(initialKey in topLevelKeys) { "The initial key must be a configured top-level destination." }
   return rememberSerializable(stateSerializer = TopLevelKeyStateSerializer) {
      mutableStateOf(initialKey)
   }
}

// Keep Navigation 3's wire format while restricting restored selections to valid tabs.
internal object TopLevelKeyStateSerializer : KSerializer<TopLevelKey> {
   private val navKeySerializer = NavKeySerializer<NavKey>()
   override val descriptor: SerialDescriptor = navKeySerializer.descriptor

   override fun serialize(
      encoder: Encoder,
      value: TopLevelKey,
   ) {
      navKeySerializer.serialize(encoder, value)
   }

   override fun deserialize(decoder: Decoder): TopLevelKey {
      // A readable detail key is not a valid selection; fall back to the start destination.
      val restored = navKeySerializer.deserialize(decoder)
      return if (restored is TopLevelKey && restored in topLevelKeys) restored else topLevelKeys.first()
   }
}

/*
 * Didaktik und Lernziele
 *
 * rememberSerializable speichert den Wert des MutableState im Saved Instance State.
 * NavKeySerializer speichert konkreten Klassennamen und serialisierte Key-Daten;
 * es wird kein Listenindex gespeichert und kein eigener Key-Cast benötigt.
 * Die Eingrenzung auf TopLevelKey verhindert eine Detaildestination als Tab-Auswahl.
 * Ein lesbarer, aber hier unzulässiger Key fällt auf die Startdestination zurück.
 * Beschädigte Daten oder nicht mehr vorhandene Key-Klassen sind keine gültigen
 * serialisierten Keys; solche Deserialisierungsfehler werden nicht verschluckt.
 * Das Verfahren unterstützt Activity- und Prozesswiederherstellung über Androids
 * Saved State, speichert aber keine Repository-Daten oder ViewModels dauerhaft.
 */
