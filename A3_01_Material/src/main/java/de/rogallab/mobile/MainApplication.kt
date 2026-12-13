package de.rogallab.mobile

import android.app.Application
import de.rogallab.mobile.data.local.SeedDatabase
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.shared.di.databaseModulePerson
import de.rogallab.mobile.shared.di.imageStorageModule
import de.rogallab.mobile.shared.di.utilitiesModule
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

class MainApplication : Application() {

   private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

   override fun onCreate() {
      super.onCreate()

      // Logging für die Anwendung einrichten.
      Alog.set(
         useAndroidLog = true,
         isVerbose = true,
         isDebug = true,
         isInfo = true,
         isComp = false
      )

      // Koin-Dependency-Injection initialisieren
      Alog.i(TAG, "onCreate(): startKoin{...}")
      startKoin {
         // Koin-Android-Logger verwenden
         androidLogger(Level.DEBUG)
         // Referenz auf den Android-Context
         androidContext(androidContext = this@MainApplication)
         // Module laden
         modules(appModule())
         modules(utilitiesModule())
         modules(databaseModulePerson(Globals.databaseName))
         modules(imageStorageModule(directoryName = Globals.imageDirectoryName))
      }

      // Datenbank mit initialen Daten befüllen.
      val seedDatabase: SeedDatabase = get()
      val job = appScope.launch {
         seedDatabase.seedPerson()
      }
      appScope.launch {
         job.join()   // Wartet auf den Abschluss des Seedings
      }

   }

   companion object {
      private const val TAG = "<-MainApplication"
   }
}