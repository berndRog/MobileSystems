package de.rogallab.mobile

import android.app.Application
import androidx.room3.useReaderConnection
import de.rogallab.mobile.data.local.database.AppDatabase
import de.rogallab.mobile.shared.domain.utilities.resultOf
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.di.effectModule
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

/**
 * Application composition root: starts Koin and schedules the initial Room open.
 * Screen ViewModels receive dependencies from Koin rather than constructing storage.
 */
class MainApplication : Application() {
   // Application-wide IO work is independent of a screen's viewModelScope.
   // SupervisorJob isolates sibling jobs; it does not suppress exceptions by itself.
   private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

   override fun onCreate() {
      super.onCreate()
      Alog.set(true, true, true, true, false)
      // Registrations supply database services, feature effects and Shared utilities/images.
      // Definitions are resolved when needed, including the editor's parameterized factories.
      startKoin {
         androidLogger(Level.DEBUG)
         androidContext(this@MainApplication)
         modules(appModule())
         modules(effectModule())
         modules(utilitiesModule())
         modules(imageStorageModule(Globals.imageDirectoryName))
      }
      appScope.launch {
         // Open Room off the main thread; every DAO access also waits for creation.
         resultOf(
            block = {
               get<AppDatabase>().useReaderConnection { }
            }
         ).onFailure { throwable ->
            // resultOf creates the Result; this callback performs the error logging.
            Alog.e("<-MainApplication", "Database initialization failed; opening can be retried", throwable)
         }
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * MainApplication verbindet die technischen Module am Anwendungseinstieg.
 * Das asynchrone Öffnen stößt bei einer neuen Datenbank auch das Seeding an.
 * Ein Fehler wird hier protokolliert; spätere DAO-Zugriffe können erneut öffnen.
 * Application-Scope und ViewModel-Scope haben unterschiedliche Lebensdauern.
 */
