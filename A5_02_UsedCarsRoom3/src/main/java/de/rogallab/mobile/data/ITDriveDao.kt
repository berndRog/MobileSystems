package de.rogallab.mobile.data

import androidx.room3.Dao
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
   // Leseabfragen für das TDriveReadModel
   // ─────────────────────────────────────────────────────────────

   // Liefert Probefahrten für die Liste mit Fahrer- und Fahrzeugnamen.
   // Ein INNER JOIN genügt, weil beide Fremdschlüssel Pflichtfelder sind.
   // Room beobachtet die Tabellen TDrive, Person und Car.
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
   // Einzelzugriff und Schreiboperationen für das TDriveRepository
   // ─────────────────────────────────────────────────────────────
   // Lädt den Datensatz zum Bearbeiten.
   @Query("""
      SELECT *
      FROM TDrive
      WHERE id = :testDriveId
      LIMIT 1
   """)
   suspend fun findById(testDriveId: String): TDriveDto?

   // Liefert alle Probefahrten eines Fahrzeugs für die Prüfung des Abstands.
   @Query("SELECT * FROM TDrive WHERE carId = :carId")
   suspend fun findByCarId(carId: String): List<TDriveDto>

   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(tDriveDto: TDriveDto): Long

   @Update
   suspend fun update(tDriveDto: TDriveDto): Int

   @Query("DELETE FROM TDrive WHERE id = :testDriveId")
   suspend fun deleteById(testDriveId: String): Int

   // ─────────────────────────────────────────────────────────────
   // Abfragen für SeedDatabase und Tests
   // ─────────────────────────────────────────────────────────────
   @Query("SELECT COUNT(*) FROM TDrive")
   suspend fun count(): Int

   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(tDriveDtos: List<TDriveDto>)

}
