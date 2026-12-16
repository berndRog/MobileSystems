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

/**
 * Registriert die Infrastruktur aus Shared und die Abhängigkeiten
 * der Anwendung. Das Seeding läuft im IO-Scope der Anwendung und ist
 * von den ViewModels unabhängig. SupervisorJob isoliert Fehler einzelner Jobs.
 * SeedApi behandelt Fehler beim Seeding.
 */
class MainApplication : Application() {

   private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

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

      // Koin stellt die Abhängigkeiten der Anwendung bereit.
      Alog.i(TAG, "onCreate(): startKoin{...}")
      startKoin {
         androidLogger(Level.DEBUG)
         androidContext(androidContext = this@MainApplication)

         // Shared stellt Retrofit und OkHttp bereit.
         modules(
            networkModule(
               baseUrl = Globals.baseUrl,
               isDebug = BuildConfig.DEBUG,
            )
         )

         // A5_10 ergänzt den Effect-Transport für seine ViewModels.
         modules(effectModule())

         // Shared stellt Hilfsdienste und den lokalen Bildspeicher bereit.
         modules(utilitiesModule())
         modules(imageStorageModule(Globals.imageDirectoryName))
         modules(appModule())
      }

      // SeedApi prüft vor dem Seeding, ob die Personentabelle
      // auf dem Server leer ist. Der appScope überlebt eine Drehung
      // des Geräts. Das Seeding bricht deshalb nicht ab.
      val seedApi: SeedApi = get()
      seedJob = appScope.launch {
         seedApi.seedPeople()
      }
   }

   companion object {
      private const val TAG = "<-MainApplication"
   }
}

/*
 * Didaktik und Lernziele
 *
 * - A5_10_PeopleRetrofit übernimmt UI, Navigation und UDF aus A5_01 und
 *     ergänzt PeopleApi sowie die getrennte Übertragung von Bilddateien.
 *
 * - networkModule() aus Shared stellt HttpLoggingInterceptor,
 *     OkHttpClient, Json und Retrofit bereit. Base-URL und Debug-Status
 *     kommen aus der konkreten App.
 *
 * - appModule() ergänzt darauf die Schnittstellen IPersonWebservice und
 *     IImageWebservice. Retrofit erzeugt daraus die Clients.
 *
 * - Die Beispieldaten werden vom Android-Client initialisiert:
 *     SeedApi prüft zunächst GET /people/count und sendet die Personen
 *     nur an einen leeren Server.
 *
 * - imageStorageModule() bleibt erhalten, weil Galerie, Kamera und Seed
 *     zunächst private lokale Dateien liefern. Nach erfolgreichen
 *     Uploads versucht der Client, die temporären Dateien zu löschen.
 *     Die API verwaltet die Serverbilder.
 */
