package de.rogallab.mobile.shared.domain.utilities

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.coroutines.cancellation.CancellationException

class ResultOfTest {
   @Test
   fun returnsSuccessForSuccessfulOperation() = runTest {
      val result = resultOf(block = { "saved" })

      assertEquals(Result.success("saved"), result)
   }

   @Test
   fun returnsFailureForExpectedException() = runTest {
      val failure = IllegalStateException("write failed")
      val result = resultOf<Unit>(block = { throw failure })

      assertTrue(result.isFailure)
      assertSame(failure, result.exceptionOrNull())
   }

   @Test
   fun propagatesCancellationException() = runTest {
      val cancellation = CancellationException("cancelled")

      try {
         resultOf<Unit>(block = { throw cancellation })
         fail("Cancellation must be thrown")
      }
      catch (cancelled: CancellationException) {
         assertSame(cancellation, cancelled)
      }
   }

   @Test
   fun mapsExceptionToResultFailure() = runTest {
      val original = IllegalStateException("write failed")
      val mapped = IllegalArgumentException("write unavailable", original)
      val result = resultOf<Unit>(
         block = { throw original },
         mapException = { failure ->
            assertSame(original, failure)
            mapped
         },
      )

      assertTrue(result.isFailure)
      assertSame(mapped, result.exceptionOrNull())
   }
}
