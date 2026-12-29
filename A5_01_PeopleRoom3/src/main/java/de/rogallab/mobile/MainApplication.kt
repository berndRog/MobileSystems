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
   // Der Scope überdauert einzelne Screens. Der SupervisorJob schützt andere
   // Jobs, wenn ein Job scheitert.
   private val _appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

   override fun onCreate() {
      super.onCreate()
      Alog.set(true, true, true, true, false)
      // Koin erzeugt ein Objekt erst, wenn eine Klasse es anfordert.
      startKoin {
         androidLogger(Level.DEBUG)
         androidContext(this@MainApplication)
         modules(appModule())
         modules(effectModule())
         modules(utilitiesModule())
         modules(imageStorageModule(Globals.imageDirectoryName))
      }
      _appScope.launch {
         // Das frühe Öffnen legt bei einer neuen Datenbank die Beispieldaten
         // an. Der Main Thread bleibt dabei frei.
         resultOf(block = { get<AppDatabase>().useReaderConnection { } })
            .onFailure { throwable ->
               // Die App läuft weiter. Ein späterer Zugriff kann die Datenbank
               // erneut öffnen.
               Alog.e(
                  "<-MainApplication",
                  "Database initialization failed; opening can be retried",
                  throwable,
               )
            }
      }
   }
}

/*
 * Didaktik
 * MainApplication ist der erste eigene Code der App. Sie startet Koin mit den
 * Modulen der App und von Shared. Danach kann jede Klasse ihre Abhängigkeiten
 * über den Konstruktor erhalten.
 *
 * Das Öffnen der Datenbank kann beim ersten Start länger dauern. Es läuft
 * deshalb im Hintergrund. Die Oberfläche bleibt dabei bedienbar.
 *
 * Der Scope der Application lebt so lange wie der Prozess. Ein viewModelScope
 * endet mit seinem ViewModel. Arbeit für die ganze App gehört deshalb in den
 * Application-Scope.
 *
 * Lernziele
 * - Sie können den Einstieg einer App mit Koin erklären.
 * - Sie können Application-Scope und viewModelScope unterscheiden.
 */
