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
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

/**
 * Composition Root der Anwendung: Registriert Shared-Infrastruktur und fachliche Dienste.
 * API-Seeding läuft unabhängig von Screen-ViewModels in einem anwendungsweiten IO-Scope.
 * SupervisorJob isolates sibling jobs; SeedApi handles seeding failures.
 */
class MainApplication : Application() {

   private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

   override fun onCreate() {
      super.onCreate()

      Alog.set(
         useAndroidLog = true,
         isVerbose = true,
         isDebug = true,
         isInfo = true,
         isComp = false,
      )

      // Koin-Dependency-Injection initialisieren.
      Alog.i(TAG, "onCreate(): startKoin{...}")
      startKoin {
         androidLogger(Level.DEBUG)
         androidContext(androidContext = this@MainApplication)

         // Shared stellt die allgemeine Retrofit- und OkHttp-Infrastruktur bereit.
         modules(
            networkModule(
               baseUrl = Globals.baseUrl,
               isDebug = BuildConfig.DEBUG,
            )
         )

         // A5_10 stellt PeopleImages-spezifischen Webservice-Client und Repository bereit.
         modules(effectModule())

         // Shared-Hilfen und lokaler Bildspeicher.
         modules(utilitiesModule())
         modules(imageStorageModule(Globals.imageDirectoryName))
         modules(appModule())
      }

      // PeopleImagesApi nur bei leerer People-Tabelle mit Seed-Daten befüllen.
      val seedApi: SeedApi = get()
      appScope.launch {
         seedApi.seedPerson()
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
 *   ergänzt PeopleImagesApi sowie die getrennte Übertragung von Bilddateien.
 *
 * - networkModule() aus Shared stellt HttpLoggingInterceptor, OkHttpClient, Json
 *   und Retrofit bereit. Base-URL und Debug-Status kommen aus der konkreten App.
 *
 * - appModule() ergänzt darauf die projektspezifische Schnittstelle
 *   IPersonWebservice. Retrofit erzeugt daraus den Client für den Webservice.
 *
 * - Die Beispieldaten werden vom Android-Client initialisiert: SeedApi prüft
 *   zunächst GET /people/count und sendet die Personen nur an einen leeren Server.
 *
 * - imageStorageModule() bleibt erhalten, weil Galerie, Kamera und Seed zunächst
 *   private lokale Dateien liefern. Nach dem getrennten Upload werden diese
 *   temporären Dateien gelöscht; dauerhaft bleibt die Server-URL erhalten.
 */
