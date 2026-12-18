package de.rogallab.mobile.validation.ui.navigation

import de.rogallab.mobile.ui.navigation.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.AppTiming
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasClickAction
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.*
import de.rogallab.mobile.domain.repositories.*
import de.rogallab.mobile.domain.readmodels.*
import de.rogallab.mobile.shared.data.network.NetworkTimeoutException
import de.rogallab.mobile.ui.navigation.comp.AppNavigation
import de.rogallab.mobile.ui.theme.AppTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.loadKoinModules
import org.koin.core.context.unloadKoinModules
import org.koin.dsl.module
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
class AppNavigationTest {
   @get:Rule val compose = createComposeRule()
   private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
   private val people = People()
   private val cars = Cars()
   private val drives = Drives()
   private val overrides = module {
      single<IPersonRepository> { people }
      single<IPersonReadModel> { people }
      single<ICarRepository> { cars }
      single<ICarReadModel> { cars }
      single<ITDriveRepository> { drives }
      single<ITDriveReadModel> { drives }
      single { AppTiming(animationDuration = 10) }
   }

   @Before fun setUp() {
      loadKoinModules(overrides)
      compose.setContent { AppTheme { AppNavigation() } }
      awaitText("Test Person")
   }
   @After fun tearDown() { unloadKoinModules(overrides) }

   @Test fun successfulPersonSave_returnsToList_andSnackbarRemainsAboveFab() {
      compose.onNodeWithTag("peopleCreateFab").performClick()
      fillPerson()
      compose.onNodeWithText(context.getString(R.string.action_save), true).performScrollTo().assertIsEnabled().performClick()
      val message = context.getString(R.string.message_person_saved, "Anna Lena")
      awaitText(message)
      compose.onNodeWithText("Anna Lena").assertIsDisplayed()
      val snackbarBottom = compose.onNodeWithText(message).getUnclippedBoundsInRoot().bottom
      val fabTop = compose.onNodeWithTag("peopleCreateFab").getUnclippedBoundsInRoot().top
      assertTrue(snackbarBottom < fabTop)
      compose.runOnIdle { assertEquals("Anna Lena", people.created.single().fullName) }
   }

   @Test fun systemBack_cancelsPersonWithoutSaving() {
      compose.onNodeWithTag("peopleCreateFab").performClick()
      awaitText(context.getString(R.string.person_create))
      Espresso.pressBack()
      awaitText("Test Person")
      compose.runOnIdle {
         assertTrue(people.created.isEmpty())
      }
   }

   @Test fun systemBack_duringSaveDoesNotCancelOrPopTheEditor() {
      val gate = CompletableDeferred<Unit>()
      people.saveGate = gate
      compose.onNodeWithTag("peopleCreateFab").performClick()
      fillPerson()
      compose.onNodeWithText(context.getString(R.string.action_save), true).performScrollTo().assertIsEnabled().performClick()
      Espresso.pressBack()
      compose.onNodeWithText(context.getString(R.string.person_create)).assertIsDisplayed()
      gate.complete(Unit)
      awaitText("Anna Lena")
      compose.runOnIdle { assertEquals(1, people.created.size) }
   }

   @Test fun persistentNetworkFailure_isShownOnce_andRetryRestoresTheList() {
      val technical = "technical timeout details"
      compose.runOnIdle { people.rows.value = Result.failure(NetworkTimeoutException(technical)) }
      val message = context.getString(de.rogallab.mobile.shared.R.string.error_network_timeout)
      compose.onNode(hasText(context.getString(R.string.navigation_cars)) and hasClickAction()).performClick()
      compose.onNode(hasText(context.getString(R.string.navigation_people)) and hasClickAction()).performClick()
      awaitText(message)
      compose.onNodeWithText(technical).assertDoesNotExist()
      assertEquals(1, compose.onAllNodesWithText(message).fetchSemanticsNodes().size)
      compose.runOnIdle { people.rows.value = Result.success(listOf(people.initial)) }
      compose.onNodeWithText(context.getString(R.string.action_retry)).performClick()
      awaitText("Test Person")
      compose.onNodeWithText(message).assertDoesNotExist()
   }

   @Test fun carSellerSelection_andCancelUseTheSharedNavigationFlow() {
      compose.onNode(hasText(context.getString(R.string.navigation_cars)) and hasClickAction()).performClick()
      awaitText("Ford Focus")
      compose.onNodeWithTag("carsCreateFab").performClick()
      awaitText(context.getString(R.string.car_create_title))
      compose.onNodeWithContentDescription(context.getString(R.string.person_selection_open))
         .performScrollTo().performClick()
      awaitText("Person, Test")
      compose.onNodeWithText("Person, Test").performClick()
      compose.onNodeWithText(context.getString(R.string.action_cancel), true).performScrollTo().assertIsEnabled().performClick()
      awaitText("Ford Focus")
      compose.runOnIdle { assertTrue(cars.created.isEmpty()) }
   }

   @Test fun testDriveSelections_saveRequiredRelationships_andReturnToList() {
      compose.onNode(hasText(context.getString(R.string.navigation_test_drives)) and hasClickAction()).performClick()
      compose.onNodeWithTag("tDrivesCreateFab").performClick()
      awaitText(context.getString(R.string.test_drive_create_title))
      compose.onNodeWithContentDescription(context.getString(R.string.person_selection_open))
         .performScrollTo().performClick()
      awaitText("Person, Test")
      compose.onNodeWithText("Person, Test").performClick()
      compose.onNodeWithContentDescription(context.getString(R.string.car_selection_open))
         .performScrollTo().performClick()
      awaitText("Ford Focus")
      compose.onNodeWithText("Ford Focus").performClick()
      compose.onNodeWithText(context.getString(R.string.action_save), true).performScrollTo().assertIsEnabled().performClick()
      awaitText(context.getString(R.string.message_test_drive_saved))
      compose.runOnIdle {
         assertEquals("p1", drives.created.single().personId)
         assertEquals("c1", drives.created.single().carId)
      }
   }

