package de.rogallab.mobile.validation.ui.navigation

import de.rogallab.mobile.ui.navigation.*
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.isEnabled
import android.content.Context
import android.graphics.Bitmap
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationSource
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.onAllNodesWithTag
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.di.effectModule
import de.rogallab.mobile.di.peopleEffectQualifier
import de.rogallab.mobile.di.personEffectQualifier
import de.rogallab.mobile.di.carsEffectQualifier
import de.rogallab.mobile.di.carEffectQualifier
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.cars.create_update.CarEditorMode
import de.rogallab.mobile.ui.people.create_update.PersonEditorMode
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.create_update.PersonEffect
import de.rogallab.mobile.ui.cars.list.CarsEffect
import de.rogallab.mobile.ui.cars.create_update.CarEffect
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.onParent
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.domain.readmodels.CarListItem
import de.rogallab.mobile.domain.readmodels.CarSelectItem
import de.rogallab.mobile.domain.readmodels.ICarReadModel
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.ITDriveReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.readmodels.PersonSelectItem
import de.rogallab.mobile.domain.readmodels.SellerCarItem
import de.rogallab.mobile.domain.readmodels.TDriveListItem
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.ui.cars.create_update.CarIntent
import de.rogallab.mobile.ui.cars.create_update.CarViewModel
import de.rogallab.mobile.ui.common.DateTimeText
import de.rogallab.mobile.ui.navigation.comp.AppNavigation
import de.rogallab.mobile.ui.people.create_update.PersonIntent
import de.rogallab.mobile.ui.people.create_update.PersonViewModel
import de.rogallab.mobile.ui.theme.AppTheme
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.abs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.loadKoinModules
import org.koin.core.context.unloadKoinModules
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import kotlin.time.Instant

/**
 * Tests navigation, adapters, ViewModels and the use case with isolated data
 * access. Controlled fakes replace the app database and external camera or
 * gallery apps.
 */
@RunWith(AndroidJUnit4::class)
class AppNavigationLayoutTest {
   @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
   @get:Rule val testName = org.junit.rules.TestName()
   private val _context = ApplicationProvider.getApplicationContext<Context>()
   private val _data = LayoutData()
   private lateinit var _rootView: View
   private lateinit var _imeSnapshot: () -> ImeLayout

   private data class ImeLayout(
      val visible: Boolean,
      val current: Int,
      val source: Int,
      val target: Int,
      val viewportBottom: Int,
   )
   private val _peopleEffects = EffectDelegate<PeopleEffect>()
   private val _carsEffects = EffectDelegate<CarsEffect>()
   private val _personEffects = mutableListOf<EffectDelegate<PersonEffect>>()
   private val _carEffects = mutableListOf<EffectDelegate<CarEffect>>()
   private val _overrides = module {
      factory<EffectDelegate<PeopleEffect>>(peopleEffectQualifier) { _peopleEffects }
      factory<EffectDelegate<CarsEffect>>(carsEffectQualifier) { _carsEffects }
      factory<EffectDelegate<PersonEffect>>(personEffectQualifier) {
         EffectDelegate<PersonEffect>().also { _personEffects += it }
      }
      factory<EffectDelegate<CarEffect>>(carEffectQualifier) {
         EffectDelegate<CarEffect>().also { _carEffects += it }
      }
      single<IPersonRepository> { _data.personRepository }
      single<ICarRepository> { _data.carRepository }
      single<ITDriveRepository> { _data.tDriveRepository }
      single<IPersonReadModel> { _data.personReadModel }
      single<ICarReadModel> { _data.carReadModel }
      single<ITDriveReadModel> { _data.tDriveReadModel }
      single { AppTiming(delayRead = 0, delayWrite = 0,
         animationDuration = if (testName.methodName.startsWith("oldPerson") ||
            testName.methodName.startsWith("lateCar")) 600 else 10) }
   }

   private data class Section(
      val navigation: Int, val listTitle: Int, val createTitle: Int,
      val editTitle: Int, val row: String, val field: Int,
      val loadError: Int, val fabTag: String, val entityId: String,
   )

   private val _sections get() = listOf(
      Section(R.string.navigation_people, R.string.people_list, R.string.person_create,
         R.string.person_update, "Test Person", R.string.firstname,
         R.string.error_person_load, "peopleCreateFab", "person"),
      Section(R.string.navigation_cars, R.string.cars_list, R.string.car_create,
         R.string.car_update, "Test Car", R.string.manufacturer,
         R.string.error_car_load, "carsCreateFab", "car"),
      Section(R.string.navigation_tdrives, R.string.tdrives_list, R.string.tdrive_create,
         R.string.tdrive_update,
         _context.getString(R.string.tdrive_card_title, "Test Person", "Test Car"),
         R.string.start, R.string.error_tdrive_load, "tDrivesCreateFab", "drive"),
   )

