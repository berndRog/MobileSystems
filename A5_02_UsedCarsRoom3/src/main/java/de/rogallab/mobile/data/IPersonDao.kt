package de.rogallab.mobile.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import de.rogallab.mobile.data.local.dtos.CarDto
import de.rogallab.mobile.data.local.dtos.PersonDto
import kotlinx.coroutines.flow.Flow

@Dao
interface IPersonDao {
   // Room sendet nach jedem Write eine neue Liste.
   @Query("SELECT * FROM Person ORDER BY lastName, firstName")
   fun observeAll(): Flow<List<PersonDto>>

   @Query("SELECT * FROM Person WHERE id = :personId LIMIT 1")
   suspend fun findById(personId: String): PersonDto?

   // ABORT schützt eine vorhandene Person mit derselben ID.
   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(personDto: PersonDto): Long

   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(personDtos: List<PersonDto>)

   @Update
   suspend fun update(personDto: PersonDto): Int

   @Query("DELETE FROM Person WHERE id = :personId")
   suspend fun deleteById(personId: String): Int

   @Query("SELECT COUNT(*) FROM Person")
   suspend fun count(): Int

   // Autos, die eine Person Probe gefahren hat. Der Weg führt über TDrive.
   @Query("""
      SELECT Person.*, Car.*
      FROM Person
      JOIN TDrive ON TDrive.personId = Person.id
      JOIN Car ON Car.id = TDrive.carId
      WHERE Person.id = :personId
   """)
   suspend fun findWithTestDriveCars(personId: String): Map<PersonDto, List<CarDto>>

   // Autos, die eine Person verkauft. Car verweist direkt auf den Verkäufer.
   @Query("""
      SELECT Person.*, Car.*
      FROM Person
      JOIN Car ON Car.personId = Person.id
      WHERE Person.id = :personId
   """)
   suspend fun findByIdWithCars(personId: String): Map<PersonDto, List<CarDto>>
}

/*
 * Didaktik
 * Das DAO beschreibt den Zugriff auf die Tabelle. Room erzeugt die
 * Implementierung und prüft das SQL schon beim Kompilieren.
 *
 * Es gibt zwei Arten von Zugriffen. observeAll liefert einen Flow und damit
 * immer wieder neue Listen. Eine suspendierende Funktion liefert genau ein
 * Ergebnis. Für eine sichtbare Liste passt der Flow, für das Laden einer
 * Person der Einzelzugriff.
 *
 * update und deleteById geben die Zahl der betroffenen Zeilen zurück. Das
 * Repository erkennt daran, ob ein Write gewirkt hat.
 *
 * Die beiden JOINs am Ende beantworten zwei verschiedene Fragen. Welche Autos
 * verkauft Ada? Welche Autos hat Ada Probe gefahren? Die erste Antwort steht in
 * Car.personId, die zweite in TDrive.personId.
 *
 * Das Ergebnis eines JOIN hat je Auto eine Zeile. Die Person kommt darin
 * mehrfach vor. Room fasst diese Zeilen zu einer Map zusammen: ein Schlüssel
 * für die Person, dazu die Liste der Autos.
 *
 * Lernziele
 * - Sie können für eine Abfrage zwischen Flow und suspend wählen.
 * - Sie können das Ergebnis eines Write auswerten.
 * - Sie können eine 1:N- und eine M:N-Beziehung mit einem JOIN abfragen.
 */