   @Test fun reloadingThePeopleListKeepsItsScrollPosition() {
      val rows = (1..25).map { Person(id = "p$it", firstName = "Scroll", lastName = "Row $it") }
      compose.runOnIdle { people.rows.value = Result.success(rows) }
      compose.onNode(hasText(context.getString(R.string.navigation_cars)) and hasClickAction()).performClick()
      compose.onNode(hasText(context.getString(R.string.navigation_people)) and hasClickAction()).performClick()
      awaitText("Scroll Row 1")
      compose.onNode(hasScrollAction()).performScrollToIndex(16)
      compose.onNodeWithText("Scroll Row 17").assertIsDisplayed()

      compose.onNodeWithTag("peopleCreateFab").performClick()
      awaitText(context.getString(R.string.person_create))
      val reload = CompletableDeferred<Unit>()
      compose.runOnIdle { people.readGate = reload }
      compose.onNodeWithText(context.getString(R.string.action_cancel), true)
         .performScrollTo().assertIsEnabled().performClick()
      awaitText("Scroll Row 17")
      compose.onNodeWithText("Scroll Row 17").assertIsDisplayed()
      assertFalse(reload.isCompleted)

      reload.complete(Unit)
      compose.waitForIdle()
      compose.onNodeWithText("Scroll Row 17").assertIsDisplayed()
   }

   private fun fillPerson() {
      awaitText(context.getString(R.string.person_create))
      compose.onNodeWithText(context.getString(R.string.firstname)).performTextInput("Anna")
      compose.onNodeWithText(context.getString(R.string.lastname)).performTextInput("Lena")
      Espresso.closeSoftKeyboard()
   }
   private fun awaitText(text: String) {
      compose.waitUntil(15_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
   }

   private class People : IPersonRepository, IPersonReadModel {
      val initial = Person(id = "p1", firstName = "Test", lastName = "Person")
      val rows = MutableStateFlow(Result.success(listOf(initial)))
      val created = mutableListOf<Person>()
      var saveGate: CompletableDeferred<Unit>? = null
      var readGate: CompletableDeferred<Unit>? = null

      override suspend fun selectListItems(): Result<List<PersonListItem>> {
         readGate?.await()
         return rows.value.map { values -> values.map {
            PersonListItem(it.id, it.fullName, it.email, it.phone, it.imagePath)
         } }
      }
      override suspend fun selectSelectItems() = rows.value.map { values -> values.map {
         PersonSelectItem(it.id, "${it.lastName}, ${it.firstName}")
      } }
      override suspend fun findById(id: String) = Result.success(rows.value.getOrThrow().find { it.id == id })
      override suspend fun create(person: Person): Result<Unit> {
         saveGate?.await()
         created += person
         rows.value = Result.success(rows.value.getOrThrow() + person)
         return Result.success(Unit)
      }
      override suspend fun update(person: Person) = Result.success(Unit)
      override suspend fun remove(id: String): Result<Unit> {
         rows.value = Result.success(rows.value.getOrThrow().filterNot { it.id == id })
         return Result.success(Unit)
      }
   }

   private class Cars : ICarRepository, ICarReadModel {
      private val car = Car(id = "c1", manufacturer = "Ford", model = "Focus", personId = "p1")
      val created = mutableListOf<Car>()
      override suspend fun selectListItems() = Result.success(listOf(
         CarListItem(car.id, car.displayName, null, null, "Test Person")))
      override suspend fun selectSelectItems() = Result.success(listOf(CarSelectItem(car.id, car.displayName)))
      override suspend fun findBySellerId(sellerId: String) =
         Result.success(listOf(SellerCarItem(car.id, car.displayName, null, null)))
      override suspend fun findById(id: String) = Result.success(car.takeIf { it.id == id })
      override suspend fun create(car: Car): Result<Unit> { created += car; return Result.success(Unit) }
      override suspend fun update(car: Car) = Result.success(Unit)
      override suspend fun remove(id: String) = Result.success(Unit)
   }

   private class Drives : ITDriveRepository, ITDriveReadModel {
      val created = mutableListOf<TDrive>()
      private val rows = MutableStateFlow(emptyList<TDrive>())
      override suspend fun selectListItems() = Result.success(rows.value.map {
         TDriveListItem(it.id, "Test Person", "Ford Focus", it.start, it.isCompleted)
      })
      override suspend fun findById(id: String) = Result.success(rows.value.find { it.id == id })
      override suspend fun create(tDrive: TDrive): Result<Unit> {
         created += tDrive
         rows.value = rows.value + tDrive
         return Result.success(Unit)
      }
      override suspend fun update(tDrive: TDrive) = Result.success(Unit)
      override suspend fun remove(id: String) = Result.success(Unit)
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Navigation 3, echte Ressourcen und Compose-Adapter werden mit kontrollierten Daten geprüft.
 * - System-Back durchläuft Cancel und respektiert einen laufenden Save.
 * - Persistente Ladefehler stehen einmal im Screen und verschwinden nach Retry.
 * - Auswahlprojektionen liefern Pflichtbeziehungen ohne laufende REST-API.
 */
