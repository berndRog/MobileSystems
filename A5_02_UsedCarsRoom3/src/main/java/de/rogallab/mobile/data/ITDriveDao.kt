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
   // Lesen für das TDriveReadModel

   // Probefahrten mit den Namen von Fahrer und Auto. Beide Fremdschlüssel
   // sind Pflichtfelder. Deshalb genügt ein JOIN ohne LEFT.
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

   // Laden und Schreiben für das TDriveRepository
   @Query("""
      SELECT *
      FROM TDrive
      WHERE id = :testDriveId
      LIMIT 1
   """)
   suspend fun findById(testDriveId: String): TDriveDto?

   // TDriveUcSave prüft damit den Abstand zwischen zwei Probefahrten.
   @Query("SELECT * FROM TDrive WHERE carId = :carId")
   suspend fun findByCarId(carId: String): List<TDriveDto>

   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(tDriveDto: TDriveDto): Long

   @Update
   suspend fun update(tDriveDto: TDriveDto): Int

   @Query("DELETE FROM TDrive WHERE id = :testDriveId")
   suspend fun deleteById(testDriveId: String): Int

   // Die folgenden Funktionen verwenden nur die Tests.
   @Query("SELECT COUNT(*) FROM TDrive")
   suspend fun count(): Int

   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(tDriveDtos: List<TDriveDto>)

}
