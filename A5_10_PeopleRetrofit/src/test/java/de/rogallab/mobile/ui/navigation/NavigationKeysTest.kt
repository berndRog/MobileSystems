package de.rogallab.mobile.ui.navigation

import android.app.Application
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Prüft die Wurzel des Backstacks und die Identität einzelner Editor-Visits.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class NavigationKeysTest {

   @Test fun rootKeySerializesWithoutUiData_andRestoresToTheSameObject() {
      // Der Root-Key enthält weder UI-Metadaten noch einen Auswahlindex.
      assertEquals("{}", Json.encodeToString(PeopleKey.serializer(), PeopleKey))
      assertSame(PeopleKey, Json.decodeFromString(PeopleKey.serializer(), "{}"))
   }

   @Test fun repeatedVisitsOfTheSamePersonHaveDifferentEntryIdentity() {
      assertNotEquals(PersonKey("p"), PersonKey("p"))
      // Auch Anlegeformulare ohne Personen-ID erhalten verschiedene
      // Visit-Identitäten.
      assertNotEquals(PersonKey(), PersonKey())
   }

   @Test fun serializedVisitRestoresPersonIdAndVisitId() {
      val key = PersonKey("p")
      val restored = Json.decodeFromString<PersonKey>(Json.encodeToString(key))
      assertEquals(key, restored)
      assertEquals(key.entryId, restored.entryId)
   }
}

/*
 * Didaktik und Lernziele
 *
 * Die Personenliste ist die einzige Wurzel, ohne Tab-Auswahl oder UI-Metadaten.
 * Der Root-Key wird leer serialisiert und zum selben Objekt restauriert.
 * Personen-ID und entryId überstehen die Serialisierung; jeder Besuch,
 * auch ein Anlegeformular, ist ein eigener Entry.
 */
