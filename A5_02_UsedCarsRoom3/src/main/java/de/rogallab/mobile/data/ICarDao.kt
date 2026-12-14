package de.rogallab.mobile.data

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import de.rogallab.mobile.data.local.dtos.CarDto
import de.rogallab.mobile.data.readmodels.CarListRow
import kotlinx.coroutines.flow.Flow

@Dao
interface ICarDao {

   // ─────────────────────────────────────────────────────────────
   // Leseabfragen für das CarReadModel
   // ─────────────────────────────────────────────────────────────
   // Liefert Fahrzeuge für die Liste einschließlich des Namens des Verkäufers.
   // Der LEFT JOIN erhält die Fahrzeugzeile auch ohne passenden
   // Verkäuferdatensatz.
   // Room beobachtet beide Tabellen, Car und Person.
   @Query("""
      SELECT Car.*,
             TRIM(Person.firstName || ' ' || Person.lastName) AS sellerFullName
      FROM Car
      LEFT JOIN Person ON Person.id = Car.personId
      ORDER BY Car.manufacturer, Car.model
   """)
   fun observeAllWithSeller(): Flow<List<CarListRow>>

   // Liefert die Fahrzeuge für das Auswahlfeld der Probefahrt.
   @Query("""SELECT * FROM Car ORDER BY manufacturer, model""")
   fun observeAll(): Flow<List<CarDto>>

   // Liefert die Fahrzeuge eines Verkäufers für das Bottom Sheet der Person.
   @Query("""
      SELECT *
      FROM Car
      WHERE personId = :personId
      ORDER BY manufacturer, model
   """)
   suspend fun findByPersonId(personId: String): List<CarDto>

   // ─────────────────────────────────────────────────────────────
   // Einzelzugriff und Schreiboperationen für das CarRepository
   // ─────────────────────────────────────────────────────────────
   // Lädt den Datensatz zum Bearbeiten oder Löschen.
   @Query("""SELECT * FROM Car WHERE id = :carId LIMIT 1""")
   suspend fun findById(carId: String): CarDto?

   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(carDto: CarDto): Long

   @Update
   suspend fun update(carDto: CarDto): Int

   @Delete
   suspend fun delete(carDto: CarDto): Int


   // ─────────────────────────────────────────────────────────────
   // Abfragen für SeedDatabase und Tests
   // ─────────────────────────────────────────────────────────────
   @Query("SELECT COUNT(*) FROM Car")
   suspend fun count(): Int

   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(carDtos: List<CarDto>)
}
