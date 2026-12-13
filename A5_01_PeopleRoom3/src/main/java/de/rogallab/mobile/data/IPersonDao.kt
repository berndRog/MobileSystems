package de.rogallab.mobile.data

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import de.rogallab.mobile.data.local.dtos.PersonDto
import kotlinx.coroutines.flow.Flow

/**
 * Room access to Person rows. SQL types remain confined to the Data layer.
 * observeAll supplies the read model; single-row access and writes serve the repository.
 */
@Dao
interface IPersonDao {


   // ─────────────────────────────────────────────────────────────
   // Read side: PersonReadModel observes the complete, name-sorted table.
   // ─────────────────────────────────────────────────────────────
   @Query("""
      SELECT *
      FROM Person
      ORDER BY lastName, firstName
   """)
   // Room reruns this query after relevant table changes while the Flow is collected.
   fun observeAll(): Flow<List<PersonDto>>

   // A missing id is represented by null, not by a database exception.
   @Query("""
      SELECT *
      FROM Person
      WHERE id = :personId
      LIMIT 1
   """)
   suspend fun findById(personId: String): PersonDto?


   // ABORT rejects duplicate primary keys; the returned row id is checked by the repository.
   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(personDto: PersonDto): Long

   // Bulk insertion is a separate DAO operation from the creation callback's bound SQL.
   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(personDtos: List<PersonDto>)

   // Affected-row counts let the repository detect writes to missing targets.
   @Update
   suspend fun update(personDto: PersonDto): Int
   @Delete
   suspend fun delete(personDto: PersonDto): Int


   // Return the current row count; opening an empty database does not itself reseed it.
   @Query("SELECT COUNT(*) FROM Person")
   suspend fun count(): Int

}

/*
 * Didaktik und Lernziele
 *
 * Das DAO beschreibt SQL-Zugriffe; Room erzeugt ihre Implementierung über KSP.
 * observeAll() liefert reaktive Abfrageergebnisse für das ReadModel. findById()
 * liefert einen optionalen Datensatz für Repository-Operationen.
 * Insert-, Update- und Delete-Rückgabewerte ermöglichen eine Prüfung des
 * Schreibergebnisses außerhalb der UI. Die Sortierung erfolgt bereits in SQL.
 */
