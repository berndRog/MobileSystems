package de.rogallab.mobile.data

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import de.rogallab.mobile.data.local.dtos.TDriveDto
import de.rogallab.mobile.data.readmodels.TDriveListRow
import kotlinx.coroutines.flow.Flow

@Dao
interface ITDriveDao {
   // ─────────────────────────────────────────────────────────────
   // Leseseite: Verwendung durch TDriveReadModel
   // ─────────────────────────────────────────────────────────────

   // TDrivesScreen: alle Probefahrten einschließlich Fahrer- und Fahrzeugnamen.
   // INNER JOIN genügt: Beide Foreign Keys sind erforderlich.
   // Der Flow beobachtet TDrive, Person und Car.
   @Query("""
      SELECT TDrive.*,
             TRIM(Person.firstName || ' ' || Person.lastName) AS driverFullName,
             TRIM(Car.manufacturer || ' ' || Car.model)       AS carDisplayName
      FROM TDrive
      JOIN Person ON Person.id = TDrive.personId
      JOIN Car    ON Car.id    = TDrive.carId
      ORDER BY TDrive.isCompleted, TDrive.start
   """)
   fun observeAllWithDriverAndCar(): Flow<List<TDriveListRow>>

   // ─────────────────────────────────────────────────────────────
   // Schreibseite: Von TDriveRepository verwendet
   // ─────────────────────────────────────────────────────────────
   // Ein Aggregat zum Bearbeiten oder Löschen laden.
   @Query("""
      SELECT *
      FROM TDrive
      WHERE id = :testDriveId
      LIMIT 1
   """)
   suspend fun findById(testDriveId: String): TDriveDto?

   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(tDriveDto: TDriveDto): Long

   @Update
   suspend fun update(tDriveDto: TDriveDto): Int

   @Delete
   suspend fun delete(tDriveDto: TDriveDto): Int

   // ─────────────────────────────────────────────────────────────
   // Infrastruktur: Verwendung durch SeedDatabase und Tests
   // ─────────────────────────────────────────────────────────────
   @Query("SELECT COUNT(*) FROM TDrive")
   suspend fun count(): Int

   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(tDriveDtos: List<TDriveDto>)

}
