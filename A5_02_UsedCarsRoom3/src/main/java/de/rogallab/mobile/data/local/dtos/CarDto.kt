package de.rogallab.mobile.data.local.dtos

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

// personId zeigt auf den Verkäufer. Die Spalte darf null sein. Der Editor
// verlangt aber immer einen Verkäufer.
@Entity(
   tableName = "Car",
   foreignKeys = [
      ForeignKey(
         entity = PersonDto::class,
         parentColumns = ["id"],
         childColumns = ["personId"],
         onDelete = ForeignKey.RESTRICT,
      ),
   ],
   // Der Index beschleunigt die Suche nach den Autos eines Verkäufers.
   indices = [Index(value = ["personId"])],
)
data class CarDto(
   @PrimaryKey
   val id: String,
   val manufacturer: String,
   val model: String,
   val price: Int?,
   @ColumnInfo(defaultValue = "'[]'")
   val imagePaths: List<String> = emptyList(),
   val personId: String?,        // Verkäufer
)

/*
 * Didaktik
 * Person und Car stehen in einer 1:N-Beziehung. Eine Person verkauft mehrere
 * Autos, ein Auto hat höchstens einen Verkäufer. Der Fremdschlüssel steht
 * deshalb beim Auto.
 *
 * Die Datenbank prüft den Verweis bei jedem Write. Eine unbekannte personId
 * lehnt sie ab. RESTRICT schützt auch die andere Richtung. Eine Person lässt
 * sich nicht löschen, solange sie Autos verkauft.
 *
 * Solche Regeln gehören in die Datenbank. Dort gelten sie immer, auch wenn eine
 * Prüfung in der App fehlt.
 *
 * Lernziele
 * - Sie können eine 1:N-Beziehung mit einem Fremdschlüssel modellieren.
 * - Sie können die Wirkung von RESTRICT erklären.
 */
