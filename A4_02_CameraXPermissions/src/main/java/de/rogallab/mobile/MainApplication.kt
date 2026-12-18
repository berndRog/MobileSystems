package de.rogallab.mobile

import android.app.Application
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.shared.di.imageStorageModule
import de.rogallab.mobile.shared.di.utilitiesModule
import de.rogallab.mobile.shared.domain.utilities.Alog
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

class MainApplication : Application() {

   override fun onCreate() {
      super.onCreate()

      Alog.set(
         useAndroidLog = true,
         isVerbose = true,
         isDebug = true,
         isInfo = true,
         isComp = false,
      )

      // Initialize Koin dependency injection
      Alog.i(TAG, "onCreate(): startKoin{...}")
      startKoin {
         // Use Koin Android Logger
         androidLogger(Level.DEBUG)
         // Reference to Android context
         androidContext(androidContext = this@MainApplication)
         // Load modules
         modules(appModule())
         modules(utilitiesModule())
         modules(imageStorageModule(Globals.imageDirectoryName))
      }
   }

   companion object {
      private const val TAG = "<-MainApplication"
   }
}
