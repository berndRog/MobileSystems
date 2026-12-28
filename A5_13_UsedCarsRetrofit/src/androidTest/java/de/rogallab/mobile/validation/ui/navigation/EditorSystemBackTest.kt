package de.rogallab.mobile.validation.ui.navigation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.domain.readmodels.CarListItem
import de.rogallab.mobile.domain.readmodels.CarSelectItem
import de.rogallab.mobile.domain.readmodels.ICarReadModel
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.readmodels.PersonSelectItem
import de.rogallab.mobile.domain.readmodels.SellerCarItem
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavDisplay
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigationState
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigator
import de.rogallab.mobile.shared.ui.navigation.multiple.TopLevelKey
import de.rogallab.mobile.shared.ui.navigation.multiple.rememberMultiNavigationState
import de.rogallab.mobile.ui.cars.create_update.CarViewModel
import de.rogallab.mobile.ui.cars.create_update.comp.CarAdapter
import de.rogallab.mobile.ui.navigation.CarKey
import de.rogallab.mobile.ui.navigation.CarsKey
import de.rogallab.mobile.ui.navigation.PeopleKey
import de.rogallab.mobile.ui.navigation.PersonKey
import de.rogallab.mobile.ui.navigation.TDriveKey
import de.rogallab.mobile.ui.navigation.TDrivesKey
import de.rogallab.mobile.ui.navigation.topLevelKeys
import de.rogallab.mobile.ui.people.create_update.PersonViewModel
import de.rogallab.mobile.ui.people.create_update.comp.PersonAdapter
import de.rogallab.mobile.ui.tdrives.create_update.TDriveViewModel
import de.rogallab.mobile.ui.tdrives.create_update.comp.TDriveAdapter
import de.rogallab.mobile.ui.theme.AppTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.context.loadKoinModules
import org.koin.core.context.unloadKoinModules
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module

/**
 * Shows the real editors in a NavDisplay whose state the test can read.
 * AppNavigation keeps its navigation state private.
 */
@RunWith(AndroidJUnit4::class)
class EditorSystemBackTest {
   @get:Rule val compose = createComposeRule()

   private val _context = ApplicationProvider.getApplicationContext<android.content.Context>()
   private lateinit var _state: MultiNavigationState
   private lateinit var _navigator: MultiNavigator
   private var _cancelledCount = 0
   private val _overrides = module {
      single<IPersonRepository> { EmptyPeople }
      single<IPersonReadModel> { EmptyPeople }
      single<ICarRepository> { EmptyCars }
      single<ICarReadModel> { EmptyCars }
      single<ITDriveRepository> { EmptyTDrives }
   }

   @Before fun setUp() = loadKoinModules(_overrides)
   @After fun tearDown() = unloadKoinModules(_overrides)

   @Test fun systemBackInReadyPopsThePersonEditorWithCancel() =
      assertSystemBackPopsWithCancel(
         owner = PeopleKey,
         title = R.string.person_create,
         createKey = { PersonKey() },
      )

   @Test fun systemBackInReadyPopsTheCarEditorWithCancel() =
      assertSystemBackPopsWithCancel(
         owner = CarsKey,
         title = R.string.car_create_title,
         createKey = { CarKey() },
      )

   @Test fun systemBackInReadyPopsTheTestDriveEditorWithCancel() =
      assertSystemBackPopsWithCancel(
         owner = TDrivesKey,
         title = R.string.test_drive_create_title,
         createKey = { TDriveKey() },
      )

