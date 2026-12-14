package de.rogallab.mobile.ui.navigation

import de.rogallab.mobile.shared.ui.navigation.PopReason
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performSemanticsAction
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation3.runtime.NavKey
import androidx.test.platform.app.InstrumentationRegistry
import de.rogallab.mobile.di.peopleEffectQualifier
import de.rogallab.mobile.di.personEffectQualifier
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.people.create_detail.BackReason
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.list.PeopleEffect
import kotlinx.coroutines.runBlocking
import org.junit.rules.TestName
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.onNodeWithContentDescription
import kotlinx.coroutines.CompletableDeferred
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import kotlinx.coroutines.flow.map
import de.rogallab.mobile.ui.navigation.comp.AppNavigation
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavDisplay
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavigationState
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavigator
import de.rogallab.mobile.shared.ui.navigation.single.rememberSingleNavigationState
import org.koin.compose.koinInject
import androidx.navigation3.runtime.entryProvider
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import de.rogallab.mobile.ui.people.list.comp.PeopleAdapter
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.create_detail.comp.PersonAdapter
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import de.rogallab.mobile.ui.theme.AppTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.loadKoinModules
import org.koin.core.context.unloadKoinModules
import org.koin.dsl.module

@RunWith(AndroidJUnit4::class)
class AppNavigationTest {
   @get:Rule val compose = createComposeRule()
   @get:Rule val testName = TestName()
   private var layoutDirection by androidx.compose.runtime.mutableStateOf(
      androidx.compose.ui.unit.LayoutDirection.Ltr,
   )
   private lateinit var rootView: View
   private val peopleEffects = EffectDelegate<PeopleEffect>()
   private val personEffects = mutableListOf<EffectDelegate<PersonEffect>>()
   // Der Testhost verwendet Navigationszustand, Guards,
   // Display und Adapter aus der Anwendung.
   private lateinit var harnessNavState: SingleNavigationState
   private lateinit var harnessNavigator: SingleNavigator
   private val harnessSnackbarState = SnackbarHostState()

   private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
   private val repository = RecordingRepository()
   private val testModule = module {
      single<IPersonRepository> { repository }
      single<IPersonReadModel> { repository }
      single { AppTiming(animationDuration = if (testName.methodName.contains("Transitions")) 600 else 10) }
      factory<EffectDelegate<PeopleEffect>>(peopleEffectQualifier) { peopleEffects }
      factory<EffectDelegate<PersonEffect>>(personEffectQualifier) {
         EffectDelegate<PersonEffect>().also { personEffects += it }
      }
   }

   @org.junit.Before fun setUp() {
      // Repository und Animationsdauer vor dem Aufbau der UI
      // durch Testwerte ersetzen.
      loadKoinModules(testModule)
      compose.setContent {
         rootView = LocalView.current
         // Die Snackbar-Dauer bleibt hier unabhängig
         // von den Bedienungshilfen des Geräts.
         CompositionLocalProvider(
            LocalAccessibilityManager provides null,
            androidx.compose.ui.platform.LocalLayoutDirection provides layoutDirection,
         ) {
            AppTheme {
               if (testName.methodName == "providerUsesConcreteKeysDuringEditorToEditorTransitions") {
                  ProviderHarness()
               } else AppNavigation()
            }
         }
      }
      awaitList()
      compose.runOnIdle { assertEquals(1, repository.reads) }
   }

   @org.junit.After fun tearDown() {
      unloadKoinModules(testModule)
   }

   @Test fun systemBackAtRootExitsWithoutRemovingTheListRoot() {
      val activity = generateSequence(rootView.context) {
         (it as? android.content.ContextWrapper)?.baseContext
      }.filterIsInstance<android.app.Activity>().first()
      Espresso.pressBackUnconditionally()
      InstrumentationRegistry.getInstrumentation().waitForIdleSync()
      assertTrue(activity.isFinishing || activity.isDestroyed)
   }

