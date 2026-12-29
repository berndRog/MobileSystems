package de.rogallab.mobile.data.remote

import kotlin.time.Instant
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

object InstantAsStringSerializer : KSerializer<Instant> {
   override val descriptor: SerialDescriptor =
      PrimitiveSerialDescriptor("Instant", PrimitiveKind.STRING)

   override fun serialize(
      encoder: Encoder,
      value: Instant,
   ) {
      encoder.encodeString(value.toString())
   }

   override fun deserialize(decoder: Decoder): Instant =
      Instant.parse(decoder.decodeString())
}

/*
 * Didaktik
 * Die UsedCarsApi überträgt Zeitpunkte als Text in UTC, etwa
 * "2026-10-20T15:00:00Z". Die Domain arbeitet mit Instant. Der Serializer
 * übersetzt zwischen beiden.
 *
 * Er gehört zur Data-Schicht. Die Domain kennt weder JSON noch Retrofit.
 *
 * Lernziele
 * - Sie können einen eigenen KSerializer für einen Datentyp schreiben.
 */
