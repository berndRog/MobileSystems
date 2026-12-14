package de.rogallab.mobile

import android.app.Application
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.di.effectModule
import de.rogallab.mobile.shared.data.network.ApiKeyInterceptor
import de.rogallab.mobile.shared.di.networkModule
import de.rogallab.mobile.shared.di.utilitiesModule
import de.rogallab.mobile.shared.domain.utilities.Alog
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

class MainApplication : Application() {
   override fun onCreate() {
      super.onCreate()

      Alog.set(
         useAndroidLog = true,
         isVerbose = true,
         isDebug = true,
         isInfo = true,
         isComp = false,
      )

      startKoin {
         androidLogger(Level.DEBUG)
         androidContext(this@MainApplication)
         modules(networkModule(
            baseUrl = Globals.baseUrl,
            isDebug = BuildConfig.DEBUG,
            additionalInterceptors = listOf(ApiKeyInterceptor(BuildConfig.NEWS_API_KEY)),
         ))
         modules(appModule())
         modules(effectModule())
         modules(utilitiesModule())
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * - MainApplication startet nur die anwendungsweiten Dienste.
 * - Allgemeine Utilities und IStringProvider kommen aus Shared.
 * - Shared stellt die gemeinsame Netzwerk-Infrastruktur einschließlich
 *   Retrofit, Kotlinx-Json und Fehlerklassifikation bereit.
 *   newsapi.org ergibt automatisch ConnectionPolicy.INTERNET:
 *   validiertes Internet über WLAN oder Mobilfunk.
 * - ApiKeyInterceptor setzt X-Api-Key für die Requests des gemeinsamen
 *   OkHttpClient. Die Retrofit-Schnittstelle definiert die fachlichen
 *   Query-Parameter getrennt von der Authentifizierung.
 * - Room 3, Webservice-Vertrag, ReadModel, lokales Repository
 *    und ViewModels bleiben in A5_11.
 */
