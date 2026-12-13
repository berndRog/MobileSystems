package de.rogallab.mobile.data

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import de.rogallab.mobile.data.local.dtos.CarDto
import de.rogallab.mobile.data.local.dtos.PersonDto
import kotlinx.coroutines.flow.Flow

@Dao
interface IPersonDao {

   // ─────────────────────────────────────────────────────────────
   // Leseseite: Verwendung durch PersonReadModel
   // ─────────────────────────────────────────────────────────────
   @Query("""SELECT * FROM Person ORDER BY lastName, firstName""")
   fun observeAll(): Flow<List<PersonDto>>

   // ─────────────────────────────────────────────────────────────
   // Schreibseite: Von PeopleRepository verwendet
   // ─────────────────────────────────────────────────────────────
   @Query("""SELECT * FROM Person WHERE id = :personId LIMIT 1""")
   suspend fun findById(personId: String): PersonDto?

   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(personDto: PersonDto): Long
   @Update
   suspend fun update(personDto: PersonDto): Int
   @Delete
   suspend fun delete(personDto: PersonDto): Int

   // ─────────────────────────────────────────────────────────────
   // Infrastruktur: Verwendung durch SeedDatabase und Tests
   // ─────────────────────────────────────────────────────────────
   @Query("SELECT COUNT(*) FROM Person")
   suspend fun count(): Int

   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(personDtos: List<PersonDto>)

   // Many-to-Many-Beziehung Person <-> Car über die Verbindungstabelle TDrive.
   @Query("""
      SELECT Person.*, Car.*
      FROM Person
      JOIN TDrive ON TDrive.personId = Person.id
      JOIN Car ON Car.id = TDrive.carId
      WHERE Person.id = :personId
   """)
   suspend fun findWithTestDriveCars(personId: String): Map<PersonDto, List<CarDto>>

   // One-to-Many-Beziehung Person -> Cars.
   // Room liefert eine Multimap zurück.
   @Query("""
      SELECT Person.*, Car.*
      FROM Person
      JOIN Car ON Car.personId = Person.id
      WHERE Person.id = :personId
   """)
   suspend fun findByIdWithCars(personId: String): Map<PersonDto, List<CarDto>>

}
