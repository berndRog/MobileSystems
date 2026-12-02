package de.rogallab.mobile.shared.data.local.database

import androidx.room3.ColumnTypeConverter
import kotlin.time.Instant

object InstantIsoStringConverters {
   @ColumnTypeConverter
   fun instantToIsoString(instant: Instant?): String? =
      instant?.toString()

   @ColumnTypeConverter
   fun isoStringToInstant(isoString: String?): Instant? =
      isoString?.let(Instant::parse)
}


object InstantEpochConverters {
   @ColumnTypeConverter
   fun instantToEpoch(instant: Instant?): Long? =
      instant?.toEpochMilliseconds()

   @ColumnTypeConverter
   fun epochToInstant(epochMillis: Long?): Instant? =
      epochMillis?.let { Instant.fromEpochMilliseconds(it) }
}