   @Test fun recompositionAndCoveredListDoNotReadAgain() {
      // Die Layout-Richtung erzwingt Recomposition.
      // Der Read-Zähler steigt erst nach dem Pop.
      compose.runOnIdle {
         layoutDirection = androidx.compose.ui.unit.LayoutDirection.Rtl
      }
      compose.waitForIdle()
      compose.runOnIdle { assertEquals(1, repository.reads) }
      openCreate()
      compose.runOnIdle {
         layoutDirection = androidx.compose.ui.unit.LayoutDirection.Ltr
      }
      compose.waitForIdle()
      compose.runOnIdle { assertEquals(1, repository.reads) }
      compose.onNodeWithText(context.getString(R.string.action_cancel), useUnmergedTree = true)
         .performClick()
      awaitList()
      compose.runOnIdle { assertEquals(2, repository.reads) }
   }

   @Test fun createThenCancelReturnsToList() {
      openCreate()
      compose.onNodeWithText(context.getString(R.string.action_cancel), useUnmergedTree = true).performClick()
      awaitList()
      compose.onNodeWithText("Test Person").assertIsDisplayed()
      compose.runOnIdle {
         assertEquals(0, repository.created.size)
         assertEquals(2, repository.reads)
      }
   }

   @Test fun successfulSaveReturnsToListAndSnackbarSurvivesDestinationChange() {
      openCreate()
      compose.onNodeWithText(context.getString(R.string.firstname)).performTextInput("Ada")
      compose.onNodeWithText(context.getString(R.string.lastname)).performTextInput("Lovelace")
      // Bei geöffneter Tastatur muss die Formularaktion im verbleibenden
      // Viewport erreichbar sein.
      compose.onNodeWithText(context.getString(R.string.action_save), useUnmergedTree = true).performScrollTo().performClick()

      val message = context.getString(R.string.message_person_saved, "Ada Lovelace")
      compose.waitUntil(15_000) {
         compose.onAllNodesWithText(context.getString(R.string.people_list)).fetchSemanticsNodes().isNotEmpty() &&
            compose.onAllNodesWithText(message).fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithText(context.getString(R.string.people_list)).assertIsDisplayed()
      compose.onNodeWithText(message).assertIsDisplayed()
      compose.onNodeWithText("Ada Lovelace").assertIsDisplayed()
      assertSnackbarAboveListFab(message)
      compose.runOnIdle {
         assertEquals("Ada Lovelace", repository.created.single().fullName)
         assertEquals(2, repository.reads)
      }
   }

   @Test fun failedSaveKeepsTheEditorOpen_andRetryClosesOnlyAfterSuccess() {
      val gate = CompletableDeferred<Result<Unit>>()
      compose.runOnIdle { repository.createGate = gate }
      openCreate()
      compose.onNodeWithText(context.getString(R.string.firstname)).performTextInput("Ada")
      compose.onNodeWithText(context.getString(R.string.lastname)).performTextInput("Lovelace")
      Espresso.closeSoftKeyboard()
      compose.onNodeWithText(context.getString(R.string.action_save), useUnmergedTree = true)
         .performScrollTo().performClick()
      compose.waitUntil(15_000) { repository.createStarted }
      compose.runOnIdle {
         gate.complete(Result.failure(IllegalStateException("Controlled save failure")))
      }
      val error = context.getString(R.string.error_person_save)
      awaitMessage(error)
      compose.onNodeWithText(context.getString(R.string.person_create)).assertIsDisplayed()
      compose.onNodeWithTag("personSnackbarHost:null").assertIsDisplayed()
      compose.onNodeWithText("Ada", useUnmergedTree = true).assertExists()
      compose.runOnIdle {
         assertTrue(repository.created.isEmpty())
         assertEquals(1, repository.reads)
      }
      dismissMessage(error)

      // Der erneute Speicherversuch verwendet denselben
      // Visit mit dem erhaltenen Formular.
      compose.runOnIdle { repository.createGate = null }
      compose.onNodeWithText(context.getString(R.string.action_save), useUnmergedTree = true)
         .performScrollTo().performClick()
      awaitList()
      val message = context.getString(R.string.message_person_saved, "Ada Lovelace")
      awaitMessage(message)
      assertSnackbarAboveListFab(message)
      compose.runOnIdle {
         assertEquals("Ada Lovelace", repository.created.single().fullName)
         assertEquals(2, repository.reads)
      }
   }

   @Test fun deleteConfirmationSnackbarStaysAboveListFab() {
      compose.onNodeWithText("Test Person").performTouchInput { swipeLeft() }

      val message = context.getString(R.string.message_person_remove_confirm, "Test Person")
      compose.waitUntil(15_000) {
         compose.onAllNodesWithText(message).fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithText(message).assertIsDisplayed()
      compose.onNodeWithText(context.getString(R.string.action_confirm)).assertIsDisplayed()
      assertSnackbarAboveListFab(message)
      compose.runOnIdle { assertEquals(0, repository.removed.size) }
   }

   @Test fun systemBackReturnsFromPersonToList() {
      openCreate()
      Espresso.pressBack()
      awaitList()
      compose.onNodeWithText("Test Person").assertIsDisplayed()
      compose.runOnIdle {
         assertEquals(0, repository.created.size)
         assertEquals(2, repository.reads)
      }
   }

   @Test fun loadingAndFailureStayBelowTheToolbar_andRetryRestoresTheForm() {
      val gate = CompletableDeferred<Result<Person?>>()
      compose.runOnIdle { repository.findGate = gate }
      compose.onNodeWithText("Test Person").performClick()
      val title = context.getString(R.string.person_detail)
      compose.waitUntil(15_000) {
         compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithText(title).assertIsDisplayed()
      val progress = compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()
      assertTrue(progress.getUnclippedBoundsInRoot().top >=
         compose.onNodeWithText(title).getUnclippedBoundsInRoot().bottom)

      compose.runOnIdle { gate.complete(Result.failure(IllegalStateException("Controlled load failure"))) }
      val failure = context.getString(R.string.error_person_load)
      compose.waitUntil(15_000) {
         compose.onAllNodesWithText(failure).fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithText(failure).assertIsDisplayed()
      compose.onNodeWithText(title).assertIsDisplayed()
      compose.runOnIdle { repository.findGate = null }
      compose.onNodeWithText(context.getString(R.string.action_retry)).performClick()
      compose.waitUntil(15_000) {
         compose.onAllNodesWithText("Test", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithText("Test", useUnmergedTree = true).assertIsDisplayed()
      compose.onNodeWithText(context.getString(R.string.action_cancel), useUnmergedTree = true)
         .performScrollTo().performClick()
      awaitList()
   }

   @Test fun savingOverlayKeepsTheToolbarVisible_andBlocksCancelAndBack() {
      val gate = CompletableDeferred<Result<Unit>>()
      compose.runOnIdle { repository.createGate = gate }
      openCreate()
      compose.onNodeWithText(context.getString(R.string.firstname)).performTextInput("Ada")
      compose.onNodeWithText(context.getString(R.string.lastname)).performTextInput("Lovelace")
      Espresso.closeSoftKeyboard()
      compose.onNodeWithText(context.getString(R.string.action_save), useUnmergedTree = true)
         .performScrollTo().performClick()
      compose.waitUntil(15_000) { repository.createStarted }

      val title = context.getString(R.string.person_create)
      compose.onNodeWithText(title).assertIsDisplayed()
      compose.onNodeWithContentDescription(context.getString(R.string.action_save)).assertIsNotEnabled()
      compose.onNodeWithText(context.getString(R.string.action_cancel))
         .assertIsNotEnabled()
      val progress = compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()
      assertTrue(progress.getUnclippedBoundsInRoot().top >=
         compose.onNodeWithText(title).getUnclippedBoundsInRoot().bottom)
      Espresso.pressBack()
      compose.onNodeWithText(title).assertIsDisplayed()
      compose.runOnIdle { gate.complete(Result.success(Unit)) }
      awaitList()
      compose.runOnIdle { assertEquals(1, repository.created.size) }
   }

   @Test fun oldVisitCannotCloseReopenedPerson_duringOverlappingTransitions() {
      compose.onNodeWithText("Test Person").performClick()
      compose.waitUntil(15_000) { personEffects.size == 1 }
      compose.waitForIdle()
      val old = personEffects.single()
      compose.mainClock.autoAdvance = false
      val started = compose.mainClock.currentTime
      runBlocking { old.emit(PersonEffect.NavigateBack(BackReason.Cancel)) }
      advanceUntil { compose.onAllNodesWithTag("peopleCreateFab").fetchSemanticsNodes().isNotEmpty() }
      emitPeople(PeopleEffect.NavigateTo("test-person"))
      advanceUntil { personEffects.size == 2 }
      assertTrue("The old visit must still be transitioning", compose.mainClock.currentTime - started < 600)
      runBlocking { old.emit(PersonEffect.NavigateBack(BackReason.Cancel)) }
      checkTransition()
      compose.mainClock.autoAdvance = true
      compose.onNodeWithTag("personSnackbarHost:test-person").assertExists()
      compose.onNodeWithText(context.getString(R.string.person_detail)).assertIsDisplayed()
      compose.runOnIdle { assertEquals(2, personEffects.size) }
      compose.onNodeWithText(context.getString(R.string.action_cancel), useUnmergedTree = true)
         .performScrollTo().performClick()
      awaitList()
   }

   private fun advanceUntil(condition: () -> Boolean) {
      repeat(20) {
         compose.mainClock.advanceTimeByFrame()
         compose.waitForIdle()
         assertTrue(hostCount() <= 1)
         if (condition()) return
      }
      error("Navigation did not compose the expected entry within 20 frames")
   }

   @Test fun queuedMessagesSurviveRapidTransitions_withOneHost() {
      emitPeople(PeopleEffect.ShowError("First queued message"))
      awaitMessage("First queued message")
      emitPeople(PeopleEffect.ShowMessage("Second queued message"))
      emitPeople(PeopleEffect.ShowMessage("Third queued message"))
      compose.mainClock.autoAdvance = false
      repeat(2) {
         emitPeople(PeopleEffect.NavigateTo(null))
         checkTransition("First queued message")
         emitPerson(PersonEffect.NavigateBack(BackReason.Cancel))
         checkTransition("First queued message")
      }
      compose.mainClock.autoAdvance = true
      awaitMessage("First queued message")
      dismissMessage("First queued message")
      awaitMessage("Second queued message")
      dismissMessage("Second queued message")
      awaitMessage("Third queued message")
      assertEquals(1, hostCount())
      dismissMessage("Third queued message")
   }

   @Test fun actionSnackbarSurvivesPushAndPop_andConfirmsOnlyOnce() {
      compose.onNodeWithText("Test Person").performTouchInput { swipeLeft() }
      val message = context.getString(R.string.message_person_remove_confirm, "Test Person")
      awaitMessage(message)
      openCreate()
      awaitMessage(message)
      compose.onNodeWithTag("personSnackbarHost:null").assertIsDisplayed()
      Espresso.pressBack()
      awaitList()
      awaitMessage(message)
      assertSnackbarAboveListFab(message)
      compose.runOnIdle { assertTrue(repository.removed.isEmpty()) }
      compose.onNodeWithText(context.getString(R.string.action_confirm)).performClick()
      compose.waitUntil(15_000) { repository.removed.size == 1 }
      compose.runOnIdle { assertEquals("test-person", repository.removed.single().id) }
   }

   @Test fun editorSnackbarStaysAboveIme_andFieldsAndButtonsRemainReachable() {
      openCreate()
      listOf(R.string.firstname, R.string.lastname, R.string.email, R.string.phone).forEach {
         compose.onNodeWithText(context.getString(it)).performScrollTo().performClick()
         assertEquals(1, hostCount())
      }
      emitPerson(PersonEffect.ShowError("Editor keyboard message"))
      awaitMessage("Editor keyboard message")
      val ime = ViewCompat.getRootWindowInsets(rootView)
         ?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
      assertTrue("The keyboard must be visible", ime > 0)
      val bottom = compose.onNodeWithText("Editor keyboard message").fetchSemanticsNode().boundsInRoot.bottom
      assertTrue("Snackbar must be above the keyboard", bottom <= rootView.height - ime + 2f)
      dismissMessage("Editor keyboard message")
      compose.onNodeWithText(context.getString(R.string.action_save), useUnmergedTree = true)
         .performScrollTo().assertIsDisplayed()
      compose.onNodeWithText(context.getString(R.string.action_cancel), useUnmergedTree = true)
         .performScrollTo().assertIsDisplayed()
      // Die Toolbar übernimmt den Statusleisten-Inset einmal über Material 3.
      val status = ViewCompat.getRootWindowInsets(rootView)
         ?.getInsets(WindowInsetsCompat.Type.statusBars())?.top ?: 0
      val titleTop = compose.onNodeWithText(context.getString(R.string.person_create))
         .fetchSemanticsNode().boundsInRoot.top
      assertTrue(titleTop >= status)
      assertTrue(titleTop < status + 64 * context.resources.displayMetrics.density)
      Espresso.closeSoftKeyboard()
      compose.onNodeWithText(context.getString(R.string.action_cancel), useUnmergedTree = true)
         .performScrollTo().performClick()
      awaitList()
   }

   @Test fun predictiveBackKeepsOneHostOnCancelAndCompletion() {
      val edge = ViewCompat.getRootWindowInsets(rootView)
         ?.getInsets(WindowInsetsCompat.Type.systemGestures())?.left ?: 0
      org.junit.Assume.assumeTrue("Gesture navigation is required", edge > 0)
      openCreate()
      emitPerson(PersonEffect.ShowError("Predictive message"))
      awaitMessage("Predictive message")
      edgeBack(cancel = true)
      compose.runOnIdle { assertEquals(1, repository.reads) }
      compose.onNodeWithTag("personSnackbarHost:null").assertIsDisplayed()
      awaitMessage("Predictive message")
      edgeBack(cancel = false)
      awaitList()
      compose.runOnIdle { assertEquals(2, repository.reads) }
      awaitMessage("Predictive message")
      compose.onNodeWithTag("peopleSnackbarHost").assertIsDisplayed()
      dismissMessage("Predictive message")
   }

   @Test fun hostChangeRestartsTheCurrentMessagesTimeout() {
      emitPeople(PeopleEffect.ShowMessage("Timeout handoff"))
      awaitMessage("Timeout handoff")
      SystemClock.sleep(2_500)
      openCreate()
      awaitMessage("Timeout handoff")
      SystemClock.sleep(2_000)
      // Beim Wechsel des Hosts beginnt die Anzeigedauer
      // von vier Sekunden erneut.
      compose.onNodeWithText("Timeout handoff").assertIsDisplayed()
      assertEquals(1, hostCount())
      compose.waitUntil(8_000) {
         compose.onAllNodesWithText("Timeout handoff").fetchSemanticsNodes().isEmpty()
      }
   }

   @Test fun providerUsesConcreteKeysDuringEditorToEditorTransitions() {
      compose.runOnIdle {
         assertTrue(harnessNavigator.navigateTo(
            from = PeopleKey,
            destination = PersonKey(personId = "test-person"),
         ))
      }
      checkTransition()
      compose.onNodeWithTag("personSnackbarHost:test-person").assertExists()
      compose.runOnIdle {
         assertTrue(harnessNavigator.navigateTo(
            from = harnessNavState.backStack.last(),
            destination = PersonKey(personId = "second-person"),
         ))
      }
      checkTransition()
      compose.onNodeWithTag("personSnackbarHost:second-person").assertExists()
      compose.onNodeWithTag("personSnackbarHost:test-person").assertDoesNotExist()
      compose.runOnIdle {
         assertTrue(harnessNavigator.navigateBack(from = harnessNavState.backStack.last()))
      }
      checkTransition()
      compose.onNodeWithTag("personSnackbarHost:test-person").assertExists()
      // Der EntryProvider verwendet wertgleiche Kopien der NavKeys.
      compose.runOnIdle {
         val restoredKey = (harnessNavState.backStack.last() as PersonKey).copy()
         assertTrue(harnessNavState.isActive(restoredKey))
      }
      checkTransition()
      assertEquals(1, hostCount())
      compose.onNodeWithTag("personSnackbarHost:test-person").assertExists()
      compose.mainClock.autoAdvance = true
      compose.onNodeWithText(context.getString(R.string.action_cancel), useUnmergedTree = true)
         .performScrollTo().performClick()
      compose.onNodeWithTag("peopleSnackbarHost").assertExists()
   }

   @Composable
   private fun ProviderHarness() {
      harnessNavState = rememberSingleNavigationState(startKey = PeopleKey)
      harnessNavigator = remember(harnessNavState) { SingleNavigator(harnessNavState) }
      val timing = koinInject<AppTiming>()
      val controller = rememberSnackbarController(harnessSnackbarState)
      val peopleViewModel = koinViewModel<PeopleViewModel>()
      // Die Entry-Funktion liest erst beim Komponieren, ob der Visit aktiv ist.
      val provider = remember {
         entryProvider<NavKey> {
            entry<PeopleKey> { key ->
               PeopleAdapter(
                  viewModel = peopleViewModel,
                  snackbarHostState = harnessSnackbarState,
                  isActiveDestination = harnessNavState.isActive(key),
                  onMessage = controller::showMessage,
                  onError = controller::showError,
                  onConfirmRemove = { message, actionLabel, personId ->
                     controller.showAction(
                        message = message,
                        actionLabel = actionLabel,
                        onAction = {
                           peopleViewModel.onIntent(PeopleIntent.ConfirmRemove(personId))
                        },
                     )
                  },
                  onNavigateTo = { personId ->
                     harnessNavigator.navigateTo(
                        from = key,
                        destination = PersonKey(personId = personId),
                     )
                  },
               )
            }
            entry<PersonKey> { storedKey ->
               // Nach State Restoration kann eine andere Key-Instanz
               // denselben Visit bezeichnen.
               val key = storedKey.copy()
               val viewModel = koinViewModel<PersonViewModel> {
                  parametersOf(key.personId)
               }
               PersonAdapter(
                  viewModel = viewModel,
                  snackbarHostState = harnessSnackbarState,
                  isActiveDestination = harnessNavState.isActive(key),
                  onMessage = controller::showMessage,
                  onError = controller::showError,
                  onNavigateBack = { reason ->
                     harnessNavigator.navigateBack(
                        from = key,
                        reason = when (reason) {
                           BackReason.Save -> PopReason.SAVE
                           BackReason.Cancel -> PopReason.CANCEL
                        },
                     )
                  },
               )
            }
         }
      }
      SingleNavDisplay(
         navState = harnessNavState,
         onSystemBack = harnessNavigator::onSystemBack,
         animationDuration = timing.animationDuration,
         entryProvider = provider,
      )
   }

   private fun hostCount(): Int = compose.onAllNodes(
      SemanticsMatcher("Snackbar host") { node ->
         val tag = node.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.TestTag)
         tag == "peopleSnackbarHost" || tag?.startsWith("personSnackbarHost:") == true
      }, useUnmergedTree = true,
   ).fetchSemanticsNodes().size

   private fun checkTransition(message: String? = null) {
      compose.mainClock.autoAdvance = false
      repeat(8) {
         compose.mainClock.advanceTimeBy(100)
         assertTrue("At most one host may own the shared state", hostCount() <= 1)
         if (message != null) {
            assertTrue(compose.onAllNodesWithText(message).fetchSemanticsNodes().size <= 1)
         }
      }
      assertEquals(1, hostCount())
   }

   private fun emitPeople(effect: PeopleEffect) = runBlocking { peopleEffects.emit(effect) }
   private fun emitPerson(effect: PersonEffect) = runBlocking { personEffects.last().emit(effect) }
   private fun awaitMessage(message: String) {
      compose.waitUntil(15_000) { compose.onAllNodesWithText(message).fetchSemanticsNodes().isNotEmpty() }
      compose.onNodeWithText(message).assertIsDisplayed()
      assertEquals(1, hostCount())
   }
   private fun dismissMessage(message: String) {
      compose.onNode(
         SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss) and hasAnyDescendant(hasText(message)),
         useUnmergedTree = true,
      ).performSemanticsAction(SemanticsActions.Dismiss) { it() }
   }

   private fun edgeBack(cancel: Boolean) {
      val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
      val downTime = SystemClock.uptimeMillis()
      val y = rootView.height * 0.4f
      fun send(action: Int, x: Float) {
         val event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, y, 0)
         event.source = InputDevice.SOURCE_TOUCHSCREEN
         try {
            check(automation.injectInputEvent(event, true))
         }
         finally {
            event.recycle()
         }
      }
      send(MotionEvent.ACTION_DOWN, 1f)
      for (step in 1..12) {
         SystemClock.sleep(16)
         send(MotionEvent.ACTION_MOVE, rootView.width * 0.5f * step / 12)
         assertTrue(hostCount() <= 1)
      }
      if (cancel) {
         for (step in 11 downTo 0) {
            SystemClock.sleep(16)
            send(MotionEvent.ACTION_MOVE, 1f + rootView.width * 0.5f * step / 12)
         }
      }
      send(MotionEvent.ACTION_UP, if (cancel) 1f else rootView.width * 0.5f)
      automation.waitForIdle(100, 3_000)
      compose.waitForIdle()
   }

   private fun openCreate() {
      compose.onNodeWithText(context.getString(R.string.action_create), useUnmergedTree = true).performClick()
      compose.waitUntil(15_000) {
         compose.onAllNodesWithText(context.getString(R.string.person_create)).fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithText(context.getString(R.string.person_create)).assertIsDisplayed()
   }

   private fun awaitList() {
      compose.waitUntil(15_000) {
         compose.onAllNodesWithText("Test Person").fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithText(context.getString(R.string.people_list)).assertIsDisplayed()
   }

   private fun assertSnackbarAboveListFab(message: String) {
      val snackbarBottom = compose.onNodeWithText(message).getUnclippedBoundsInRoot().bottom
      val fabTop = compose.onNodeWithTag("peopleCreateFab").getUnclippedBoundsInRoot().top
      assertTrue("Snackbar must remain above the list FAB", snackbarBottom < fabTop)
   }

   private class RecordingRepository : IPersonRepository, IPersonReadModel {
      private val initial = Person(firstName = "Test", lastName = "Person", id = "test-person")
      private val people = MutableStateFlow(Result.success(listOf(initial)))
      val created = mutableListOf<Person>()
      val removed = mutableListOf<Person>()
      var findGate: CompletableDeferred<Result<Person?>>? = null
      var createGate: CompletableDeferred<Result<Unit>>? = null
      @Volatile var createStarted = false

      @Volatile var reads = 0
      override suspend fun selectListItems(): Result<List<PersonListItem>> {
         reads++
         return people.value.map { persons ->
            persons.map { PersonListItem(it.id, it.fullName, it.email, it.phone, it.imagePath) }
         }
      }
      override suspend fun findById(id: String): Result<Person?> =
         findGate?.await() ?: Result.success(people.value.getOrThrow().find { it.id == id })
      override suspend fun create(person: Person): Result<Unit> {
         createStarted = true
         val result = createGate?.await() ?: Result.success(Unit)
         result.onSuccess {
            created += person
            people.value = Result.success(people.value.getOrThrow() + person)
         }
         return result
      }
      override suspend fun update(person: Person): Result<Unit> = Result.success(Unit)
      override suspend fun remove(person: Person): Result<Unit> {
         removed += person
         people.value = Result.success(people.value.getOrThrow().filterNot { it.id == person.id })
         return Result.success(Unit)
      }
   }
}