   @Before fun setUp() {
      loadKoinModules(_overrides)
      compose.runOnUiThread {
         // The test host uses the window settings of MainActivity and keeps its
         // isolated content.
         compose.activity.enableEdgeToEdge()
         compose.activity.window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
      }
      compose.setContent {
         _rootView = LocalView.current
         val density = LocalDensity.current
         val ime = WindowInsets.ime
         val source = WindowInsets.imeAnimationSource
         val target = WindowInsets.imeAnimationTarget
         _imeSnapshot = {
            val windowInsets = ViewCompat.getRootWindowInsets(_rootView)
            val systemBottom = windowInsets?.getInsets(WindowInsetsCompat.Type.systemBars())?.bottom ?: 0
            val current = ime.getBottom(density)
            ImeLayout(
               visible = windowInsets?.isVisible(WindowInsetsCompat.Type.ime()) == true,
               current = current,
               source = source.getBottom(density),
               target = target.getBottom(density),
               viewportBottom = _rootView.height - maxOf(systemBottom, current),
            )
         }
         CompositionLocalProvider(LocalAccessibilityManager provides null) {
            AppTheme { AppNavigation() }
         }
      }
      awaitText("Test Person")
   }

   @After fun tearDown() {
      unloadKoinModules(_overrides)
      // Unloading also removes the replaced definitions. Later test classes in
      // the same process need the original ones.
      loadKoinModules(listOf(appModule(), effectModule()))
   }

   @Test fun systemBackCancelsCreateFormsInAllSections() {
      _sections.forEach { section ->
         select(section)
         compose.onNodeWithTag(section.fabTag).performClick()
         awaitText(text(section.createTitle))
         Espresso.pressBack()
         awaitText(section.row)
         assertListGeometry(section)
      }
      compose.runOnIdle { assertEquals(0, _data.writeCount) }
   }

   @Test fun predictiveBackCanBeCancelledAndCompletedInAllSections() {
      val edge = ViewCompat.getRootWindowInsets(_rootView)
         ?.getInsets(WindowInsetsCompat.Type.systemGestures())?.left ?: 0
      org.junit.Assume.assumeTrue("Predictive Back requires gesture navigation on the device", edge > 0)
      _sections.forEach { section ->
         select(section)
         compose.onNodeWithTag(section.fabTag).performClick()
         awaitText(text(section.createTitle))
         edgeBack(section = section, cancel = true)
         compose.onNodeWithText(text(section.createTitle)).assertIsDisplayed()
         edgeBack(section = section, cancel = false)
         awaitText(section.row)
         assertListGeometry(section)
      }
   }

   private fun edgeBack(
      section: Section,
      cancel: Boolean,
   ) {
      val automation = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().uiAutomation
      val downTime = android.os.SystemClock.uptimeMillis()
      val y = _rootView.height * 0.45f
      fun send(action: Int, x: Float) {
         val event = android.view.MotionEvent.obtain(
            downTime, android.os.SystemClock.uptimeMillis(), action, x, y, 0)
         event.source = android.view.InputDevice.SOURCE_TOUCHSCREEN
         try {
            check(automation.injectInputEvent(event, true))
         }
         finally {
            event.recycle()
         }
      }
      send(android.view.MotionEvent.ACTION_DOWN, 1f)
      try {
         for (step in 1..12) {
            android.os.SystemClock.sleep(16)
            send(android.view.MotionEvent.ACTION_MOVE, _rootView.width * 0.5f * step / 12)
         }
         // The gesture is still open: the list is already visible as a preview.
         compose.waitUntil(5_000) {
            compose.onAllNodesWithTag(section.fabTag).fetchSemanticsNodes().isNotEmpty()
         }
         compose.onNodeWithText(text(section.createTitle)).assertExists()
         if (cancel) {
            for (step in 11 downTo 0) {
               android.os.SystemClock.sleep(16)
               send(android.view.MotionEvent.ACTION_MOVE, 1f + _rootView.width * 0.5f * step / 12)
            }
         }
      }
      finally {
         // A failed check must not leave a pressed pointer on the device.
         send(android.view.MotionEvent.ACTION_UP, if (cancel) 1f else _rootView.width * 0.5f)
      }
      automation.waitForIdle(100, 3_000)
      compose.waitForIdle()
   }

   @Test fun bottomNavigationIsOnlyOnLists_andCancelReturnsToTheOriginList() {
      _sections.forEach { section ->
         select(section)
         assertListGeometry(section)
         compose.onNodeWithTag(section.fabTag).performClick()
         awaitText(text(section.createTitle))
         compose.onNodeWithTag("bottomNavigationBar").assertDoesNotExist()
         field(section).assertIsDisplayed()
         cancel()
         awaitText(section.row)
         assertListGeometry(section)
      }
   }

