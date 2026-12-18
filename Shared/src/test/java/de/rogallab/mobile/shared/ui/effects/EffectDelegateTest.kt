package de.rogallab.mobile.shared.ui.effects

import app.cash.turbine.test
import de.rogallab.mobile.shared.domain.IEffectSource
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class EffectDelegateTest {

   @Test
   fun emit_deliversEffectToFlow() = runTest {
      val delegate = EffectDelegate<String>()
      val received = async { delegate.effects.first() }

      delegate.emit("saved")

      assertEquals("saved", received.await())
   }

   @Test
   fun emit_preservesOrderOfBufferedEffects() = runTest {
      val delegate = EffectDelegate<String>()

      delegate.emit("first")
      delegate.emit("second")

      delegate.effects.test {
         assertEquals("first", awaitItem())
         assertEquals("second", awaitItem())
         cancelAndIgnoreRemainingEvents()
      }
   }

   @Test
   fun interfaceDelegation_exposesDelegateFlowThroughEffectSource() = runTest {
      val delegate = EffectDelegate<String>()
      val source = TestEffectSource(delegate)

      delegate.emit("delegated")

      assertEquals(
         "delegated",
         source.effects.first()
      )
   }

   private class TestEffectSource(
      delegate: EffectDelegate<String>,
   ) : IEffectSource<String> by delegate
}

/*
 * Test notes
 *
 * - The tests check only the technical task of the EffectDelegate.
 * - A sent Effect must arrive through the provided Flow.
 * - Several buffered Effects must arrive in the order they were sent.
 * - The Kotlin delegation `IEffectSource<E> by EffectDelegate<E>` exposes
 *   the same read-only Effect Flow.
 * - Feature-specific Effects are tested in their own modules on purpose.
 */
