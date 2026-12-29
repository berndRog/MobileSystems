package de.rogallab.mobile.validation.ui.people.list

import de.rogallab.mobile.ui.people.list.*
import app.cash.turbine.test
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.readmodels.PersonSelectItem
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PeopleViewModelSwipeTest {

   @get:Rule
   val mainDispatcherRule = MainDispatcherRule()

   private val _ada = Person(
      firstName = "Ada",
      lastName = "Lovelace",
      imagePath = "/images/ada.jpg",
      id = "p1",
   )
   private val _grace = Person(firstName = "Grace", lastName = "Hopper", id = "p2")
   private val _stringProvider = FakeStringProvider()

   private val _adaItem = PersonListItem(_ada.id, "Ada Lovelace", null, null, _ada.imagePath)
   private val _graceItem = PersonListItem(_grace.id, "Grace Hopper", null, null, _grace.imagePath)

   private class FakePersonReadModel(items: List<PersonListItem> = emptyList()) : IPersonReadModel {
      val itemsFlow = MutableStateFlow(Result.success(items))
      var observations = 0
         private set

      override fun observeListItems(): Flow<Result<List<PersonListItem>>> {
         observations++
         return itemsFlow
      }

      override fun observeSelectItems(): Flow<Result<List<PersonSelectItem>>> =
         flowOf(Result.success(emptyList()))
   }

   private fun createViewModel(
      repository: IPersonRepository,
      readModel: FakePersonReadModel,
   ) = PeopleViewModel(
      _readModel = readModel,
      _repository = repository,
      _strings = _stringProvider,
      effectDelegate = EffectDelegate(),
      _timing = de.rogallab.mobile.AppTiming(delayRead = 0, delayWrite = 0),
   )

   @Test
   fun requestRemove_dismissedConfirmationKeepsPerson() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository().apply {
            findResult = Result.success(_ada)
         }
         val readModel = FakePersonReadModel(listOf(_adaItem, _graceItem))
         val viewModel = createViewModel(repository, readModel)
         advanceUntilIdle()

         viewModel.effects.test {
            viewModel.onIntent(PeopleIntent.RequestRemove(_ada.id))
            advanceUntilIdle()

            val effect = awaitItem() as PeopleEffect.ConfirmRemove
            assertEquals(_ada.id, effect.personId)
            assertEquals(
               _stringProvider.getString(
                  R.string.message_person_remove_confirm,
                  _adaItem.fullName,
               ),
               effect.message,
            )
            assertEquals(
               _stringProvider.getString(R.string.action_confirm),
               effect.actionLabel,
            )
            assertEquals(emptyList<String>(), repository.removed)
            assertEquals(listOf(_adaItem, _graceItem), viewModel.stateFlow.value.listItems)

            cancelAndIgnoreRemainingEvents()
         }
         advanceUntilIdle()
         assertEquals(emptyList<String>(), repository.removed)
         assertEquals(listOf(_adaItem, _graceItem), viewModel.stateFlow.value.listItems)
      }

   @Test
   fun confirmRemove_deletesPersonAndUpdatesState() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository().apply {
            findResult = Result.success(_ada)
         }
         val readModel = FakePersonReadModel(listOf(_adaItem, _graceItem))
         val viewModel = createViewModel(repository, readModel)
         advanceUntilIdle()

         viewModel.effects.test {
            viewModel.onIntent(PeopleIntent.RequestRemove(_ada.id))
            advanceUntilIdle()
            val confirmation = awaitItem() as PeopleEffect.ConfirmRemove
            assertEquals(emptyList<String>(), repository.removed)

            viewModel.onIntent(PeopleIntent.ConfirmRemove(confirmation.personId))
            advanceUntilIdle()
            assertTrue(awaitItem() is PeopleEffect.ShowMessage)
            cancelAndIgnoreRemainingEvents()
         }

         assertEquals(listOf(_ada.id), repository.removed)
         // The list changes when the read model emits a new projection.
         assertEquals(listOf(_adaItem, _graceItem), viewModel.stateFlow.value.listItems)
         readModel.itemsFlow.value = Result.success(listOf(_graceItem))
         advanceUntilIdle()
         assertEquals(listOf(_graceItem), viewModel.stateFlow.value.listItems)
      }

   @Test
   fun rejectedConfirmRemove_namesCarsAndTestDrivesAndKeepsPerson() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository().apply {
            findResult = Result.success(_ada)
            removeResult = Result.failure(IllegalStateException("delete failed"))
         }
         val readModel = FakePersonReadModel(listOf(_adaItem, _graceItem))
         val viewModel = createViewModel(repository, readModel)
         advanceUntilIdle()

         viewModel.effects.test {
            viewModel.onIntent(PeopleIntent.ConfirmRemove(_ada.id))
            advanceUntilIdle()

            val error = awaitItem() as PeopleEffect.ShowError
            assertEquals(
               _stringProvider.getString(R.string.error_person_remove),
               error.message,
            )
            assertEquals(emptyList<String>(), repository.removed)
            assertEquals(listOf(_adaItem, _graceItem), viewModel.stateFlow.value.listItems)

            cancelAndIgnoreRemainingEvents()
         }
      }

}