   @Test fun listSwitchesRetainSections_andCancelledDraftsDoNotLeakIntoNewVisits() {
      _sections.forEachIndexed { index, section ->
         select(section)
         assertListGeometry(section)
         compose.onNodeWithTag(section.fabTag).performClick()
         awaitText(text(section.createTitle))
         val draft = if (index == 2) "07.12.2026 10:30" else "Draft$index"
         field(section).performTextReplacement(draft)
         Espresso.closeSoftKeyboard()
         compose.onNodeWithTag("bottomNavigationBar").assertDoesNotExist()
         cancel()
         assertListGeometry(section)
      }
      _sections.forEachIndexed { index, section ->
         select(section)
         assertListGeometry(section)
         compose.onNodeWithTag(section.fabTag).performClick()
         awaitText(text(section.createTitle))
         if (index < 2) {
            compose.onNodeWithText("Draft$index", useUnmergedTree = true).assertDoesNotExist()
         }
         cancel()
         assertListGeometry(section)
      }
      compose.runOnIdle { assertEquals(0, _data.writeCount) }
   }

   @Test fun backFromCarsAndTestDriveRootsReturnsToPeopleWithoutClearingLists() {
      _sections.drop(1).forEach { section ->
         select(section)
         assertListGeometry(section)
         Espresso.pressBack()
         assertListGeometry(_sections.first())
         select(section)
         assertListGeometry(section)
      }
   }

   @Test fun personToCarAndBackKeepsThePersonDraftInItsOriginalHistory() = withLayoutDiagnostics {
      val people = _sections.first()
      openEditor(people)
      val firstName = field(people)
      firstName.performTextReplacement("Preserved draft")
      firstName.assertIsFocused()
      Espresso.closeSoftKeyboard()

      val offeredCarsLabel = text(R.string.person_offered_cars)
      val offeredCars = compose.onNode(hasText(offeredCarsLabel) and hasClickAction())
      scrollAndTouch(offeredCars, imeVisible = false)
      compose.waitUntil(timeoutMillis = 15_000, conditionDescription = "seller query for person") {
         _data.sellerLookups.isNotEmpty()
      }
      assertEquals(listOf("person"), _data.sellerLookups.toList())

      val inSheet = hasAnyAncestor(isDialog())
      val sheetTitle = compose.onNode(hasText(offeredCarsLabel) and inSheet)
      val offeredCar = compose.onNode(hasText("Test Car") and hasClickAction() and inSheet)
      compose.waitUntil(timeoutMillis = 15_000, conditionDescription = "visible seller sheet and car action") {
         sheetTitle.isDisplayed() && offeredCar.isDisplayed()
      }
      offeredCar.assertIsDisplayed().assertIsEnabled().performTouchInput { click() }

      awaitText(text(R.string.car_update))
      awaitText(text(R.string.manufacturer))
      assertEquals(listOf("car"), _data.carLookups.toList())
      field(_sections[1]).assertIsDisplayed().assert(hasText("Test"))
      compose.onNodeWithTag("bottomNavigationBar").assertDoesNotExist()
      Espresso.pressBack()
      awaitText(text(R.string.person_update))
      compose.onNodeWithText("Preserved draft", useUnmergedTree = true).assertIsDisplayed()
      assertEquals(1, _personEffects.size)
      compose.onNodeWithTag("bottomNavigationBar").assertDoesNotExist()
      cancel()
      assertListGeometry(people)
      compose.runOnIdle { assertEquals(0, _data.writeCount) }
      assertTrue("Navigation must not start a write", _data.startedWrites.isEmpty())
      select(_sections[1])
      assertListGeometry(_sections[1])
   }

   @Test fun queuedMessagesAndDeleteActionSurviveDestinationAndSectionChanges() {
      runBlocking {
         _peopleEffects.emit(PeopleEffect.ShowError("First queued"))
         _peopleEffects.emit(PeopleEffect.ShowError("Second queued"))
      }
      awaitText("First queued")
      openEditor(_sections.first())
      assertEquals(1, hostCount())
      cancel()
      select(_sections[1])
      awaitText("First queued")
      assertEquals(1, hostCount())
      dismissMessage("First queued")
      awaitText("Second queued")
      dismissMessage("Second queued")
      select(_sections.first())
      card(_sections.first()).performTouchInput { swipeLeft() }
      val confirmation = _context.getString(R.string.message_person_remove_confirm, "Test Person")
      awaitText(confirmation)
      select(_sections[1])
      awaitText(confirmation)
      compose.runOnIdle { assertEquals(0, _data.removeCount) }
      compose.onNodeWithText(text(R.string.action_confirm)).performClick()
      compose.waitUntil(15_000) { _data.removeCount == 1 }
      assertListGeometry(_sections[1])
      compose.runOnIdle { assertEquals(1, _data.removeCount) }
   }

   @Test fun oldPersonVisitCannotCloseReopenedVisit_duringOverlappingTransitions() {
      openEditor(_sections.first())
      val old = _personEffects.single()
      compose.mainClock.autoAdvance = false
      val started = compose.mainClock.currentTime
      runBlocking { old.emit(PersonEffect.Cancelled) }
      advanceUntil { compose.onAllNodesWithTag("peopleCreateFab").fetchSemanticsNodes().isNotEmpty() }
      runBlocking { _peopleEffects.emit(PeopleEffect.NavigateTo("person")) }
      advanceUntil { _personEffects.size == 2 }
      assertTrue("The old visit must still be transitioning", compose.mainClock.currentTime - started < 600)
      runBlocking { old.emit(PersonEffect.Cancelled) }
      checkHostFrames()
      compose.mainClock.autoAdvance = true
      awaitText(text(R.string.person_update))
      compose.onNodeWithTag("bottomNavigationBar").assertDoesNotExist()
      compose.runOnIdle { assertEquals(2, _personEffects.size) }
      cancel()
      assertListGeometry(_sections.first())
   }

