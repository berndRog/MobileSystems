package de.rogallab.mobile.ui.navigation

import android.content.Context
import android.graphics.Bitmap
import android.view.View
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.onAllNodesWithTag
import de.rogallab.mobile.di.peopleEffectQualifier
import de.rogallab.mobile.di.personEffectQualifier
import de.rogallab.mobile.di.carsEffectQualifier
import de.rogallab.mobile.di.carEffectQualifier
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.create_detail.BackReason
import de.rogallab.mobile.ui.cars.list.CarsEffect
import de.rogallab.mobile.ui.cars.input_detail.CarEffect
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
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
import de.rogallab.mobile.ui.cars.input_detail.CarIntent
import de.rogallab.mobile.ui.cars.input_detail.CarViewModel
import de.rogallab.mobile.ui.common.DateTimeText
import de.rogallab.mobile.ui.navigation.comp.AppNavigation
import de.rogallab.mobile.ui.people.create_detail.PersonIntent
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.theme.AppTheme
import java.io.File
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
 * Echte Navigation, Adapter, ViewModels und Use Cases mit isolierten Datenports prüfen.
 * Kein Test verändert die Room-Daten der Anwendung oder startet eine externe Kamera-/Galerie-App.
 */
@RunWith(AndroidJUnit4::class)
class AppNavigationLayoutTest {
   @get:Rule val compose = createComposeRule()
   @get:Rule val testName = org.junit.rules.TestName()
   private val context = ApplicationProvider.getApplicationContext<Context>()
   private val data = LayoutData()
   private lateinit var rootView: View
   private val peopleEffects = EffectDelegate<PeopleEffect>()
   private val carsEffects = EffectDelegate<CarsEffect>()
   private val personEffects = mutableListOf<EffectDelegate<PersonEffect>>()
   private val carEffects = mutableListOf<EffectDelegate<CarEffect>>()
   private val overrides = module {
      factory<EffectDelegate<PeopleEffect>>(peopleEffectQualifier) { peopleEffects }
      factory<EffectDelegate<CarsEffect>>(carsEffectQualifier) { carsEffects }
      factory<EffectDelegate<PersonEffect>>(personEffectQualifier) {
         EffectDelegate<PersonEffect>().also { personEffects += it }
      }
      factory<EffectDelegate<CarEffect>>(carEffectQualifier) {
         EffectDelegate<CarEffect>().also { carEffects += it }
      }
      single<IPersonRepository> { data.personRepository }
      single<ICarRepository> { data.carRepository }
      single<ITDriveRepository> { data.tDriveRepository }
      single<IPersonReadModel> { data.personReadModel }
      single<ICarReadModel> { data.carReadModel }
      single<ITDriveReadModel> { data.tDriveReadModel }
      single { AppTiming(delayRead = 10L, delayWrite = 10L,
         animationDuration = if (testName.methodName.startsWith("oldPerson") ||
            testName.methodName.startsWith("lateCar")) 600 else 10) }
   }

   private data class Section(
      val navigation: Int, val listTitle: Int, val createTitle: Int,
      val editTitle: Int, val row: String, val field: Int,
      val loadError: Int, val fabTag: String,
   )

   private val sections get() = listOf(
      Section(R.string.navigation_people, R.string.people_list, R.string.person_create,
         R.string.person_detail, "Test Person", R.string.firstname,
         R.string.error_person_load, "peopleCreateFab"),
      Section(R.string.navigation_cars, R.string.cars_title, R.string.car_create_title,
         R.string.car_edit_title, "Test Car", R.string.car_field_manufacturer,
         R.string.error_car_load, "carsCreateFab"),
      Section(R.string.navigation_test_drives, R.string.test_drives_title, R.string.test_drive_create_title,
         R.string.test_drive_edit_title,
         context.getString(R.string.test_drive_card_title, "Test Person", "Test Car"),
         R.string.test_drive_field_start, R.string.error_test_drive_load, "tDrivesCreateFab"),
   )

   @Before fun setUp() {
      loadKoinModules(overrides)
      compose.setContent {
         rootView = LocalView.current
         CompositionLocalProvider(LocalAccessibilityManager provides null) {
            AppTheme { AppNavigation() }
         }
      }
      awaitText("Test Person")
   }

