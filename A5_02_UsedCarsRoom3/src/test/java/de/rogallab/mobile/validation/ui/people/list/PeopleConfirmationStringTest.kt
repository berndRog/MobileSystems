package de.rogallab.mobile.validation.ui.people.list

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakePersonReadModel
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PeopleConfirmationStringTest {
   @get:Rule val dispatcherRule = MainDispatcherRule()

   @Test fun confirmation_formatsFullName_inEnglishAndGerman() =
      runTest(dispatcherRule.testDispatcher) {
         val application = ApplicationProvider.getApplicationContext<Context>()
         val person = Person(id = "p1", firstName = "Ada", lastName = "Lovelace")
         for ((language, expected) in listOf(
            "en" to "Really delete Ada Lovelace?",
            "de-DE" to "Wirklich Ada Lovelace löschen?",
         )) {
            val configuration = Configuration(application.resources.configuration).apply {
               setLocale(Locale.forLanguageTag(language))
            }
            // Use Android resources and the real provider, not a formatting fake.
            val context = application.createConfigurationContext(configuration)
            val viewModel = PeopleViewModel(
               _readModel = object : IPersonReadModel by FakePersonReadModel() {
                  override fun observeListItems() = flowOf(
                     Result.success(listOf(PersonListItem(person.id, person.fullName, null, null, null))),
                  )
               },
               _repository = FakePersonRepository(),
               _strings = StringProvider(context),
               effectDelegate = EffectDelegate(),
               _timing = AppTiming(delayRead = 0, delayWrite = 0),
            )
            val store = ViewModelStore().also { it.put("people", viewModel) }
            try {
               advanceUntilIdle()
               viewModel.effects.test {
                  viewModel.onIntent(PeopleIntent.RequestRemove(person.id))
                  advanceUntilIdle()
                  val confirmation = awaitItem() as PeopleEffect.ConfirmRemove
                  assertEquals(expected, confirmation.message)
                  assertEquals(person.id, confirmation.personId)
                  expectNoEvents()
               }
            }
            finally {
               store.clear()
            }
         }
      }
}