   @Test fun lateCarClosingFromPeopleCannotPopTheSameCarInCarsHistory() {
      openEditor(_sections.first())
      compose.onNodeWithText(text(R.string.person_offered_cars)).performScrollTo().performClick()
      awaitText("Test Car")
      compose.onNodeWithText("Test Car").performClick()
      awaitText(text(R.string.car_update))
      val oldCar = _carEffects.single()
      val oldPerson = _personEffects.single()
      compose.mainClock.autoAdvance = false
      val started = compose.mainClock.currentTime
      runBlocking { oldCar.emit(CarEffect.Cancelled) }
      advanceUntil { compose.onAllNodesWithText(text(R.string.person_update)).fetchSemanticsNodes().isNotEmpty() }
      runBlocking { oldPerson.emit(PersonEffect.Cancelled) }
      advanceUntil { compose.onAllNodesWithTag("bottomNavigationBar").fetchSemanticsNodes().isNotEmpty() }
      compose.onNode(hasText(text(R.string.navigation_cars)) and hasClickAction())
         .performSemanticsAction(SemanticsActions.OnClick) { it() }
      advanceUntil { compose.onAllNodesWithText(text(R.string.cars_list)).fetchSemanticsNodes().isNotEmpty() }
      runBlocking { _carsEffects.emit(CarsEffect.NavigateTo("car")) }
      advanceUntil { _carEffects.size == 2 }
      assertTrue("The old owner's visit must still be transitioning", compose.mainClock.currentTime - started < 600)
      runBlocking { oldCar.emit(CarEffect.Cancelled) }
      checkHostFrames()
      compose.mainClock.autoAdvance = true
      awaitText(text(R.string.car_update))
      compose.runOnIdle { assertEquals(2, _carEffects.size) }
      Espresso.pressBack()
      assertListGeometry(_sections[1])
      compose.runOnIdle { assertEquals(0, _data.writeCount) }
   }

   private fun advanceUntil(condition: () -> Boolean) {
      repeat(20) {
         compose.mainClock.advanceTimeByFrame()
         compose.waitForIdle()
         if (condition()) return
      }
      error("Expected navigation state within the controlled transition")
   }

   private val _snackbarHost = hasTestTag("peopleSnackbarHost") or
      hasTestTag("carsSnackbarHost") or
      hasTestTag("tDrivesSnackbarHost") or
      SemanticsMatcher("editor snackbar host") {
         val tag = it.config.getOrNull(SemanticsProperties.TestTag)
         tag != null && (tag.startsWith("personSnackbarHost:") ||
            tag.startsWith("carSnackbarHost:") ||
            tag.startsWith("tDriveSnackbarHost:"))
      }

   private fun hostCount() = compose.onAllNodes(_snackbarHost, useUnmergedTree = true)
      .fetchSemanticsNodes().size

   private fun checkHostFrames() {
      repeat(12) {
         compose.mainClock.advanceTimeBy(100)
         assertTrue("At most one host during transitions", hostCount() <= 1)
      }
      assertEquals(1, hostCount())
   }

