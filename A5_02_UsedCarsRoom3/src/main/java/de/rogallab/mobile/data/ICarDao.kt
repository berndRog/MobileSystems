package de.rogallab.mobile.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import de.rogallab.mobile.data.local.dtos.CarDto
import de.rogallab.mobile.data.readmodels.CarListRow
import kotlinx.coroutines.flow.Flow

@Dao
interface ICarDao {

   // Lesen für das CarReadModel

   // Autos mit dem Namen des Verkäufers. Der LEFT JOIN behält auch ein Auto
   // ohne Verkäufer. Room beobachtet beide Tabellen.
   @Query("""
      SELECT Car.*,
             TRIM(Person.firstName || ' ' || Person.lastName) AS sellerFullName
      FROM Car
      LEFT JOIN Person ON Person.id = Car.personId
      ORDER BY Car.manufacturer, Car.model
   """)
   fun observeAllWithSeller(): Flow<List<CarListRow>>

   // Autos für die Auswahl in der Probefahrt
   @Query("""SELECT * FROM Car ORDER BY manufacturer, model""")
   fun observeAll(): Flow<List<CarDto>>

   // Autos eines Verkäufers für das Bottom Sheet der Person
   @Query("""
      SELECT *
      FROM Car
      WHERE personId = :personId
      ORDER BY manufacturer, model
   """)
   suspend fun findByPersonId(personId: String): List<CarDto>

   // Laden und Schreiben für das CarRepository
   @Query("""SELECT * FROM Car WHERE id = :carId LIMIT 1""")
   suspend fun findById(carId: String): CarDto?

   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(carDto: CarDto): Long

   @Update
   suspend fun update(carDto: CarDto): Int

   @Query("DELETE FROM Car WHERE id = :carId")
   suspend fun deleteById(carId: String): Int


   // Die folgenden Funktionen verwenden nur die Tests.
   @Query("SELECT COUNT(*) FROM Car")
   suspend fun count(): Int

   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(carDtos: List<CarDto>)
}

/*
 * Didaktik
 * Die Liste zeigt zu jedem Auto den Namen des Verkäufers. Der Name steht in
 * einer anderen Tabelle. Ein JOIN holt beides in einer Abfrage. Ohne JOIN
 * müsste die App für jedes Auto eine weitere Abfrage starten.
 *
 * Ein JOIN liefert nur Zeilen, die in beiden Tabellen einen Partner haben. Ein
 * LEFT JOIN behält alle Zeilen der linken Tabelle. Fehlt der Verkäufer, ist
 * sein Name null.
 *
 * Room beobachtet alle Tabellen der Abfrage. Ändert sich der Name einer Person,
 * erhält auch die Liste der Autos neue Werte.
 *
 * Lernziele
 * - Sie können zwischen JOIN und LEFT JOIN wählen.
 * - Sie können begründen, warum ein JOIN besser ist als viele Einzelabfragen.
 */
