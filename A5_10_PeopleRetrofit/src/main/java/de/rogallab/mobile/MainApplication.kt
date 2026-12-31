package de.rogallab.mobile

import android.app.Application
import de.rogallab.mobile.data.remote.SeedApi
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.di.effectModule
import de.rogallab.mobile.shared.di.imageStorageModule
import de.rogallab.mobile.shared.di.networkModule
import de.rogallab.mobile.shared.di.utilitiesModule
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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

   // MainActivity wartet auf diesen Job. Nur die Anwendung setzt ihn.
   lateinit var seedJob: Job
      private set

   override fun onCreate() {
      super.onCreate()

      Alog.set(
         useAndroidLog = true,
         isVerbose = true,
         isDebug = true,
         isInfo = true,
         isComp = false,
      )

      // Koin erzeugt ein Objekt erst, wenn eine Klasse es anfordert.
      Alog.i(TAG, "onCreate(): startKoin{...}")
      startKoin {
         androidLogger(Level.DEBUG)
         androidContext(androidContext = this@MainApplication)

         // Shared stellt Retrofit und OkHttp bereit.
         modules(
            networkModule(
               baseUrl = Globals.baseUrl,
               isDebug = BuildConfig.DEBUG,
            ),
         )

         // Jedes ViewModel erhält seinen eigenen EffectDelegate.
         modules(effectModule())

         // Shared stellt Hilfsdienste und den lokalen Bildspeicher bereit.
         modules(utilitiesModule())
         modules(imageStorageModule(Globals.imageDirectoryName))
         modules(appModule())
      }

      // Der appScope überlebt eine Drehung des Geräts. Das Seeding bricht
      // deshalb nicht ab.
      val seedApi: SeedApi = get<SeedApi>()
      seedJob = _appScope.launch {
         seedApi.seedPeople()
      }
   }

   companion object {
      private const val TAG = "<-MainApplication"
   }
}

/*
 * Didaktik
 * MainApplication ist der erste eigene Code der App. Sie startet Koin mit den
 * Modulen der App und von Shared. Shared liefert Retrofit, OkHttp und Json. Die
 * App gibt nur die Basis-URL vor.
 *
 * Beim Start legt die App Beispieldaten an, falls der Server noch leer ist.
 * Das Seeding läuft im Scope der Application. Dieser Scope lebt so lange wie
 * der Prozess. MainActivity wartet auf den Job und zeigt erst danach die Liste.
 *
 * Lernziele
 * - Sie können den Einstieg einer App mit Koin erklären.
 * - Sie können begründen, warum das Seeding in den Application-Scope gehört.
 */
