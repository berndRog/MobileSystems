package de.rogallab.mobile

import android.app.Application
import de.rogallab.mobile.peopledata.data.local.SeedDatabase
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.di.effectModule
import de.rogallab.mobile.peopledata.di.databaseModulePerson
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

      Alog.set(
         useAndroidLog = true,
         isVerbose = true,
         isDebug = true,
         isInfo = true,
         isComp = false
      )

      Alog.i(TAG, "onCreate(): startKoin{...}")
      // Koin erzeugt ein Objekt erst, wenn eine Klasse es anfordert.
      startKoin {
         androidLogger(Level.DEBUG)
         androidContext(androidContext = this@MainApplication)
         modules(appModule())
         modules(effectModule())
         modules(utilitiesModule())
         modules(databaseModulePerson(Globals.databaseName))
         modules(imageStorageModule(Globals.imageDirectoryName))
      }

      val seedDatabase: SeedDatabase = get()
      // Eine leere Datenbank erhält die Beispieldaten. Der Main Thread bleibt
      // dabei frei.
      val job = _appScope.launch {
         seedDatabase.seedPeople(withDetails = true)
      }
      _appScope.launch {
         job.join()
      }

   }

   companion object {
      private const val TAG = "<-MainApplication"
   }
}

/*
 * Didaktik
 * MainApplication ist der erste eigene Code der App. Sie startet Koin mit den
 * Modulen der App und der Bibliotheken. Klassen können ihre Abhängigkeiten
 * danach über den Konstruktor erhalten.
 *
 * PeopleData liefert Datenbank, DAO und Beispieldaten. Shared liefert den
 * Bildspeicher. Die App legt den Namen der Datenbank und das Bildverzeichnis
 * fest und wählt, wie ausführlich die Beispieldaten sind.
 *
 * Die Beispieldaten entstehen beim Start im Hintergrund. Beim ersten Start ist
 * die Liste zuerst leer. Sie füllt sich, sobald Room die neuen Personen meldet.
 *
 * Der Scope der Application lebt so lange wie der Prozess. Ein viewModelScope
 * endet mit seinem ViewModel. Arbeit für die ganze App gehört deshalb in den
 * Application-Scope.
 *
 * Lernziele
 * - Sie können den Einstieg einer App mit Koin erklären.
 * - Sie können Application-Scope und viewModelScope unterscheiden.
 * - Sie können fertige Module aus einer Library einbinden.
 */
