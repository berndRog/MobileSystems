package de.rogallab.mobile

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4

import org.junit.Test
import org.junit.runner.RunWith

import org.junit.Assert.*

/**
 * Instrumentierter Test, der auf einem Android-Gerät ausgeführt wird.
 *
 * Siehe [testing documentation](http://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
   @Test
   fun useAppContext() {
      // Context der getesteten Anwendung.
      val appContext = InstrumentationRegistry.getInstrumentation().targetContext
      assertEquals(BuildConfig.APPLICATION_ID, appContext.packageName)
   }
}