   private fun dismissMessage(message: String) {
      compose.onNode(
         SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss) and hasAnyDescendant(hasText(message)),
         useUnmergedTree = true,
      ).performSemanticsAction(SemanticsActions.Dismiss) { it() }
   }

   @Test fun allEditorsSupportLoadingFailureAndRetryBelowTheirToolbar() {
      _sections.forEach { section ->
         select(section)
         val gate = CompletableDeferred<Unit>()
         compose.runOnIdle { _data.findGate = gate; _data.findFailure = true }
         openEditor(section, waitForForm = false)
         assertProgressBelowToolbar(section.editTitle)
         compose.runOnIdle { gate.complete(Unit) }
         awaitText(text(section.loadError))
         val errorBounds = compose.onNodeWithText(text(section.loadError)).getUnclippedBoundsInRoot()
         assertTrue(errorBounds.top >= compose.onNodeWithText(text(section.editTitle)).getUnclippedBoundsInRoot().bottom)
         compose.onNodeWithTag("bottomNavigationBar").assertDoesNotExist()
         compose.runOnIdle { _data.findGate = null; _data.findFailure = false }
         compose.onNodeWithText(text(R.string.action_retry)).performClick()
         awaitText(fieldLabel(section))
         field(section).assertIsDisplayed()
         cancel()
         awaitText(section.row)
      }
   }

   @Test
   fun allEditorsSaveWithKeyboardOpen_andSnackbarSurvivesNavigationAboveFabAndBar() = withLayoutDiagnostics {
      val expectedWrites = mutableListOf<LayoutData.Write>()
      _sections.forEachIndexed { index, section ->
         select(section)
         openEditor(section)
         val input = field(section)
         input.performTextReplacement(if (index == 2) "07.12.2026 10:30" else "Test")

         val gate = CompletableDeferred<Result<Unit>>()
         compose.runOnIdle { _data.saveGate = gate }
         expectedWrites += LayoutData.Write(section.navigation, section.entityId)
         val message = savedMessage(section)
         val snackbar = compose.onNode(hasText(message) and hasAnyAncestor(_snackbarHost))
         val fab = compose.onNodeWithTag(section.fabTag)
         clickSave(imeVisible = true, focusedField = input)
         compose.waitUntil(
            conditionDescription = "write started for ${section.entityId}",
            timeoutMillis = 15_000,
         ) { _data.startedWrites.size >= expectedWrites.size }
         assertEquals(expectedWrites, _data.startedWrites.toList())
         assertEquals(expectedWrites.dropLast(1), _data.completedWrites.toList())
         gate.complete(Result.success(Unit))

         // Wait for the completed write, the return to the list and the visible
         // Snackbar together.
         compose.waitUntil(timeoutMillis = 15_000, conditionDescription = "write, list return and snackbar for ${section.entityId}") {
            _data.completedWrites.size >= expectedWrites.size && fab.isDisplayed() && snackbar.isDisplayed()
         }
         assertEquals(expectedWrites, _data.completedWrites.toList())
         awaitText(section.row)
         compose.onNodeWithText(text(section.editTitle)).assertDoesNotExist()
         assertEquals(1, hostCount())
         assertSnackbarGeometry(message, section)
         awaitSnackbarGone(message)
      }
      compose.runOnIdle {
         assertEquals(3, _data.writeCount)
         assertEquals(expectedWrites, _data.startedWrites.toList())
         assertEquals(expectedWrites, _data.completedWrites.toList())
      }
   }

   @Test fun savingKeepsToolbarsVisible_withoutBottomBar_andBlocksBackInAllEditors() = withLayoutDiagnostics {
      _sections.forEachIndexed { index, section ->
         select(section)
         openEditor(section)
         val gate = CompletableDeferred<Result<Unit>>()
         compose.runOnIdle { _data.saveGate = gate }
         clickSave(imeVisible = false)
         compose.waitUntil(15_000) { _data.startedWrites.size == index + 1 }
         compose.onNodeWithContentDescription(text(R.string.action_save)).assertIsNotEnabled()
         // The form may stay visible below the progress, but Cancel is blocked.
         compose.onAllNodes(hasText(text(R.string.action_cancel)) and isEnabled())
            .assertCountEquals(0)
         assertProgressBelowToolbar(section.editTitle)
         compose.onNodeWithTag("bottomNavigationBar").assertDoesNotExist()
         Espresso.pressBack()
         compose.onNodeWithText(text(section.editTitle)).assertIsDisplayed()
         compose.runOnIdle { gate.complete(Result.success(Unit)) }
         awaitText(section.row)
         val message = savedMessage(section)
         awaitText(message)
         awaitSnackbarGone(message)
      }
      compose.runOnIdle { assertEquals(3, _data.writeCount) }
   }

   @Test fun swipesAskForConfirmationAboveFabAndBottomBar_withoutDeletingEarly() {
      _sections.forEachIndexed { index, section ->
         select(section)
         card(section).performTouchInput { swipeLeft() }
         val message = when (index) {
            0 -> _context.getString(R.string.message_person_remove_confirm, "Test Person")
            1 -> _context.getString(R.string.message_car_remove_confirm, "Test Car")
            else -> text(R.string.message_tdrive_remove_confirm)
         }
         awaitText(message)
         assertSnackbarGeometry(message, section)
         compose.runOnIdle { assertEquals(index, _data.removeCount) }
         compose.onNodeWithText(text(R.string.action_confirm)).performClick()
         compose.waitUntil(15_000) { _data.removeCount == index + 1 }
      }
   }

   @Test fun carDeleteConfirmationFormatsFullNameInEnglishAndGerman() {
      listOf("en" to "Really delete Test Car?", "de" to "Test Car wirklich löschen?")
         .forEach { (language, expected) ->
            val configuration = android.content.res.Configuration(_context.resources.configuration)
            configuration.setLocale(java.util.Locale.forLanguageTag(language))
            val localized = _context.createConfigurationContext(configuration)
            assertEquals(expected, localized.getString(R.string.message_car_remove_confirm, "Test Car"))
         }
   }

   @Test fun validationSnackbarRemainsAboveKeyboardOnPersonForm() = withLayoutDiagnostics {
      val section = _sections.first()
      compose.onNodeWithTag(section.fabTag).performClick()
      awaitText(text(section.createTitle))
      field(section).performTextReplacement("A")
      val lastName = compose.onNodeWithText(text(R.string.lastname))
      lastName.performTextReplacement("Person")
      clickSave(imeVisible = true, focusedField = lastName)
      val message = text(R.string.error_firstname_too_short)
      awaitText(message)
      val imeBottom = ViewCompat.getRootWindowInsets(_rootView)
         ?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
      assertTrue("The IME must still be visible", imeBottom > 0)
      val snackbarBottom = compose.onNode(hasText(message) and hasAnyAncestor(_snackbarHost))
         .fetchSemanticsNode().boundsInRoot.bottom
      assertTrue("Snackbar must stay above the IME", snackbarBottom <= _rootView.height - imeBottom + 2f)
      Espresso.closeSoftKeyboard()
      cancel()
   }

   @Test fun personAndCarPickerResultsStillReachTheirViewModels() = runBlocking {
      val koin = GlobalContext.get()
      val storage = koin.get<IImageFileStorage>()
      val source = storage.createCameraImageFile().getOrThrow()
      val imported = mutableListOf<String>()
      val extraViewModels = androidx.lifecycle.ViewModelStore()
      try {
         val bitmap = Bitmap.createBitmap(3, 2, Bitmap.Config.ARGB_8888)
         File(source.imagePath).outputStream().use { output ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 100, output))
         }
         bitmap.recycle()
         val personVm = koin.get<PersonViewModel> { parametersOf(null) }
         val carVm = koin.get<CarViewModel> { parametersOf(null) }
         compose.runOnIdle {
            extraViewModels.put("person", personVm)
            extraViewModels.put("car", carVm)
         }
         compose.runOnIdle {
            personVm.onIntent(PersonIntent.GalleryImageSelected(source.contentUri))
            carVm.onIntent(CarIntent.GalleryImagesSelected(listOf(source.contentUri)))
         }
         val personPath = withTimeout(5_000) {
            personVm.stateFlow.first { it.form.imagePath != null }.form.imagePath!!
         }
         val carPath = withTimeout(5_000) {
            carVm.stateFlow.first { it.form.imagePaths.isNotEmpty() }.form.imagePaths.single()
         }
         imported += listOf(personPath, carPath)
         val personImage = File(personPath)
         assertTrue(personImage.isFile)
         assertTrue(personImage.length() > 0)
         assertTrue(File(source.imagePath).canonicalPath != personImage.canonicalPath)
         val decoded = android.graphics.BitmapFactory.decodeFile(personImage.absolutePath)
         assertEquals(3, decoded.width)
         assertEquals(2, decoded.height)
         decoded.recycle()
         assertTrue(File(carPath).isFile)
         // A controlled camera result checks that the path is used, without an
         // external camera app.
         compose.runOnIdle {
            personVm.onIntent(PersonIntent.CameraImageTaken(source.imagePath))
            carVm.onIntent(CarIntent.CameraImageTaken(source.imagePath))
         }
         withTimeout(5_000) {
            personVm.stateFlow.first { it.form.imagePath == source.imagePath && it.mode == PersonEditorMode.Ready }
         }
         withTimeout(5_000) {
            carVm.stateFlow.first { source.imagePath in it.form.imagePaths && it.mode == CarEditorMode.Ready }
         }
         compose.runOnIdle { personVm.onIntent(PersonIntent.Cancel); carVm.onIntent(CarIntent.Cancel) }
      }
      finally {
         compose.runOnIdle { extraViewModels.clear() }
         imported.forEach { storage.deleteImageFromAppStorage(it) }
         storage.deleteImageFromAppStorage(source.imagePath)
      }
   }

   private fun savedMessage(section: Section): String = when (section.navigation) {
      R.string.navigation_people -> _context.getString(R.string.message_person_saved, "Test Person")
      R.string.navigation_cars -> _context.getString(R.string.message_car_saved, "Test Car")
      else -> text(R.string.message_tdrive_saved)
   }

   private fun awaitSnackbarGone(message: String) {
      // The Snackbar survives navigation and may cover form actions at the
      // bottom. The test waits until the message is gone before the next touch.
      compose.waitUntil(15_000) {
         compose.onAllNodesWithText(message).fetchSemanticsNodes().isEmpty()
      }
      compose.waitForIdle()
   }

   private fun clickSave(
      imeVisible: Boolean,
      focusedField: SemanticsNodeInteraction? = null,
   ) {
      val button = compose.onNode(hasText(text(R.string.action_save)) and hasClickAction())
      scrollAndTouch(button, imeVisible, focusedField)
   }

   private fun scrollAndTouch(
      button: SemanticsNodeInteraction,
      imeVisible: Boolean,
      focusedField: SemanticsNodeInteraction? = null,
   ) {
      // Android updates IME insets independently of the Compose test clock.
      fun settledViewport(): Rect? {
         val ime = compose.runOnUiThread { _imeSnapshot() }
         if (ime.visible != imeVisible || (ime.current > 0) != imeVisible ||
            ime.source != ime.target || ime.current != ime.target
         ) return null
         if (focusedField != null && !isFocused().matches(focusedField.fetchSemanticsNode())) return null

         val viewport = generateSequence(button.fetchSemanticsNode().parent) { it.parent }
            .first { it.config.contains(SemanticsActions.ScrollBy) }
            .boundsInRoot
         return viewport.takeIf { abs(it.bottom - ime.viewportBottom) <= 2f && it.height > 0f }
      }

      compose.waitUntil(timeoutMillis = 15_000, conditionDescription = "settled IME and laid-out form viewport") {
         settledViewport() != null
      }
      button.performScrollTo()
      val viewport = checkNotNull(settledViewport()) { "Form viewport changed after scrolling" }
      button.assertIsDisplayed().assertIsEnabled()
      val full = button.getUnclippedBoundsInRoot()
      val visible = button.getBoundsInRoot()
      val touchBounds = button.fetchSemanticsNode().boundsInRoot
      assertTrue(
         "The full button must be visible inside the viewport: full=$full, clipped=$visible, viewport=$viewport",
         abs(full.left.value - visible.left.value) <= 0.5f &&
            abs(full.top.value - visible.top.value) <= 0.5f &&
            abs(full.right.value - visible.right.value) <= 0.5f &&
            abs(full.bottom.value - visible.bottom.value) <= 0.5f &&
            touchBounds.width > 0f && touchBounds.height > 0f &&
            touchBounds.left >= viewport.left - 1f && touchBounds.right <= viewport.right + 1f &&
            touchBounds.top >= viewport.top - 1f && touchBounds.bottom <= viewport.bottom + 1f,
      )
      button.performTouchInput { click() }
   }

   private inline fun withLayoutDiagnostics(block: () -> Unit) {
      try {
         block()
      }
      catch (throwable: Throwable) {
         // The diagnosis captures the current window before ActivityScenario
         // closes it.
         runCatching {
            val ime = compose.runOnUiThread { _imeSnapshot() }
            android.util.Log.e(
               "ScaffoldLayoutTest",
               "IME=$ime, started=${_data.startedWrites}, completed=${_data.completedWrites}, " +
                  "sellerReads=${_data.sellerLookups}, carReads=${_data.carLookups}",
            )
            val roots = compose.onAllNodes(isRoot(), useUnmergedTree = true)
            repeat(roots.fetchSemanticsNodes().size) { index ->
               roots[index].printToString().lineSequence().forEach { android.util.Log.e("ScaffoldLayoutTest", it) }
            }
         }
         throw throwable
      }
   }

   private fun text(id: Int) = _context.getString(id)
   private fun fieldLabel(section: Section) =
      if (section.field == R.string.start)
         _context.getString(section.field, DateTimeText.pattern) else text(section.field)
   private fun field(section: Section) = compose.onNodeWithText(fieldLabel(section))
   private fun row(section: Section) = compose.onNodeWithText(section.row)
   private fun card(section: Section): androidx.compose.ui.test.SemanticsNodeInteraction {
      var candidate = row(section)
      repeat(6) {
         val bounds = candidate.fetchSemanticsNode().boundsInRoot
         if (bounds.width >= _rootView.width * 0.75f && bounds.height < _rootView.height * 0.3f) {
            return candidate
         }
         candidate = candidate.onParent()
      }
      error("No full-width card found for ${section.row}")
   }
   private fun select(section: Section) {
      compose.onNode(hasText(text(section.navigation)) and hasClickAction()).performClick()
   }
   private fun openEditor(section: Section, waitForForm: Boolean = true) {
      awaitText(section.row)
      card(section).performTouchInput { swipeRight() }
      awaitText(text(section.editTitle))
      if (waitForForm) awaitText(fieldLabel(section))
   }
   private fun cancel() {
      Espresso.closeSoftKeyboard()
      compose.onNode(hasText(text(R.string.action_cancel)) and hasClickAction())
         .performScrollTo().performClick()
   }
   private fun awaitText(value: String) {
      try {
         compose.waitUntil(15_000) {
            compose.onAllNodesWithText(value, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
         }
      }
      catch (failure: androidx.compose.ui.test.ComposeTimeoutException) {
         android.util.Log.e("ScaffoldLayoutTest", compose.onRoot().printToString())
         throw AssertionError("Expected UI text: $value", failure)
      }
      compose.waitForIdle()
   }
   private fun assertListGeometry(section: Section) {
      awaitText(section.row)
      val fab = compose.onNodeWithTag(section.fabTag).assertIsDisplayed().getUnclippedBoundsInRoot()
      val bar = compose.onNodeWithTag("bottomNavigationBar").assertIsDisplayed().getUnclippedBoundsInRoot()
      assertTrue("FAB must remain above bottom navigation", fab.bottom < bar.top)
   }
   private fun assertSnackbarGeometry(message: String, section: Section) {
      val bottom = compose.onNodeWithText(message).assertIsDisplayed().getUnclippedBoundsInRoot().bottom
      assertTrue(bottom < compose.onNodeWithTag(section.fabTag).getUnclippedBoundsInRoot().top)
      assertTrue(bottom < compose.onNodeWithTag("bottomNavigationBar").getUnclippedBoundsInRoot().top)
   }
   private fun assertProgressBelowToolbar(title: Int) {
      val progress = compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
         .assertIsDisplayed().getUnclippedBoundsInRoot()
      assertTrue(progress.top >= compose.onNodeWithText(text(title)).getUnclippedBoundsInRoot().bottom)
   }

   private class LayoutData {
      private val _person = Person(firstName = "Test", lastName = "Person", id = "person")
      private val _car = Car(manufacturer = "Test", model = "Car", imagePaths = listOf("fixture.jpg"),
         id = "car", personId = _person.id)
      private val _drive = TDrive("drive", _person.id, _car.id, Instant.parse("2026-12-07T10:00:00Z"), false)
      private val _people = MutableStateFlow(listOf(_person))
      private val _cars = MutableStateFlow(listOf(_car))
      private val _drives = MutableStateFlow(listOf(_drive))
      var findGate: CompletableDeferred<Unit>? = null
      var findFailure = false
      var saveGate: CompletableDeferred<Result<Unit>>? = null
      data class Write(val section: Int, val id: String)

      val startedWrites = CopyOnWriteArrayList<Write>()
      val completedWrites = CopyOnWriteArrayList<Write>()
      val sellerLookups = CopyOnWriteArrayList<String>()
      val carLookups = CopyOnWriteArrayList<String>()
      val writeCount get() = completedWrites.size
      @Volatile var removeCount = 0

      private suspend fun <T> find(value: T?): Result<T?> {
         findGate?.await()
         return if (findFailure) Result.failure(IllegalStateException("Controlled load failure"))
         else Result.success(value)
      }
      private suspend fun save(
         write: Write,
         persist: () -> Unit,
      ): Result<Unit> {
         startedWrites += write
         return (saveGate?.await() ?: Result.success(Unit)).onSuccess {
            persist()
            completedWrites += write
         }
      }
      val personRepository = object : IPersonRepository {
         override suspend fun findById(id: String) = find(_people.value.find { it.id == id })
         override suspend fun create(person: Person) =
            save(Write(R.string.navigation_people, person.id)) { _people.value += person }
         override suspend fun update(person: Person) =
            save(Write(R.string.navigation_people, person.id)) {
               _people.value = _people.value.map { if (it.id == person.id) person else it }
            }
         override suspend fun remove(id: String): Result<Unit> {
            removeCount++; _people.value = _people.value.filterNot { it.id == id }
            return Result.success(Unit)
         }
      }
      val carRepository = object : ICarRepository {
         override suspend fun findById(id: String): Result<Car?> {
            carLookups += id
            return find(_cars.value.find { it.id == id })
         }
         override suspend fun create(car: Car) =
            save(Write(R.string.navigation_cars, car.id)) { _cars.value += car }
         override suspend fun update(car: Car) =
            save(Write(R.string.navigation_cars, car.id)) {
               _cars.value = _cars.value.map { if (it.id == car.id) car else it }
            }
         override suspend fun remove(id: String): Result<Unit> {
            removeCount++; _cars.value = _cars.value.filterNot { it.id == id }
            return Result.success(Unit)
         }
      }
      val tDriveRepository = object : ITDriveRepository {
         override suspend fun findById(id: String) = find(_drives.value.find { it.id == id })
         override suspend fun findByCarId(carId: String): Result<List<TDrive>> =
            Result.success(_drives.value.filter { it.carId == carId })
         override suspend fun create(tDrive: TDrive) =
            save(Write(R.string.navigation_tdrives, tDrive.id)) { _drives.value += tDrive }
         override suspend fun update(tDrive: TDrive) =
            save(Write(R.string.navigation_tdrives, tDrive.id)) {
               _drives.value = _drives.value.map { if (it.id == tDrive.id) tDrive else it }
            }
         override suspend fun remove(id: String): Result<Unit> {
            removeCount++; _drives.value = _drives.value.filterNot { it.id == id }
            return Result.success(Unit)
         }
      }
      val personReadModel = object : IPersonReadModel {
         override fun observeListItems() = _people.map { list ->
            Result.success(list.map { PersonListItem(it.id, it.fullName, it.email, it.phone, it.imagePath) })
         }
         override fun observeSelectItems() = _people.map { list ->
            Result.success(list.map { PersonSelectItem(it.id, "${it.lastName}, ${it.firstName}") })
         }
      }
      val carReadModel = object : ICarReadModel {
         override fun observeListItems() = _cars.map { list ->
            Result.success(list.map { CarListItem(it.id, it.displayName, it.primaryImagePath, it.price, _person.fullName) })
         }
         override fun observeSelectItems() = _cars.map { list ->
            Result.success(list.map { CarSelectItem(it.id, it.displayName) })
         }
         override suspend fun findBySellerId(sellerId: String): Result<List<SellerCarItem>> {
            sellerLookups += sellerId
            return Result.success(_cars.value.filter { it.personId == sellerId }.map {
               SellerCarItem(it.id, it.displayName, it.primaryImagePath, it.price)
            })
         }
      }
      val tDriveReadModel = object : ITDriveReadModel {
         override fun observeListItems() = _drives.map { list ->
            Result.success(list.map { TDriveListItem(it.id, _person.fullName, _car.displayName, it.start, it.isCompleted) })
         }
      }
   }
}
