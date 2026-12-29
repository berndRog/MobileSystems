package de.rogallab.mobile.data.local.dtos

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "Person")
data class PersonDto(
   @PrimaryKey
   val id: String,
   val firstName: String,
   val lastName: String,
   val email: String?,
   val phone: String?,
   // Room speichert nur den Pfad. Die Datei liegt im privaten Verzeichnis.
   val imagePath: String?,
)

/*
 * Didaktik
 * PersonDto beschreibt eine Zeile der Tabelle Person. Die Annotationen von
 * Room bleiben so außerhalb der Entity Person.
 *
 * Die Autos einer Person stehen nicht in dieser Tabelle. Jedes Auto kennt
 * seinen Verkäufer. Die Liste entsteht erst durch eine Abfrage.
 *
 * Lernziele
 * - Sie können ein DTO von einer Entity der Domain unterscheiden.
 * - Sie können begründen, auf welcher Seite der Fremdschlüssel steht.
 */
