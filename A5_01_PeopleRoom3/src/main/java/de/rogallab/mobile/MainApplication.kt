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
 * Startet Koin und stößt das erste Öffnen der Room-Datenbank an.
 * Die ViewModels erhalten ihre Abhängigkeiten über Koin.
 */
class MainApplication : Application() {
   // Der Scope für das Öffnen der Datenbank überdauert einzelne Screens.
   // SupervisorJob verhindert, dass der Fehler eines Jobs andere Jobs
   // im selben Scope abbricht.
   private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

   override fun onCreate() {
      super.onCreate()
      Alog.set(true, true, true, true, false)
      // Die Module stellen Datenzugriffe, Effects
      // und Hilfsdienste aus Shared bereit.
      // Koin erzeugt auch den Editor mit seinen beim Aufruf übergebenen
      // Parametern erst bei Bedarf.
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
         resultOf(
            block = {
               get<AppDatabase>().useReaderConnection { }
            }
         ).onFailure { throwable ->
            // Hier wird der von resultOf zurückgegebene
            // Initialisierungsfehler protokolliert.
            Alog.e("<-MainApplication", "Database initialization failed; opening can be retried", throwable)
         }
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * MainApplication verbindet die technischen Module am Anwendungseinstieg. Das
 * asynchrone Öffnen stößt bei einer neuen Datenbank auch das Seeding an. Ein
 * Fehler wird hier protokolliert; spätere DAO-Zugriffe können erneut öffnen.
 * Application-Scope und ViewModel-Scope haben unterschiedliche Lebensdauern.
 */
