package de.rogallab.mobile.validation.ui.navigation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation3.runtime.entryProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.R
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.di.effectModule
import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavDisplay
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavigationState
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavigator
import de.rogallab.mobile.shared.ui.navigation.single.rememberSingleNavigationState
import de.rogallab.mobile.ui.navigation.PeopleKey
import de.rogallab.mobile.ui.navigation.PersonKey
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.create_detail.comp.PersonAdapter
import de.rogallab.mobile.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.context.loadKoinModules
import org.koin.core.parameter.parametersOf

/**
 * Shows the real editor in a NavDisplay whose state the test can read.
 * AppNavigation keeps its navigation state private.
 */
@RunWith(AndroidJUnit4::class)
class EditorSystemBackTest {
   @get:Rule val compose = createComposeRule()

   private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
   private lateinit var state: SingleNavigationState
   private lateinit var navigator: SingleNavigator
   private var cancelledCount = 0

   // Other tests unload definitions. Load the production modules again.
   @Before fun setUp() = loadKoinModules(listOf(appModule(), effectModule()))

   @Test fun systemBackInReadyPopsTheEditorWithCancel() {
      // Given: an earlier visit ended with SAVE, and a new editor is ready.
      setContent()
      compose.runOnIdle {
         val saved = PersonKey()
         assertTrue(navigator.navigateTo(from = PeopleKey, destination = saved))
         assertTrue(navigator.navigateBack(from = saved, reason = PopReason.SAVE))
         assertTrue(navigator.navigateTo(from = PeopleKey, destination = PersonKey()))
         assertEquals(PopReason.SAVE, state.popReason)
      }
      val title = context.getString(R.string.person_create)
      compose.waitUntil(15_000) {
         compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithText(title).assertIsDisplayed()

      // When
      Espresso.pressBack()

      // Then: NavDisplay pops the visit without the Cancel intent.
      compose.onNodeWithText("List").assertIsDisplayed()
      compose.runOnIdle {
         assertEquals(listOf(PeopleKey), state.backStack)
         assertEquals(PopReason.CANCEL, state.popReason)
         assertEquals(0, cancelledCount)
      }
   }

   private fun setContent() = compose.setContent {
      state = rememberSingleNavigationState(startKey = PeopleKey)
      navigator = remember(state) { SingleNavigator(state) }
      val snackbarHostState = remember { SnackbarHostState() }
      AppTheme {
         SingleNavDisplay(
            navState = state,
            onSystemBack = navigator::onSystemBack,
            animationDuration = 10,
            entryProvider = entryProvider {
               entry<PeopleKey> { Text("List") }
               entry<PersonKey> { key ->
                  PersonAdapter(
                     viewModel = koinViewModel<PersonViewModel> { parametersOf(key.personId) },
                     snackbarHostState = snackbarHostState,
                     isActiveDestination = state.isActive(key),
                     onSaved = {},
                     onCancelled = { cancelledCount++ },
                     onError = {},
                  )
               }
            },
         )
      }
   }
}