   @After fun tearDown() {
      unloadKoinModules(overrides)
   }

   @Test fun systemBackCancelsCreateFormsInAllSections() {
      sections.forEach { section ->
         select(section)
         compose.onNodeWithTag(section.fabTag).performClick()
         awaitText(text(section.createTitle))
         Espresso.pressBack()
         awaitText(section.row)
         assertListGeometry(section)
      }
      compose.runOnIdle { assertEquals(0, data.writeCount) }
   }

   @Test fun predictiveBackCanBeCancelledAndCompletedInAllSections() {
      val edge = ViewCompat.getRootWindowInsets(rootView)
         ?.getInsets(WindowInsetsCompat.Type.systemGestures())?.left ?: 0
      org.junit.Assume.assumeTrue("Predictive Back requires gesture navigation on the device", edge > 0)
      sections.forEach { section ->
         select(section)
         compose.onNodeWithTag(section.fabTag).performClick()
         awaitText(text(section.createTitle))
         edgeBack(cancel = true)
         compose.onNodeWithText(text(section.createTitle)).assertIsDisplayed()
         edgeBack(cancel = false)
         awaitText(section.row)
         assertListGeometry(section)
      }
   }

   private fun edgeBack(cancel: Boolean) {
      val automation = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().uiAutomation
      val downTime = android.os.SystemClock.uptimeMillis()
      val y = rootView.height * 0.45f
      fun send(action: Int, x: Float) {
         val event = android.view.MotionEvent.obtain(
            downTime, android.os.SystemClock.uptimeMillis(), action, x, y, 0)
         event.source = android.view.InputDevice.SOURCE_TOUCHSCREEN
         try { check(automation.injectInputEvent(event, true)) }
         finally { event.recycle() }
      }
      send(android.view.MotionEvent.ACTION_DOWN, 1f)
      for (step in 1..12) {
         android.os.SystemClock.sleep(16)
         send(android.view.MotionEvent.ACTION_MOVE, rootView.width * 0.5f * step / 12)
      }
      if (cancel) {
         for (step in 11 downTo 0) {
            android.os.SystemClock.sleep(16)
            send(android.view.MotionEvent.ACTION_MOVE, 1f + rootView.width * 0.5f * step / 12)
         }
      }
      send(android.view.MotionEvent.ACTION_UP, if (cancel) 1f else rootView.width * 0.5f)
      automation.waitForIdle(100, 3_000)
      compose.waitForIdle()
   }

