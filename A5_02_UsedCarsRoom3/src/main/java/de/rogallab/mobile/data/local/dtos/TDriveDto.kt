package de.rogallab.mobile.data.local.dtos

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import kotlin.time.Instant

// TDrive bildet die Beziehung zwischen Fahrer und Fahrzeug
// als eigene Tabellenzeile ab.
@Entity(
   tableName = "TDrive",
   foreignKeys = [
      ForeignKey(
         entity = PersonDto::class,
         parentColumns = ["id"],
         childColumns = ["personId"],
         onDelete = ForeignKey.RESTRICT,
      ),
      ForeignKey(
         entity = CarDto::class,
         parentColumns = ["id"],
         childColumns = ["carId"],
         onDelete = ForeignKey.RESTRICT,
      ),
   ],
   indices = [
      Index(value = ["personId"]),
      // Ein Fahrzeug hat zu einer Startzeit höchstens eine Probefahrt.
      // Der Index beginnt mit carId und ersetzt den einzelnen Index.
      Index(value = ["carId", "start"], unique = true),
   ],
)
data class TDriveDto(
   @PrimaryKey val id: String,
   val personId: String,
   val carId: String,
   val start: Instant,
   val isCompleted: Boolean,
)
