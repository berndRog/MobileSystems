package de.rogallab.mobile.peopledata.data.local

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import de.rogallab.mobile.peopledata.data.local.dtos.PersonDto
import kotlinx.coroutines.flow.Flow

/**
 * Room-DAO für die Tabelle Person. Leseabfragen liefern PersonDto, Änderungen
 * werden über den Primärschlüssel zugeordnet.
 */
@Dao
interface IPersonDao {
   // LESEZUGRIFFE ---------------------------------------
   /**
    * Beobachtet die Personenliste und liefert sie nach Vornamen sortiert. Room
    * führt die Abfrage erneut aus, wenn die Tabelle Person invalidiert wird.
    */
   @Query("SELECT * FROM Person ORDER BY firstName")
   fun observeAll(): Flow<List<PersonDto>>

   @Query("SELECT * FROM Person WHERE id = :personId")
   suspend fun findById(personId: String): PersonDto?

   @Query("SELECT COUNT(*) FROM Person")
   suspend fun count(): Int

   // SCHREIBZUGRIFFE ------------------------------------
   /**
    * Fügt einen Datensatz ein. Bei einem Konflikt bricht Room den Insert ab.
    */
   @Insert(onConflict = OnConflictStrategy.Companion.ABORT)
   suspend fun insert(personDto: PersonDto)

   @Update
   suspend fun update(personDto: PersonDto)

   @Delete
   suspend fun delete(personDto: PersonDto)
}