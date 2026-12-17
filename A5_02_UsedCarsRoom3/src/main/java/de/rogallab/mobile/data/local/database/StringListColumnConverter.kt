package de.rogallab.mobile.data.local.database

import androidx.room3.ColumnTypeConverter
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

// Ein Auto hat mehrere Bildpfade. Sie stehen als JSON in einer Spalte.
object StringListColumnConverter {
   @ColumnTypeConverter
   fun fromJson(value: String): List<String> =
      if (value.isBlank()) emptyList()
      else Json.decodeFromString(value)

   @ColumnTypeConverter
   fun toJson(value: List<String>): String =
      Json.encodeToString(value)
}

/*
 * Didaktik
 * Eine Spalte kann keine Liste speichern. Der Converter macht daraus einen Text
 * und liest ihn später zurück. Die Reihenfolge der Bilder bleibt dabei
 * erhalten.
 *
 * Das passt, weil die App die Pfade immer zusammen mit dem Auto lädt. Müsste
 * sie nach einzelnen Bildern suchen, wäre eine eigene Tabelle besser.
 *
 * Lernziele
 * - Sie können einen Typ mit einem Converter in einer Spalte speichern.
 * - Sie können zwischen einem Converter und einer eigenen Tabelle abwägen.
 */
