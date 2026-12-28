package de.rogallab.mobile.shared.ui.effects

import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import app.cash.turbine.test
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EffectDispatcherTest {
   private sealed interface Event {
      data class Error(val text: String) : Event
      data class Message(val text: String) : Event
      data class Navigate(val id: Int) : Event
   }

   private data class Request(val resourceId: Int, val args: List<Any>)

   private class Strings : IStringProvider {
      val requests = mutableListOf<Request>()
      var failure: Throwable? = null

      override fun getString(resId: Int, vararg args: Any): String {
         requests += Request(resId, args.toList())
         failure?.let { throw it }
         return "res-$resId:${args.joinToString("|")}"
      }
   }

   private val _delegate = EffectDelegate<Event>()
   private val _strings = Strings()
   private val _output = ByteArrayOutputStream()
   private val _errors = ByteArrayOutputStream()
   private lateinit var _originalOut: PrintStream
   private lateinit var _originalErr: PrintStream

   @Before fun setUp() {
      Alog.set(useAndroidLog = false)
      _originalOut = System.out
      _originalErr = System.err
      System.setOut(PrintStream(_output))
      System.setErr(PrintStream(_errors))
   }

   @After fun tearDown() {
      System.setOut(_originalOut)
      System.setErr(_originalErr)
      Alog.reset()
   }

   private fun dispatcher(
      scope: CoroutineScope,
      messageFactory: ((String) -> Event)? = { Event.Message(it) },
      errorFactory: (String) -> Event = { Event.Error(it) },
   ) = EffectDispatcher(
      _scope = scope,
      _effectDelegate = _delegate,
      _stringProvider = _strings,
      _errorEffect = errorFactory,
      _messageEffect = messageFactory,
      _tag = "DispatcherTest",
   )

   @Test fun resourceError_forwardsArgumentsAndLogsItsCauseExactlyOnce() = runTest {
      val failure = IllegalStateException("write failed")
      dispatcher(this).showError(10, failure, "Ada", 3)

      assertEquals(listOf(Request(10, listOf("Ada", 3))), _strings.requests)
      assertEquals(Event.Error("res-10:Ada|3"), _delegate.effects.first())
      assertEquals(1, _output.toString().lineSequence().count { it.startsWith("E/DispatcherTest:") })
      assertTrue(_output.toString().contains("res-10:Ada|3"))
      assertTrue(_errors.toString().contains("write failed"))
   }

   @Test fun stringError_preservesTextAndLogsItsCauseExactlyOnce() = runTest {
      dispatcher(this).showError("  Already resolved %s  ", IllegalArgumentException("invalid"))
      assertEquals(Event.Error("  Already resolved %s  "), _delegate.effects.first())
      assertTrue(_strings.requests.isEmpty())
      assertEquals(1, _output.toString().lineSequence().count { it.startsWith("E/DispatcherTest:") })
      assertTrue(_errors.toString().contains("invalid"))
   }

   @Test fun errorsWithoutCause_doNotAddErrorLogs() = runTest {
      val effects = dispatcher(this)
      effects.showError(10)
      effects.showError("Validation failed")
      assertEquals(Event.Error("res-10:"), _delegate.effects.first())
      assertEquals(Event.Error("Validation failed"), _delegate.effects.first())
      assertEquals("", _output.toString())
      assertEquals("", _errors.toString())
   }

   @Test fun messages_supportResourcesArgumentsAndUnchangedStrings() = runTest {
      val effects = dispatcher(this)
      effects.showMessage(20, "Ada", 3)
      effects.showMessage("  Already resolved %s  ")
      assertEquals(listOf(Request(20, listOf("Ada", 3))), _strings.requests)
      assertEquals(Event.Message("res-20:Ada|3"), _delegate.effects.first())
      assertEquals(Event.Message("  Already resolved %s  "), _delegate.effects.first())
      assertEquals("", _output.toString())
   }

   @Test fun errorOnlyConfiguration_needsNoMessageFactory() = runTest {
      val effects = dispatcher(this, messageFactory = null)
      effects.showError("Search required")
      effects.emit(Event.Navigate(1))
      assertEquals(Event.Error("Search required"), _delegate.effects.first())
      assertEquals(Event.Navigate(1), _delegate.effects.first())
      assertTrue(_strings.requests.isEmpty())
      assertEquals("", _output.toString())
   }

   @Test fun missingMessageFactory_failsExplicitlyForBothOverloads() = runTest {
      val effects = dispatcher(this, messageFactory = null)
      for (send in listOf<suspend () -> Unit>(
         { effects.showMessage("saved") },
         { effects.showMessage(20) },
      )) {
         try {
            send()
            fail("Expected missing message factory")
         }
         catch (actual: IllegalStateException) {
            assertEquals("No message effect factory configured", actual.message)
         }
      }
      _delegate.effects.test { expectNoEvents() }
   }

   @Test fun launchMethods_deferToTheSuppliedScopeAndReturnCompletingJobs() = runTest {
      val effects = dispatcher(this)
      val cause = IllegalStateException("failed")
      // join waits for the single send. So each assertion checks
      // exactly the started job.
      val sends = listOf<Pair<() -> Job, Event>>(
         { effects.launchEmit(Event.Navigate(1)) } to Event.Navigate(1),
         { effects.launchShowError(10, cause, "Ada", 3) } to Event.Error("res-10:Ada|3"),
         { effects.launchShowError("resolved error", cause) } to Event.Error("resolved error"),
         { effects.launchShowMessage(20, "Grace", 2) } to Event.Message("res-20:Grace|2"),
         { effects.launchShowMessage("resolved message") } to Event.Message("resolved message"),
      )
      for ((send, expected) in sends) {
         val job = send()
         assertFalse(job.isCompleted)
         job.join()
         assertTrue(job.isCompleted)
         assertFalse(job.isCancelled)
         assertEquals(expected, _delegate.effects.first())
      }
      assertEquals(
         listOf(Request(10, listOf("Ada", 3)), Request(20, listOf("Grace", 2))),
         _strings.requests,
      )
      assertEquals(2, _output.toString().lineSequence().count { it.startsWith("E/DispatcherTest:") })
   }

   @Test fun cancellationCause_isRethrownBeforeResourcesFactoriesOrLogging() = runTest {
      var factoryCalls = 0
      val effects = dispatcher(this, errorFactory = { factoryCalls++; Event.Error(it) })
      val cancellation = CancellationException("cancelled")
      for (send in listOf<suspend () -> Unit>(
         { effects.showError(10, cancellation, "unused") },
         { effects.showError("unused", cancellation) },
      )) {
         try {
            send()
            fail("Expected cancellation")
         }
         catch (cancelled: CancellationException) {
            assertSame(cancellation, cancelled)
         }
      }
      assertEquals(0, factoryCalls)
      assertTrue(_strings.requests.isEmpty())
      assertEquals("", _output.toString())
      assertEquals("", _errors.toString())
      _delegate.effects.test { expectNoEvents() }
   }

   @Test fun cancelledCaller_cannotSendEvenWhenTheChannelHasSpace() = runTest {
      var factoryCalls = 0
      val effects = dispatcher(
         this,
         messageFactory = { factoryCalls++; Event.Message(it) },
         errorFactory = { factoryCalls++; Event.Error(it) },
      )
      val sends = listOf<suspend () -> Unit>(
         { effects.emit(Event.Navigate(1)) },
         { effects.showError(10, IllegalStateException("unused")) },
         { effects.showError("unused", IllegalStateException("unused")) },
         { effects.showMessage(20) },
         { effects.showMessage("unused") },
      )
      for (send in sends) {
         val caller = launch {
            currentCoroutineContext().cancel()
            send()
         }
         caller.join()
         assertTrue(caller.isCancelled)
      }
      assertEquals(0, factoryCalls)
      assertTrue(_strings.requests.isEmpty())
      assertEquals("", _output.toString())
      assertEquals("", _errors.toString())
      _delegate.effects.test { expectNoEvents() }
   }

   @Test fun suspendMethods_useTheCallerEvenWhenTheStoredScopeIsCancelled() = runTest {
      val scopeJob = SupervisorJob()
      val scope = CoroutineScope(scopeJob + StandardTestDispatcher(testScheduler))
      scopeJob.cancel()
      val effects = dispatcher(scope)

      effects.showError(10)
      effects.showError("validation")
      effects.showMessage(20)
      effects.showMessage("saved")
      effects.emit(Event.Navigate(1))

      assertEquals(Event.Error("res-10:"), _delegate.effects.first())
      assertEquals(Event.Error("validation"), _delegate.effects.first())
      assertEquals(Event.Message("res-20:"), _delegate.effects.first())
      assertEquals(Event.Message("saved"), _delegate.effects.first())
      assertEquals(Event.Navigate(1), _delegate.effects.first())
      assertFalse(scopeJob.children.any())
   }

   @Test fun cancelledStoredScope_preventsEveryLaunchBody() = runTest {
      val scopeJob = SupervisorJob()
      val scope = CoroutineScope(scopeJob + StandardTestDispatcher(testScheduler))
      scopeJob.cancel()
      val effects = dispatcher(scope)
      val jobs = listOf(
         effects.launchEmit(Event.Navigate(1)),
         effects.launchShowError(10, IllegalStateException("unused")),
         effects.launchShowError("unused", IllegalStateException("unused")),
         effects.launchShowMessage(20),
         effects.launchShowMessage("unused"),
      )
      runCurrent()
      assertTrue(jobs.all { it.isCancelled })
      assertTrue(_strings.requests.isEmpty())
      assertEquals("", _output.toString())
      assertEquals("", _errors.toString())
      _delegate.effects.test { expectNoEvents() }
   }

   @Test fun launchCancellationCause_cancelsTheReturnedJobWithoutAnEffect() = runTest {
      val effects = dispatcher(this)
      val cancellation = CancellationException("cancelled")
      val jobs = listOf(
         effects.launchShowError(10, cancellation),
         effects.launchShowError("unused", cancellation),
      )
      jobs.forEach { it.join() }
      assertTrue(jobs.all { it.isCancelled })
      assertTrue(_strings.requests.isEmpty())
      assertEquals("", _output.toString())
      assertEquals("", _errors.toString())
      _delegate.effects.test { expectNoEvents() }
   }

   @Test fun fullBuffer_suspendsTheCallerAndCancellationRemovesItsPendingSend() = runTest {
      val effects = dispatcher(this)
      var completedSends = 0
      val sender = launch {
         // The count is enough for the buffer of this test configuration.
         // The test checks the suspension; the exact capacity stays open.
         repeat(10_000) {
            effects.emit(Event.Navigate(it))
            completedSends++
         }
      }
      runCurrent()
      assertTrue(sender.isActive)
      assertTrue(completedSends in 1 until 10_000)
      val buffered = completedSends
      sender.cancelAndJoin()

      _delegate.effects.test {
         repeat(buffered) { assertEquals(Event.Navigate(it), awaitItem()) }
         expectNoEvents()
      }
   }

   @Test fun sequentialSuspendCalls_preserveMessageNavigationAndErrorOrder() = runTest {
      val effects = dispatcher(this)
      effects.showMessage(20, "Ada")
      effects.emit(Event.Navigate(1))
      effects.showError("validation")
      _delegate.effects.test {
         assertEquals(Event.Message("res-20:Ada"), awaitItem())
         assertEquals(Event.Navigate(1), awaitItem())
         assertEquals(Event.Error("validation"), awaitItem())
         expectNoEvents()
      }
   }

   @Test fun providerFailures_propagateWithoutFallbackEffects() = runTest {
      val effects = dispatcher(this)
      val failure = IllegalArgumentException("resource failed")
      _strings.failure = failure
      for (send in listOf<suspend () -> Unit>(
         { effects.showError(10) },
         { effects.showMessage(20) },
      )) {
         try {
            send()
            fail("Expected provider failure")
         }
         catch (actual: IllegalArgumentException) {
            assertSame(failure, actual)
         }
      }
      assertEquals("", _output.toString())
      _delegate.effects.test { expectNoEvents() }
   }

   @Test fun factoryFailures_propagateWithoutRecursiveErrorHandling() = runTest {
      val failure = IllegalArgumentException("factory failed")
      val effects = dispatcher(
         this,
         messageFactory = { throw failure },
         errorFactory = { throw failure },
      )
      for (send in listOf<suspend () -> Unit>(
         { effects.showError("error") },
         { effects.showMessage("message") },
      )) {
         try {
            send()
            fail("Expected factory failure")
         }
         catch (actual: IllegalArgumentException) {
            assertSame(failure, actual)
         }
      }
      _delegate.effects.test { expectNoEvents() }
   }
}

/*
 * Test notes
 *
 * The unit tests separate preparation from the hand-off to the Channel.
 * With a test dispatcher they check job completion, order and cancellation.
 * With a full buffer, Effects that were already sent stay available after
 * the sender is cancelled. The tests touch neither SnackbarHostState nor UI.
 */
