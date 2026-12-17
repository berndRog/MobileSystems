package de.rogallab.mobile.validation.ui.people.list

import de.rogallab.mobile.ui.people.list.*
import app.cash.turbine.test
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PeopleViewModelSwipeTest {

   @get:Rule
   val mainDispatcherRule = MainDispatcherRule()

   private val ada = Person(
      firstName = "Ada",
      lastName = "Lovelace",
      imagePath = "/images/ada.jpg",
      id = "p1",
   )
   private val grace = Person(firstName = "Grace", lastName = "Hopper", id = "p2")
   private val stringProvider = FakeStringProvider()

   private val adaItem = PersonListItem(ada.id, "Ada Lovelace", null, null, ada.imagePath)
   private val graceItem = PersonListItem(grace.id, "Grace Hopper", null, null, grace.imagePath)

   private class FakePersonReadModel(var items: List<PersonListItem> = emptyList()) : IPersonReadModel {
      var reads = 0
         private set

      override suspend fun selectSelectItems() =
         Result.success(emptyList<de.rogallab.mobile.domain.readmodels.PersonSelectItem>())

      override suspend fun selectListItems(): Result<List<PersonListItem>> {
         reads++
         return Result.success(items)
      }
   }

   private fun createViewModel(
      repository: IPersonRepository,
      readModel: FakePersonReadModel,
   ) = PeopleViewModel(
      readModel = readModel,
      repository = repository,
      strings = stringProvider,
      effectDelegate = EffectDelegate(),
   ).also { it.onIntent(PeopleIntent.Read) }

   @Test
   fun requestRemove_dismissedConfirmationKeepsPerson() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository().apply {
            findResult = Result.success(ada)
         }
         val readModel = FakePersonReadModel(listOf(adaItem, graceItem))
         val viewModel = createViewModel(repository, readModel)
         advanceUntilIdle()

         viewModel.effects.test {
            viewModel.onIntent(PeopleIntent.RequestRemove(ada.id))
            advanceUntilIdle()

            val effect = awaitItem() as PeopleEffect.ConfirmRemove
            assertEquals(ada.id, effect.personId)
            assertEquals(
               stringProvider.getString(
                  R.string.message_person_remove_confirm,
                  adaItem.fullName,
               ),
               effect.message,
            )
            assertEquals(
               stringProvider.getString(R.string.action_confirm),
               effect.actionLabel,
            )
            assertEquals(emptyList<String>(), repository.removed)
            assertEquals(listOf(adaItem, graceItem), viewModel.stateFlow.value.listItems)

            cancelAndIgnoreRemainingEvents()
         }
         advanceUntilIdle()
         assertEquals(emptyList<String>(), repository.removed)
         assertEquals(listOf(adaItem, graceItem), viewModel.stateFlow.value.listItems)
      }

   @Test
   fun confirmRemove_deletesPersonAndUpdatesState() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository().apply {
            findResult = Result.success(ada)
         }
         val readModel = FakePersonReadModel(listOf(adaItem, graceItem))
         val viewModel = createViewModel(repository, readModel)
         advanceUntilIdle()

         viewModel.effects.test {
            viewModel.onIntent(PeopleIntent.RequestRemove(ada.id))
            advanceUntilIdle()
            val confirmation = awaitItem() as PeopleEffect.ConfirmRemove
            assertEquals(emptyList<String>(), repository.removed)

            readModel.items = listOf(graceItem)
            viewModel.onIntent(PeopleIntent.ConfirmRemove(confirmation.personId))
            advanceUntilIdle()
            assertTrue(awaitItem() is PeopleEffect.ShowMessage)
            cancelAndIgnoreRemainingEvents()
         }

         assertEquals(listOf(ada.id), repository.removed)
         // The successful delete starts a new read of the server list.
         assertEquals(2, readModel.reads)
         assertEquals(listOf(graceItem), viewModel.stateFlow.value.listItems)
      }

   @Test
   fun failedConfirmRemove_emitsErrorAndKeepsPerson() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository().apply {
            findResult = Result.success(ada)
            removeResult = Result.failure(IllegalStateException("delete failed"))
         }
         val readModel = FakePersonReadModel(listOf(adaItem, graceItem))
         val viewModel = createViewModel(repository, readModel)
         advanceUntilIdle()

         viewModel.effects.test {
            viewModel.onIntent(PeopleIntent.ConfirmRemove(ada.id))
            advanceUntilIdle()

            val error = awaitItem() as PeopleEffect.ShowError
            assertEquals(
               stringProvider.getString(R.string.error_person_remove),
               error.message,
            )
            assertEquals(emptyList<String>(), repository.removed)
            assertEquals(listOf(adaItem, graceItem), viewModel.stateFlow.value.listItems)

            cancelAndIgnoreRemainingEvents()
         }
      }

}