   private fun assertSystemBackPopsWithCancel(
      owner: TopLevelKey,
      title: Int,
      createKey: () -> NavKey,
   ) {
      // Given: an earlier visit ended with SAVE, and a new editor is ready.
      setContent()
      compose.runOnIdle {
         _navigator.selectTab(owner)
         val saved = createKey()
         assertTrue(_navigator.navigateTo(owner = owner, from = owner, destination = saved))
         assertTrue(_navigator.navigateBack(owner = owner, from = saved, reason = PopReason.SAVE))
         assertTrue(_navigator.navigateTo(owner = owner, from = owner, destination = createKey()))
         assertEquals(PopReason.SAVE, _state.popReason)
      }
      val text = _context.getString(title)
      compose.waitUntil(15_000) {
         compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithText(text).assertIsDisplayed()

      // When
      Espresso.pressBack()

      // Then: NavDisplay pops the visit without the Cancel intent.
      compose.onNodeWithText("List $owner").assertIsDisplayed()
      compose.runOnIdle {
         assertEquals(listOf(owner), _state.backStack)
         assertEquals(PopReason.CANCEL, _state.popReason)
         assertEquals(0, _cancelledCount)
      }
   }

   private fun setContent() = compose.setContent {
      _state = rememberMultiNavigationState(topLevelKeys = topLevelKeys)
      _navigator = remember(_state) { MultiNavigator(_state) }
      val snackbarHostState = remember { SnackbarHostState() }
      AppTheme {
         MultiNavDisplay(
            navState = _state,
            onSystemBack = _navigator::onSystemBack,
            animationDuration = 10,
         ) { owner ->
            entryProvider {
               entry<PeopleKey> { Text("List $it") }
               entry<CarsKey> { Text("List $it") }
               entry<TDrivesKey> { Text("List $it") }
               entry<PersonKey> { key ->
                  PersonAdapter(
                     viewModel = koinViewModel<PersonViewModel> { parametersOf(key.personId) },
                     snackbarHostState = snackbarHostState,
                     isActiveDestination = _state.isActive(owner = owner, key = key),
                     onSaved = {},
                     onCancelled = { _cancelledCount++ },
                     onError = {},
                     onNavigateToCar = {},
                  )
               }
               entry<CarKey> { key ->
                  CarAdapter(
                     viewModel = koinViewModel<CarViewModel> { parametersOf(key.carId) },
                     snackbarHostState = snackbarHostState,
                     isActiveDestination = _state.isActive(owner = owner, key = key),
                     onSaved = {},
                     onCancelled = { _cancelledCount++ },
                     onError = {},
                  )
               }
               entry<TDriveKey> { key ->
                  TDriveAdapter(
                     viewModel = koinViewModel<TDriveViewModel> { parametersOf(key.tDriveId) },
                     snackbarHostState = snackbarHostState,
                     isActiveDestination = _state.isActive(owner = owner, key = key),
                     onSaved = {},
                     onCancelled = { _cancelledCount++ },
                     onError = {},
                  )
               }
            }
         }
      }
   }

   // The offline runner has no network. New editors only read empty selections.
   private object EmptyPeople : IPersonRepository, IPersonReadModel {
      override suspend fun selectListItems() = Result.success(emptyList<PersonListItem>())
      override suspend fun selectSelectItems() = Result.success(emptyList<PersonSelectItem>())
      override suspend fun findById(id: String) = Result.success<Person?>(null)
      override suspend fun create(person: Person) = Result.success(Unit)
      override suspend fun update(person: Person) = Result.success(Unit)
      override suspend fun remove(id: String) = Result.success(Unit)
   }

   private object EmptyCars : ICarRepository, ICarReadModel {
      override suspend fun selectListItems() = Result.success(emptyList<CarListItem>())
      override suspend fun selectSelectItems() = Result.success(emptyList<CarSelectItem>())
      override suspend fun findBySellerId(sellerId: String) =
         Result.success(emptyList<SellerCarItem>())
      override suspend fun findById(id: String) = Result.success<Car?>(null)
      override suspend fun create(car: Car) = Result.success(Unit)
      override suspend fun update(car: Car) = Result.success(Unit)
      override suspend fun remove(id: String) = Result.success(Unit)
   }

   private object EmptyTDrives : ITDriveRepository {
      override suspend fun findById(id: String) = Result.success<TDrive?>(null)
      override suspend fun create(tDrive: TDrive) = Result.success(Unit)
      override suspend fun update(tDrive: TDrive) = Result.success(Unit)
      override suspend fun remove(id: String) = Result.success(Unit)
   }
}
