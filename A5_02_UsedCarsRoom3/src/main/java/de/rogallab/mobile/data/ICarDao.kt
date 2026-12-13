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
   // Leseseite: Verwendung durch CarReadModel
   // ─────────────────────────────────────────────────────────────
   // CarsScreen: Alle Fahrzeuge einschließlich des vollständigen Verkäufernamens.
   // LEFT JOIN erhält auch Fahrzeuge ohne Verkäufer im Ergebnis.
   // Der Flow beobachtet beide Tabellen: Car und Person.
   @Query("""
      SELECT Car.*,
             TRIM(Person.firstName || ' ' || Person.lastName) AS sellerFullName
      FROM Car
      LEFT JOIN Person ON Person.id = Car.personId
      ORDER BY Car.manufacturer, Car.model
   """)
   fun observeAllWithSeller(): Flow<List<CarListRow>>

   // TDriveScreen: alle Fahrzeuge für das Fahrzeug-Auswahlfeld.
   @Query("""SELECT * FROM Car ORDER BY manufacturer, model""")
   fun observeAll(): Flow<List<CarDto>>

   // PersonScreen (Bottom Sheet): Von einem Verkäufer angebotene Fahrzeuge.
   @Query("""
      SELECT *
      FROM Car
      WHERE personId = :personId
      ORDER BY manufacturer, model
   """)
   suspend fun findByPersonId(personId: String): List<CarDto>

   // ─────────────────────────────────────────────────────────────
   // Schreibseite: Von CarRepository verwendet
   // ─────────────────────────────────────────────────────────────
   // Ein Aggregat zum Bearbeiten oder Löschen laden.
   @Query("""SELECT * FROM Car WHERE id = :carId LIMIT 1""")
   suspend fun findById(carId: String): CarDto?

   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(carDto: CarDto): Long

   @Update
   suspend fun update(carDto: CarDto): Int

   @Delete
   suspend fun delete(carDto: CarDto): Int


   // ─────────────────────────────────────────────────────────────
   // Infrastruktur: Verwendung durch SeedDatabase und Tests
   // ─────────────────────────────────────────────────────────────
   @Query("SELECT COUNT(*) FROM Car")
   suspend fun count(): Int

   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(carDtos: List<CarDto>)
}
