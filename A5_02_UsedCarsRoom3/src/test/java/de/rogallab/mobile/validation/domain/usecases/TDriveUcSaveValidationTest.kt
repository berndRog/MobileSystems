package de.rogallab.mobile.validation.domain.usecases

import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.domain.usecases.TDriveUcSave
import de.rogallab.mobile.testing.FakeTDriveRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Instant

class TDriveUcSaveValidationTest {
   @Test fun failedReadWritesNothing() = runTest {
      val failure = IllegalStateException("read failed")
      val repository = FakeTDriveRepository().apply {
         findByCarIdResult = Result.failure(failure)
      }
      val drive = TDrive("d1", "p1", "golf", Instant.parse("2026-08-04T15:00:00Z"), false)

      val result = TDriveUcSave(_repository = repository)(drive, isNew = true)

      assertSame(failure, result.exceptionOrNull())
      assertTrue(repository.created.isEmpty())
      assertTrue(repository.updated.isEmpty())
   }
}