   @Test fun bottomNavigationIsOnlyOnLists_andCancelReturnsToTheOriginList() {
      sections.forEach { section ->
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
      sections.forEachIndexed { index, section ->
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
      sections.forEachIndexed { index, section ->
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
      compose.runOnIdle { assertEquals(0, data.writeCount) }
   }

   @Test fun backFromCarsAndTestDriveRootsReturnsToPeopleWithoutClearingLists() {
      sections.drop(1).forEach { section ->
         select(section)
         assertListGeometry(section)
         Espresso.pressBack()
         assertListGeometry(sections.first())
         select(section)
         assertListGeometry(section)
      }
   }

   @Test fun personToCarAndBackKeepsThePersonDraftInItsOriginalHistory() {
      val people = sections.first()
      openDetail(people)
      field(people).performTextReplacement("Preserved draft")
      compose.onNodeWithText(text(R.string.person_offered_cars)).performScrollTo().performClick()
      awaitText("Test Car")
      compose.onNodeWithText("Test Car").performClick()
      awaitText(text(R.string.car_edit_title))
      awaitText(text(R.string.car_field_manufacturer))
      compose.onNodeWithTag("bottomNavigationBar").assertDoesNotExist()
      Espresso.pressBack()
      awaitText(text(R.string.person_detail))
      compose.onNodeWithText("Preserved draft", useUnmergedTree = true).assertIsDisplayed()
      compose.onNodeWithTag("bottomNavigationBar").assertDoesNotExist()
      cancel()
      assertListGeometry(people)
      compose.runOnIdle { assertEquals(0, data.writeCount) }
      select(sections[1])
      assertListGeometry(sections[1])
   }

   @Test fun queuedMessagesAndDeleteActionSurviveDestinationAndSectionChanges() {
      runBlocking {
         peopleEffects.emit(PeopleEffect.ShowError("First queued"))
         peopleEffects.emit(PeopleEffect.ShowError("Second queued"))
      }
      awaitText("First queued")
      openDetail(sections.first())
      assertEquals(1, hostCount())
      cancel()
      select(sections[1])
      awaitText("First queued")
      assertEquals(1, hostCount())
      dismissMessage("First queued")
      awaitText("Second queued")
      dismissMessage("Second queued")
      select(sections.first())
      card(sections.first()).performTouchInput { swipeLeft() }
      val confirmation = context.getString(R.string.message_person_remove_confirm, "Test Person")
      awaitText(confirmation)
      select(sections[1])
      awaitText(confirmation)
      compose.runOnIdle { assertEquals(0, data.removeCount) }
      compose.onNodeWithText(text(R.string.action_confirm)).performClick()
      compose.waitUntil(15_000) { data.removeCount == 1 }
      assertListGeometry(sections[1])
      compose.runOnIdle { assertEquals(1, data.removeCount) }
   }

   @Test fun oldPersonVisitCannotCloseReopenedVisit_duringOverlappingTransitions() {
      openDetail(sections.first())
      val old = personEffects.single()
      compose.mainClock.autoAdvance = false
      val started = compose.mainClock.currentTime
      runBlocking { old.emit(PersonEffect.NavigateBack(BackReason.Cancel)) }
      advanceUntil { compose.onAllNodesWithTag("peopleCreateFab").fetchSemanticsNodes().isNotEmpty() }
      runBlocking { peopleEffects.emit(PeopleEffect.NavigateTo("person")) }
      advanceUntil { personEffects.size == 2 }
      assertTrue("The old visit must still be transitioning", compose.mainClock.currentTime - started < 600)
      runBlocking { old.emit(PersonEffect.NavigateBack(BackReason.Cancel)) }
      checkHostFrames()
      compose.mainClock.autoAdvance = true
      awaitText(text(R.string.person_detail))
      compose.onNodeWithTag("bottomNavigationBar").assertDoesNotExist()
      compose.runOnIdle { assertEquals(2, personEffects.size) }
      cancel()
      assertListGeometry(sections.first())
   }

   @Test fun lateCarClosingFromPeopleCannotPopTheSameCarInCarsHistory() {
      openDetail(sections.first())
      compose.onNodeWithText(text(R.string.person_offered_cars)).performScrollTo().performClick()
      awaitText("Test Car")
      compose.onNodeWithText("Test Car").performClick()
      awaitText(text(R.string.car_edit_title))
      val oldCar = carEffects.single()
      val oldPerson = personEffects.single()
      compose.mainClock.autoAdvance = false
      val started = compose.mainClock.currentTime
      runBlocking { oldCar.emit(CarEffect.NavigateBack(BackReason.Cancel)) }
      advanceUntil { compose.onAllNodesWithText(text(R.string.person_detail)).fetchSemanticsNodes().isNotEmpty() }
      runBlocking { oldPerson.emit(PersonEffect.NavigateBack(BackReason.Cancel)) }
      advanceUntil { compose.onAllNodesWithTag("bottomNavigationBar").fetchSemanticsNodes().isNotEmpty() }
      compose.onNode(hasText(text(R.string.navigation_cars)) and hasClickAction())
         .performSemanticsAction(SemanticsActions.OnClick) { it() }
      advanceUntil { compose.onAllNodesWithText(text(R.string.cars_title)).fetchSemanticsNodes().isNotEmpty() }
      runBlocking { carsEffects.emit(CarsEffect.NavigateTo("car")) }
      advanceUntil { carEffects.size == 2 }
      assertTrue("The old owner's visit must still be transitioning", compose.mainClock.currentTime - started < 600)
      runBlocking { oldCar.emit(CarEffect.NavigateBack(BackReason.Cancel)) }
      checkHostFrames()
      compose.mainClock.autoAdvance = true
      awaitText(text(R.string.car_edit_title))
      compose.runOnIdle { assertEquals(2, carEffects.size) }
      Espresso.pressBack()
      assertListGeometry(sections[1])
      compose.runOnIdle { assertEquals(0, data.writeCount) }
   }

   private fun advanceUntil(condition: () -> Boolean) {
      repeat(20) {
         compose.mainClock.advanceTimeByFrame()
         compose.waitForIdle()
         if (condition()) return
      }
      error("Expected navigation state within the controlled transition")
   }

   private fun hostCount() = compose.onAllNodesWithTag("snackbarHost", useUnmergedTree = true)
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

   @Test fun allDetailsSupportLoadingFailureAndRetryBelowTheirToolbar() {
      sections.forEach { section ->
         select(section)
         val gate = CompletableDeferred<Unit>()
         compose.runOnIdle { data.findGate = gate; data.findFailure = true }
         openDetail(section, waitForForm = false)
         assertProgressBelowToolbar(section.editTitle)
         compose.runOnIdle { gate.complete(Unit) }
         awaitText(text(section.loadError))
         val errorBounds = compose.onNodeWithText(text(section.loadError)).getUnclippedBoundsInRoot()
         assertTrue(errorBounds.top >= compose.onNodeWithText(text(section.editTitle)).getUnclippedBoundsInRoot().bottom)
         compose.onNodeWithTag("bottomNavigationBar").assertDoesNotExist()
         compose.runOnIdle { data.findGate = null; data.findFailure = false }
         compose.onNodeWithText(text(R.string.action_retry)).performClick()
         awaitText(fieldLabel(section))
         field(section).assertIsDisplayed()
         cancel()
         awaitText(section.row)
      }
   }

   @Test fun allDetailsSaveWithKeyboardOpen_andSnackbarSurvivesNavigationAboveFabAndBar() {
      sections.forEachIndexed { index, section ->
         select(section)
         openDetail(section)
         field(section).performTextReplacement(if (index == 2) "07.12.2026 10:30" else "Test")
         // IME nicht ausblenden: Save muss im verkleinerten scrollbaren Viewport erreichbar sein.
         clickSave()
         val message = when (index) {
            0 -> context.getString(R.string.message_person_saved, "Test Person")
            1 -> context.getString(R.string.message_car_saved, "Test Car")
            else -> text(R.string.message_test_drive_saved)
         }
         awaitText(message)
         awaitText(section.row)
         assertSnackbarGeometry(message, section)
         awaitSnackbarGone(message)
      }
      compose.runOnIdle { assertEquals(3, data.writeCount) }
   }

   @Test fun savingKeepsToolbarsVisible_withoutBottomBar_andBlocksBackInAllDetails() {
      sections.forEach { section ->
         select(section)
         openDetail(section)
         val gate = CompletableDeferred<Result<Unit>>()
         compose.runOnIdle { data.saveGate = gate; data.saveStarted = false }
         clickSave()
         compose.waitUntil(15_000) { data.saveStarted }
         compose.onNodeWithContentDescription(text(R.string.action_save)).assertIsNotEnabled()
         compose.onNodeWithText(text(R.string.action_cancel)).assertDoesNotExist()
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
      compose.runOnIdle { assertEquals(3, data.writeCount) }
   }

   @Test fun swipesAskForConfirmationAboveFabAndBottomBar_withoutDeletingEarly() {
      sections.forEachIndexed { index, section ->
         select(section)
         card(section).performTouchInput { swipeLeft() }
         val message = when (index) {
            0 -> context.getString(R.string.message_person_remove_confirm, "Test Person")
            1 -> context.getString(R.string.message_car_remove_confirm, "Test Car")
            else -> text(R.string.message_test_drive_remove_confirm)
         }
         awaitText(message)
         assertSnackbarGeometry(message, section)
         compose.runOnIdle { assertEquals(index, data.removeCount) }
         compose.onNodeWithText(text(R.string.action_confirm)).performClick()
         compose.waitUntil(15_000) { data.removeCount == index + 1 }
      }
   }

   @Test fun carDeleteConfirmationFormatsFullNameInEnglishAndGerman() {
      listOf("en" to "Really delete Test Car?", "de" to "Test Car wirklich löschen?")
         .forEach { (language, expected) ->
            val configuration = android.content.res.Configuration(context.resources.configuration)
            configuration.setLocale(java.util.Locale.forLanguageTag(language))
            val localized = context.createConfigurationContext(configuration)
            assertEquals(expected, localized.getString(R.string.message_car_remove_confirm, "Test Car"))
         }
   }

   @Test fun validationSnackbarRemainsAboveKeyboardOnPersonForm() {
      val section = sections.first()
      compose.onNodeWithTag(section.fabTag).performClick()
      awaitText(text(section.createTitle))
      field(section).performTextReplacement("A")
      compose.onNodeWithText(text(R.string.lastname)).performTextReplacement("Person")
      compose.onNode(hasText(text(R.string.action_save)) and hasClickAction())
         .performScrollTo().performClick()
      val message = text(R.string.error_firstname_too_short)
      awaitText(message)
      val imeBottom = ViewCompat.getRootWindowInsets(rootView)
         ?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
      assertTrue("The IME must still be visible", imeBottom > 0)
      val snackbarBottom = compose.onNode(hasText(message) and hasAnyAncestor(hasTestTag("snackbarHost")))
         .fetchSemanticsNode().boundsInRoot.bottom
      assertTrue("Snackbar must stay above the IME", snackbarBottom <= rootView.height - imeBottom + 2f)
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
         assertTrue(File(personPath).isFile)
         assertTrue(File(carPath).isFile)
         // Kontrollierte Kameraergebnisse prüfen die Übernahme ohne Start der externen Kamera.
         compose.runOnIdle {
            personVm.onIntent(PersonIntent.CameraImageTaken(source.imagePath))
            carVm.onIntent(CarIntent.CameraImageTaken(source.imagePath))
         }
         withTimeout(5_000) {
            personVm.stateFlow.first { it.form.imagePath == source.imagePath && !it.isEditingImages }
         }
         withTimeout(5_000) {
            carVm.stateFlow.first { source.imagePath in it.form.imagePaths && !it.isEditingImages }
         }
         compose.runOnIdle { personVm.onIntent(PersonIntent.Cancel); carVm.onIntent(CarIntent.Cancel) }
      } finally {
         compose.runOnIdle { extraViewModels.clear() }
         imported.forEach { storage.deleteImageFromAppStorage(it) }
         storage.deleteImageFromAppStorage(source.imagePath)
      }
   }

   private fun savedMessage(section: Section): String = when (section.navigation) {
      R.string.navigation_people -> context.getString(R.string.message_person_saved, "Test Person")
      R.string.navigation_cars -> context.getString(R.string.message_car_saved, "Test Car")
      else -> text(R.string.message_test_drive_saved)
   }

   private fun awaitSnackbarGone(message: String) {
      // Eine Snackbar überlebt bewusst die Navigation und kann untere Actions des nächsten Formulars verdecken.
      // Vor einem physischen Klick im nächsten Bereich die flüchtige Meldung abwarten.
      compose.waitUntil(15_000) {
         compose.onAllNodesWithText(message).fetchSemanticsNodes().isEmpty()
      }
      compose.waitForIdle()
   }

   private fun clickSave() {
      compose.onNode(hasText(text(R.string.action_save)) and hasClickAction())
         .performScrollTo().assertIsDisplayed().performClick()
   }

   private fun text(id: Int) = context.getString(id)
   private fun fieldLabel(section: Section) =
      if (section.field == R.string.test_drive_field_start)
         context.getString(section.field, DateTimeText.pattern) else text(section.field)
   private fun field(section: Section) = compose.onNodeWithText(fieldLabel(section))
   private fun row(section: Section) = compose.onNodeWithText(section.row)
   private fun card(section: Section): androidx.compose.ui.test.SemanticsNodeInteraction {
      var candidate = row(section)
      repeat(6) {
         val bounds = candidate.fetchSemanticsNode().boundsInRoot
         if (bounds.width >= rootView.width * 0.75f && bounds.height < rootView.height * 0.3f) {
            return candidate
         }
         candidate = candidate.onParent()
      }
      error("No full-width card found for ${section.row}")
   }
   private fun select(section: Section) {
      compose.onNode(hasText(text(section.navigation)) and hasClickAction()).performClick()
   }
   private fun openDetail(section: Section, waitForForm: Boolean = true) {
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
      } catch (failure: androidx.compose.ui.test.ComposeTimeoutException) {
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
      private val person = Person(firstName = "Test", lastName = "Person", id = "person")
      private val car = Car(manufacturer = "Test", model = "Car", imagePaths = listOf("fixture.jpg"),
         id = "car", personId = person.id)
      private val drive = TDrive("drive", person.id, car.id, Instant.parse("2026-12-07T10:00:00Z"), false)
      private val people = MutableStateFlow(listOf(person))
      private val cars = MutableStateFlow(listOf(car))
      private val drives = MutableStateFlow(listOf(drive))
      var findGate: CompletableDeferred<Unit>? = null
      var findFailure = false
      var saveGate: CompletableDeferred<Result<Unit>>? = null
      @Volatile var saveStarted = false
      @Volatile var writeCount = 0
      @Volatile var removeCount = 0

      private suspend fun <T> find(value: T?): Result<T?> {
         findGate?.await()
         return if (findFailure) Result.failure(IllegalStateException("Controlled load failure"))
         else Result.success(value)
      }
      private suspend fun save(): Result<Unit> {
         saveStarted = true
         return (saveGate?.await() ?: Result.success(Unit)).onSuccess { writeCount++ }
      }
      val personRepository = object : IPersonRepository {
         override suspend fun findById(id: String) = find(people.value.find { it.id == id })
         override suspend fun create(person: Person) = save().onSuccess { people.value += person }
         override suspend fun update(person: Person) = save().onSuccess {
            people.value = people.value.map { if (it.id == person.id) person else it }
         }
         override suspend fun remove(person: Person): Result<Unit> {
            removeCount++; people.value = people.value.filterNot { it.id == person.id }
            return Result.success(Unit)
         }
      }
      val carRepository = object : ICarRepository {
         override suspend fun findById(id: String) = find(cars.value.find { it.id == id })
         override suspend fun create(car: Car) = save().onSuccess { cars.value += car }
         override suspend fun update(car: Car) = save().onSuccess {
            cars.value = cars.value.map { if (it.id == car.id) car else it }
         }
         override suspend fun remove(car: Car): Result<Unit> {
            removeCount++; cars.value = cars.value.filterNot { it.id == car.id }
            return Result.success(Unit)
         }
      }
      val tDriveRepository = object : ITDriveRepository {
         override suspend fun findById(id: String) = find(drives.value.find { it.id == id })
         override suspend fun create(tDrive: TDrive) = save().onSuccess { drives.value += tDrive }
         override suspend fun update(tDrive: TDrive) = save().onSuccess {
            drives.value = drives.value.map { if (it.id == tDrive.id) tDrive else it }
         }
         override suspend fun remove(tDrive: TDrive): Result<Unit> {
            removeCount++; drives.value = drives.value.filterNot { it.id == tDrive.id }
            return Result.success(Unit)
         }
      }
      val personReadModel = object : IPersonReadModel {
         override fun observeListItems() = people.map { list ->
            Result.success(list.map { PersonListItem(it.id, it.fullName, it.email, it.phone, it.imagePath) })
         }
         override fun observeSelectItems() = people.map { list ->
            Result.success(list.map { PersonSelectItem(it.id, "${it.lastName}, ${it.firstName}") })
         }
      }
      val carReadModel = object : ICarReadModel {
         override fun observeListItems() = cars.map { list ->
            Result.success(list.map { CarListItem(it.id, it.displayName, it.primaryImagePath, it.price, person.fullName) })
         }
         override fun observeSelectItems() = cars.map { list ->
            Result.success(list.map { CarSelectItem(it.id, it.displayName) })
         }
         override suspend fun findBySellerId(sellerId: String): Result<List<SellerCarItem>> =
            Result.success(cars.value.filter { it.personId == sellerId }.map {
               SellerCarItem(it.id, it.displayName, it.primaryImagePath, it.price)
            })
      }
      val tDriveReadModel = object : ITDriveReadModel {
         override fun observeListItems() = drives.map { list ->
            Result.success(list.map { TDriveListItem(it.id, person.fullName, car.displayName, it.start, it.isCompleted) })
         }
      }
   }
}
