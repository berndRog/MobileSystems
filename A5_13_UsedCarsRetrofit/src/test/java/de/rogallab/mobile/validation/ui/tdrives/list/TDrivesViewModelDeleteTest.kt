package de.rogallab.mobile.validation.ui.tdrives.list

import de.rogallab.mobile.ui.tdrives.list.*
import app.cash.turbine.test
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.shared.R as SharedR
import de.rogallab.mobile.shared.data.network.ServerUnreachableException
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakeCarRepository
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.FakeTDriveRepository
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class TDrivesViewModelDeleteTest {
   @get:Rule val mainDispatcherRule = MainDispatcherRule()

   private val _drive = TDrive(
      id = "t1",
      personId = "p1",
      carId = "c1",
      start = Instant.parse("2026-08-30T12:00:00Z"),
    isCompleted = false)

   private fun create(repository: FakeTDriveRepository) = TDrivesViewModel(
      _readModel = repository,
      _repository = repository,
      _strings = FakeStringProvider(),
      effectDelegate = EffectDelegate(),
   ).also { it.onIntent(TDrivesIntent.Read) }

   @Test
   fun requestRemove_emitsConfirmationWithoutDeleting() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = FakeTDriveRepository(listOf(_drive))
      val viewModel = create(repository)
      advanceUntilIdle()

      viewModel.effects.test {
         viewModel.onIntent(TDrivesIntent.RequestRemove(_drive.id))
         advanceUntilIdle()

         val effect = awaitItem() as TDrivesEffect.ConfirmRemove
         assertEquals(_drive.id, effect.tDriveId)
         assertEquals(emptyList<TDrive>(), repository.removed)
         cancelAndIgnoreRemainingEvents()
      }
   }

   @Test
   fun confirmRemove_deletesTestDrive() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = FakeTDriveRepository(listOf(_drive))
      val viewModel = create(repository)
      advanceUntilIdle()

      viewModel.onIntent(TDrivesIntent.ConfirmRemove(_drive.id))
      advanceUntilIdle()

      assertEquals(listOf(_drive), repository.removed)
      assertEquals(emptyList<TDrive>(), viewModel.stateFlow.value.listItems)
   }

   @Test
   fun networkFailure_emitsSharedNetworkMessage() =
      runTest(mainDispatcherRule.testDispatcher) {
         val networkMessage = "Technical connection detail"
         val repository = FakeTDriveRepository(listOf(_drive)).apply {
            removeResult = Result.failure(
               ServerUnreachableException(networkMessage)
            )
         }
         val viewModel = create(repository)
         advanceUntilIdle()

         viewModel.effects.test {
            viewModel.onIntent(TDrivesIntent.ConfirmRemove(_drive.id))
            advanceUntilIdle()

            val error = awaitItem() as TDrivesEffect.ShowError
            assertEquals(FakeStringProvider().getString(SharedR.string.error_server_unreachable), error.message)

            cancelAndIgnoreRemainingEvents()
         }
      }

   @Test
   fun requestRemove_forAMissingEntry_showsAnErrorOnly() =
      runTest(mainDispatcherRule.testDispatcher) {
         val viewModel = create(FakeTDriveRepository())
         advanceUntilIdle()

         viewModel.effects.test {
            viewModel.onIntent(TDrivesIntent.RequestRemove("missing"))
            assertEquals(
               TDrivesEffect.ShowError(FakeStringProvider().getString(R.string.error_tdrive_not_found)),
               awaitItem(),
            )
            expectNoEvents()
         }
      }
}
