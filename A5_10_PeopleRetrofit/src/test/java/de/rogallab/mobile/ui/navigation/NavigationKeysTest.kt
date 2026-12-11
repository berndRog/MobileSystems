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

/** App-specific keys of the people app (A5_10). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class NavigationKeysTest {

   @Test fun peopleIsTheOnlyAndStartTab() {
      assertEquals(listOf(PeopleKey), topLevelKeys)
   }

   @Test fun topLevelKeySerializesWithoutUiData_andRestoresToTheSameObject() {
      // Icon and label are getters without backing fields: nothing is serialized.
      assertEquals("{}", Json.encodeToString(PeopleKey.serializer(), PeopleKey))
      assertSame(PeopleKey, Json.decodeFromString(PeopleKey.serializer(), "{}"))
   }

   @Test fun repeatedVisitsOfTheSamePersonHaveDifferentEntryIdentity() {
      assertNotEquals(PersonKey("p"), PersonKey("p"))
      // Create forms (id = null) are distinct visits as well.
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
 * Die Personenliste ist der einzige Tab und damit die Startseite.
 * Der Top-Level-Key wird leer serialisiert und zum selben Objekt.
 * Personen-ID und entryId überstehen die Serialisierung; jeder Besuch,
 * auch ein Anlegeformular, ist ein eigener Entry.
 */
