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

      // Koin erzeugt ein Objekt erst, wenn eine Klasse es anfordert.
      startKoin {
         androidLogger(Level.DEBUG)
         androidContext(this@MainApplication)
         // Shared stellt Retrofit und OkHttp bereit. Der Interceptor ergänzt
         // jeden Request um den API-Schlüssel.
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
 * Didaktik
 * MainApplication ist der erste eigene Code der App. Sie startet Koin mit den
 * Modulen der App und von Shared. Shared liefert Retrofit, OkHttp und Json. Die
 * App gibt die Basis-URL und den API-Schlüssel vor.
 *
 * Der Schlüssel gehört zu jedem Request. Ein Interceptor setzt ihn deshalb an
 * einer Stelle. Der Webservice beschreibt nur die Suche und kennt den Schlüssel
 * nicht.
 *
 * Der Schlüssel steht in local.properties und nicht im Repository. Gradle
 * schreibt ihn in BuildConfig. Damit steckt er aber in jeder APK und lässt sich
 * auslesen. Für ein Lehrbeispiel ist das in Ordnung. Eine echte App ruft die
 * fremde API über einen eigenen Server auf.
 *
 * Lernziele
 * - Sie können den Einstieg einer App mit Koin erklären.
 * - Sie können einen API-Schlüssel über einen Interceptor ergänzen.
 * - Sie können begründen, warum ein Schlüssel nicht ins Repository gehört.
 */
