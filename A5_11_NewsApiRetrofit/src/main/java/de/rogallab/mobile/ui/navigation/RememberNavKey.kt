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

/** Saves a top-level key through the saved-instance-state mechanism, without a tab index. */
@Composable
fun rememberNavKey(initialKey: TopLevelKey): MutableState<TopLevelKey> {
   require(initialKey in topLevelKeys) { "The initial key must be a configured top-level destination." }
   return rememberSerializable(stateSerializer = TopLevelKeyStateSerializer) {
      mutableStateOf(initialKey)
   }
}

/** Uses Navigation 3's wire format, but only accepts this app's configured top-level keys. */
internal object TopLevelKeyStateSerializer : KSerializer<TopLevelKey> {
   private val navKeySerializer = NavKeySerializer<NavKey>()
   override val descriptor: SerialDescriptor = navKeySerializer.descriptor

   override fun serialize(encoder: Encoder, value: TopLevelKey) {
      navKeySerializer.serialize(encoder, value)
   }

   override fun deserialize(decoder: Decoder): TopLevelKey {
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
