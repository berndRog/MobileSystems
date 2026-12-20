package de.rogallab.mobile

import android.app.Application
import de.rogallab.mobile.peopledata.data.local.SeedDatabase
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.peopledata.di.databaseModulePerson
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.GlobalContext.startKoin
import org.koin.core.logger.Level

class MainApplication : Application() {

   // Der Scope überdauert einzelne Screens. Der SupervisorJob schützt andere
   // Jobs, wenn ein Job scheitert.
   private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

   override fun onCreate() {
      super.onCreate()

      Alog.set(
         useAndroidLog = true,
         isVerbose = true,
         isDebug = true,
         isInfo = true,
         isComp = true
      )

      // Koin erzeugt ein Objekt erst, wenn eine Klasse es anfordert.
      startKoin {
         androidLogger(Level.DEBUG)
         androidContext(androidContext = this@MainApplication)
         modules(appModule())
         modules(databaseModulePerson(Globals.databaseName))
      }

      // Eine leere Datenbank erhält die Beispieldaten. Der Main Thread bleibt
      // dabei frei.
      val seedDatabase: SeedDatabase = get()
      val job = appScope.launch {
         seedDatabase.seedPeople(withDetails = false)
      }
      appScope.launch {
         job.join()   // wartet nur auf das Ende der Beispieldaten
      }

   }

   companion object {
      private const val TAG = "<-MainApplication"
   }
}

/*
 * Didaktik
 * MainApplication ist der erste eigene Code der App. Sie startet Koin mit dem
 * Modul der App und dem Datenbankmodul aus PeopleData. Klassen erhalten ihre
 * Abhängigkeiten danach über den Konstruktor.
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
 */
