package de.rogallab.mobile.shared.ui.navigation.multiple

import de.rogallab.mobile.shared.ui.navigation.PopReason
import androidx.compose.runtime.MutableState
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavKeySerializer
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import android.app.Application
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class RememberNavKeyTest {
   @get:Rule val compose = createComposeRule()

   private val serializer = TopLevelKeyStateSerializer(topLevelKeys)

   @Test fun allThreeTopLevelKeysRoundTripThroughTheProductionSavedStateSerializer() {
      for (key in topLevelKeys) {
         val saved = encodeToSavedState(serializer, key)
         assertSame(key, decodeFromSavedState(serializer, saved))
         // JSON enthält den konkreten Klassennamen. Anschließend prüfen wir
         // die Rückwandlung in denselben Key.
         val json = Json.encodeToString(serializer, key)
         assertTrue(json.contains(key.javaClass.name))
         assertFalse(json.contains("index", ignoreCase = true))
         assertSame(key, Json.decodeFromString(serializer, json))
      }
   }

   @Test fun aRestoredDetailKeyFallsBackToTheStartDestination() {
      val detail = DetailKey(id = "car")
      val saved = encodeToSavedState(NavKeySerializer<NavKey>(), detail)
      assertSame(topLevelKeys.first(), decodeFromSavedState(serializer, saved))
   }

   @Test fun selectedPeopleKeySurvivesActualSaveableStateRestore() {
      assertSelectionRestores(initial = ThirdKey, selected = FirstKey)
   }

   @Test fun selectedCarsKeySurvivesActualSaveableStateRestore() {
      assertSelectionRestores(initial = FirstKey, selected = SecondKey)
   }

   @Test fun selectedTestDrivesKeySurvivesActualSaveableStateRestore() {
      assertSelectionRestores(initial = SecondKey, selected = ThirdKey)
   }

   private fun assertSelectionRestores(
      initial: TopLevelKey,
      selected: TopLevelKey,
   ) {
      val restoration = StateRestorationTester(compose)
      lateinit var selection: MutableState<TopLevelKey>
      restoration.setContent { selection = rememberNavKey(initialKey = initial, topLevelKeys = topLevelKeys) }
      compose.runOnIdle {
         assertSame(initial, selection.value)
         selection.value = selected
      }
      lateinit var original: MutableState<TopLevelKey>
      compose.runOnIdle { original = selection }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(original, selection)
         assertSame(selected, selection.value)
      }
   }

   @Test fun anUnconfiguredReadableTopLevelKeyFallsBackToTheFirstConfiguredKey() {
      val serializer = TopLevelKeyStateSerializer(listOf(FirstKey, SecondKey))
      val saved = encodeToSavedState(NavKeySerializer<NavKey>(), ThirdKey)
      assertSame(FirstKey, decodeFromSavedState(serializer, saved))
   }

   @Test fun malformedSavedSelectionIsNotSilentlyReplaced() {
      val decoded = runCatching {
         Json.decodeFromString(TopLevelKeyStateSerializer(topLevelKeys), "{")
      }
      assertTrue(
         "Expected a SerializationException but got $decoded",
         decoded.exceptionOrNull() is SerializationException,
      )
   }

   @Test fun emptyConfigurationIsRejected() {
      assertThrows(IllegalArgumentException::class.java) {
         compose.setContent { rememberMultiNavigationState(topLevelKeys = emptyList()) }
      }
   }

   @Test fun duplicateConfigurationIsRejected() {
      assertThrows(IllegalArgumentException::class.java) {
         compose.setContent { rememberMultiNavigationState(topLevelKeys = listOf(FirstKey, FirstKey)) }
      }
   }

   @Test fun changedStaticConfigurationIsRejected() {
      val keys = androidx.compose.runtime.mutableStateOf(topLevelKeys)
      compose.setContent { rememberMultiNavigationState(topLevelKeys = keys.value) }
      compose.runOnIdle { keys.value = listOf(FirstKey, SecondKey) }
      assertThrows(IllegalArgumentException::class.java) { compose.waitForIdle() }
   }

}

/*
 * Didaktik und Lernziele
 *
 * Alle drei Top-Level-Keys durchlaufen den produktiven Serializer.
 * StateRestorationTester stellt die Auswahl in einer neuen State-Instanz
 * wieder her. Der Test prüft auch den Rückfall zur Startdestination
 * bei einem unbekannten Key. Die Wiederherstellung der Backstacks prüft
 * MultiNavigationRestorationTest.
 */
