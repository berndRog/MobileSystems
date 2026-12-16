package de.rogallab.mobile.ui.people.create_detail

import android.app.Application
import de.rogallab.mobile.AppTiming
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.people.PersonValidator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PersonLoadCourseTest {
   @get:Rule val mainDispatcherRule = MainDispatcherRule()

   private val strings = FakeStringProvider()
   private val validator = PersonValidator(ApplicationProvider.getApplicationContext())

   @Test
   fun successfulLoad_showsPersonWithoutFailure() = runTest(mainDispatcherRule.testDispatcher) {
      val person = Person(firstName = "Ada", lastName = "Lovelace", id = "person-1")
      val repository = FakePersonRepository().apply { findResult = Result.success(person) }
      val viewModel = PersonViewModel("person-1", repository, strings, validator, EffectDelegate(), AppTiming(0, 0))

      viewModel.effects.test {
         assertTrue(viewModel.stateFlow.value.mode == EditorMode.Loading)
         advanceUntilIdle()

         assertEquals(person, viewModel.stateFlow.value.person)
         assertNull(viewModel.stateFlow.value.loadFailure)
         assertEquals(EditorMode.Ready, viewModel.stateFlow.value.mode)
         expectNoEvents()
         cancelAndIgnoreRemainingEvents()
      }
   }
}
