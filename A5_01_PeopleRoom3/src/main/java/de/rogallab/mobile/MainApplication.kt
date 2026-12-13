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
 * Composition Root der Anwendung: Startet Koin und plant das initiale Öffnen von Room.
 * Screen-ViewModels erhalten Abhängigkeiten von Koin, statt Speicher selbst zu erzeugen.
 */
class MainApplication : Application() {
   // Anwendungsweite IO-Arbeit ist unabhängig vom viewModelScope eines Screens.
   // SupervisorJob isoliert nebenläufige Jobs, unterdrückt aber selbst keine Exceptions.
   private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

   override fun onCreate() {
      super.onCreate()
      Alog.set(true, true, true, true, false)
      // Registrierungen stellen Datenbankdienste, fachliche Effects und Shared-Hilfen/Bilder bereit.
      // Definitionen werden bei Bedarf aufgelöst, auch die parametrisierten Editor-Factories.
      startKoin {
         androidLogger(Level.DEBUG)
         androidContext(this@MainApplication)
         modules(appModule())
         modules(effectModule())
         modules(utilitiesModule())
         modules(imageStorageModule(Globals.imageDirectoryName))
      }
      appScope.launch {
         // Room außerhalb des Main-Thread öffnen; auch jeder DAO-Zugriff wartet auf die Erstellung.
         resultOf(
            block = {
               get<AppDatabase>().useReaderConnection { }
            }
         ).onFailure { throwable ->
            // resultOf erzeugt das Result; dieser Callback protokolliert den Fehler.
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
