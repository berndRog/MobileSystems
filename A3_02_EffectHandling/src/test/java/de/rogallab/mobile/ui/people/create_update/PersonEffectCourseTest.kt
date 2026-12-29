package de.rogallab.mobile.ui.people.create_update

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(
   sdk = [35],
   application = Application::class,
)
class PersonEffectCourseTest {

   @get:Rule
   val mainDispatcherRule = MainDispatcherRule()

   private val _repository = FakePersonRepository()
   private val _context = ApplicationProvider.getApplicationContext<android.content.Context>()
   private val _validator = PersonValidator(_context)
   private val _stringProvider = StringProvider(_context)

   @Test
   fun save_successEmitsMessageOnly() = runTest(mainDispatcherRule.testDispatcher) {
      val viewModel = PersonViewModel(null, _repository, _stringProvider, _validator, EffectDelegate(), AppTiming(0, 0))
      viewModel.onIntent(PersonIntent.FirstNameChange("Ada"))
      viewModel.onIntent(PersonIntent.LastNameChange("Lovelace"))

      viewModel.effects.test {
         viewModel.onIntent(PersonIntent.Save)
         assertTrue(viewModel.stateFlow.value.mode == EditorMode.Saving)
         advanceUntilIdle()

         val message = awaitItem() as PersonEffect.ShowMessage
         assertEquals(
            _stringProvider.getString(R.string.message_person_saved, "Ada Lovelace"),
            message.message,
         )
         assertEquals(1, _repository.created.size)
         assertFalse(viewModel.stateFlow.value.mode == EditorMode.Saving)
         expectNoEvents()
         cancelAndIgnoreRemainingEvents()
      }
   }

   @Test
   fun save_createsTwoPeopleWithDifferentIdsAndSuccessMessages() =
      runTest(mainDispatcherRule.testDispatcher) {
         val viewModel = PersonViewModel(null, _repository, _stringProvider, _validator, EffectDelegate(), AppTiming(0, 0))

         viewModel.effects.test {
            for ((firstName, lastName) in listOf("Ada" to "Lovelace", "Grace" to "Hopper")) {
               val id = viewModel.stateFlow.value.form.id
               viewModel.onIntent(PersonIntent.FirstNameChange(firstName))
               viewModel.onIntent(PersonIntent.LastNameChange(lastName))
               viewModel.onIntent(PersonIntent.Save)
               advanceUntilIdle()

               assertEquals(
                  PersonEffect.ShowMessage(
                     _stringProvider.getString(R.string.message_person_saved, "$firstName $lastName"),
                  ),
                  awaitItem(),
               )
               val saved = _repository.created.last()
               assertEquals(id, saved.id)
               assertEquals("$firstName $lastName", saved.fullName)
               val nextState = viewModel.stateFlow.value
               assertEquals(PersonUiState(form = PersonForm(id = nextState.form.id)), nextState)
               assertTrue(id != nextState.form.id)
            }
            assertEquals(2, _repository.created.map { it.id }.toSet().size)
            assertEquals(2, _repository.created.size)
            assertTrue(_repository.updated.isEmpty())
            expectNoEvents()
         }
      }
}
