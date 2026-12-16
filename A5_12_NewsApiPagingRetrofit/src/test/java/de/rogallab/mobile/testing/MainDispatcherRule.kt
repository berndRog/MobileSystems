package de.rogallab.mobile.testing

import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
   val testDispatcher: TestDispatcher = StandardTestDispatcher(),
) : TestWatcher() {

   override fun starting(description: Description) {
      // A deterministic test dispatcher replaces Dispatchers.Main.
      Alog.set(useAndroidLog = false)
      Dispatchers.setMain(testDispatcher)
   }

   override fun finished(description: Description) {
      Dispatchers.resetMain()
      Alog.reset()
   }
}
