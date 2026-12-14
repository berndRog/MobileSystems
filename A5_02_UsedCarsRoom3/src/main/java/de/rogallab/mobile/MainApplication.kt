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

class MainApplication : Application() {
   private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

   override fun onCreate() {
      super.onCreate()
      Alog.set(true, true, true, true, false)
      startKoin {
         androidLogger(Level.DEBUG)
         androidContext(this@MainApplication)
         modules(appModule())
         modules(effectModule())
         modules(utilitiesModule())
         modules(imageStorageModule(Globals.imageDirectoryName))
      }
      appScope.launch {
         // Room wird im IO-Scope geöffnet. Ein früher DAO-Zugriff wartet
         // gegebenenfalls auf die Initialisierung.
         resultOf(block = {
            get<AppDatabase>().useReaderConnection { }
         }).onFailure { throwable ->
            Alog.e("<-MainApplication", "Database initialization failed; opening can be retried", throwable)
         }
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Allgemeine Dienste kommen aus Shared; die konkrete Room-3-Schicht bleibt
 *   vollständig im A5_02-Modul.
 * - A5_02 erweitert A5_01 um Person -> Car (1:n) und Person <-> Car über
 *   TDrive (m:n), ohne dafür Coordinator oder Undo einzuführen.
 */
