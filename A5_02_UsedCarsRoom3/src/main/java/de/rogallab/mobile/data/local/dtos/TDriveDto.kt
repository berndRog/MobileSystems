package de.rogallab.mobile.data.local.dtos

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import kotlin.time.Instant

// Jede Zeile verbindet einen Fahrer mit einem Auto.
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
      // Ein Auto hat zu einer Startzeit höchstens eine Probefahrt. Der Index
      // beginnt mit carId. Er beschleunigt deshalb auch die Suche nach dem
      // Auto.
      Index(value = ["carId", "start"], unique = true),
   ],
)
data class TDriveDto(
   @PrimaryKey
   val id: String,
   val personId: String,
   val carId: String,
   val start: Instant,
   val isCompleted: Boolean,
)

/*
 * Didaktik
 * Person und Car stehen über die Probefahrten in einer M:N-Beziehung. Eine
 * Person fährt mehrere Autos, ein Auto wird von mehreren Personen gefahren.
 * Eine solche Beziehung braucht eine eigene Tabelle mit zwei Fremdschlüsseln.
 *
 * TDrive enthält außerdem eigene Werte: Startzeit und Status. Aus der
 * Zuordnungstabelle wird so ein fachliches Objekt mit eigener ID.
 *
 * Der eindeutige Index verhindert nur exakt gleiche Startzeiten. Den Abstand
 * von 30 Minuten kann er nicht prüfen. Das übernimmt TDriveUcSave.
 *
 * Lernziele
 * - Sie können eine M:N-Beziehung mit einer eigenen Tabelle auflösen.
 * - Sie können die Grenzen eines eindeutigen Index nennen.
 */
