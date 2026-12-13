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
 * Room-Zugriff auf Person-Zeilen. SQL-Typen bleiben in der Data-Schicht.
 * observeAll versorgt das ReadModel; Einzelabrufe und Schreibzugriffe dienen dem Repository.
 */
@Dao
interface IPersonDao {


   // ─────────────────────────────────────────────────────────────
   // Leseseite: PersonReadModel beobachtet die vollständige, nach Namen sortierte Tabelle.
   // ─────────────────────────────────────────────────────────────
   @Query("""
      SELECT *
      FROM Person
      ORDER BY lastName, firstName
   """)
   // Room führt diese Abfrage bei relevanten Tabellenänderungen während der Flow-Collection erneut aus.
   fun observeAll(): Flow<List<PersonDto>>

   // Eine fehlende ID wird durch null dargestellt, nicht durch eine Datenbank-Exception.
   @Query("""
      SELECT *
      FROM Person
      WHERE id = :personId
      LIMIT 1
   """)
   suspend fun findById(personId: String): PersonDto?


   // ABORT weist doppelte Primärschlüssel ab; das Repository prüft die zurückgegebene Zeilen-ID.
   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(personDto: PersonDto): Long

   // Der Bulk-Insert des DAO ist getrennt vom gebundenen SQL des Erstellungs-Callbacks.
   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(personDtos: List<PersonDto>)

   // Die Anzahl betroffener Zeilen lässt das Repository Schreibzugriffe auf fehlende Ziele erkennen.
   @Update
   suspend fun update(personDto: PersonDto): Int
   @Delete
   suspend fun delete(personDto: PersonDto): Int


   // Aktuelle Zeilenanzahl liefern; das Öffnen einer leeren Datenbank löst allein kein Seeding aus.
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
