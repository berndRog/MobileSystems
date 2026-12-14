package de.rogallab.mobile.shared.data.local.database

import androidx.room3.ColumnTypeConverter
import kotlin.time.Instant

/**
 * Konvertiert Instant-Werte für Room in ISO-Text.
 * Beide Richtungen übernehmen `null`.
 */
object InstantIsoStringConverters {
   @ColumnTypeConverter
   fun instantToIsoString(instant: Instant?): String? =
      instant?.toString()

   @ColumnTypeConverter
   fun isoStringToInstant(isoString: String?): Instant? =
      isoString?.let(Instant::parse)
}


/**
 * Konvertiert zwischen Instant und Millisekunden seit der Unix-Epoche.
 * Beide Richtungen übernehmen `null`. Genauigkeit unterhalb
 * einer Millisekunde geht verloren.
 */
object InstantEpochConverters {
   @ColumnTypeConverter
   fun instantToEpoch(instant: Instant?): Long? =
      instant?.toEpochMilliseconds()

   @ColumnTypeConverter
   fun epochToInstant(epochMillis: Long?): Instant? =
      epochMillis?.let { Instant.fromEpochMilliseconds(it) }
}
