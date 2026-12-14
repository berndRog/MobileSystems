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
 * Stellt Room-Abfragen für die Tabelle Person bereit.
 * Die Listenabfrage dient dem ReadModel. Einzelzugriffe und Schreiboperationen
 * verwendet das Repository.
 */
@Dao
interface IPersonDao {


   // ─────────────────────────────────────────────────────────────
   // Das PersonReadModel beobachtet die nach Namen sortierte Personenliste.
   // ─────────────────────────────────────────────────────────────
   @Query("""
      SELECT *
      FROM Person
      ORDER BY lastName, firstName
   """)
   // Solange der Flow gesammelt wird, führt Room die Abfrage nach relevanten
   // Tabellenänderungen erneut aus.
   fun observeAll(): Flow<List<PersonDto>>

   // Findet Room zur ID keine Zeile, liefert die Abfrage null.
   @Query("""
      SELECT *
      FROM Person
      WHERE id = :personId
      LIMIT 1
   """)
   suspend fun findById(personId: String): PersonDto?


   // ABORT weist doppelte Primärschlüssel ab. Das Repository prüft
   // die zurückgegebene Zeilen-ID.
   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(personDto: PersonDto): Long

   // Dieser Sammel-Insert ist vom vorbereiteten SQL-Statement
   // im Erstellungs-Callback getrennt.
   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(personDtos: List<PersonDto>)

   // Die Zeilenzahl zeigt dem Repository, ob die vorgesehene Änderung
   // einen Datensatz erreicht hat.
   @Update
   suspend fun update(personDto: PersonDto): Int
   @Delete
   suspend fun delete(personDto: PersonDto): Int


   // Gibt die aktuelle Zeilenzahl zurück. Eine leere, bereits erstellte
   // Datenbank bleibt beim Öffnen leer.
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
