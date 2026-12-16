package de.rogallab.mobile

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.util.DebugLogger
import okio.Path.Companion.toOkioPath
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

class MainApplication : Application(), SingletonImageLoader.Factory {
   // Coil ruft diese Funktion einmal auf. Danach teilen sich alle Bilder der
   // App diesen ImageLoader.
   override fun newImageLoader(context: Context): ImageLoader =
      ImageLoader.Builder(context)
         // Der Memory Cache hält fertige Bilder im Arbeitsspeicher.
         .memoryCache {
            MemoryCache.Builder().maxSizePercent(context, 0.20).build()
         }
         // Der Disk Cache hält Bilddateien bis 100 MiB. Android darf dieses
         // Verzeichnis leeren.
         .diskCache {
            DiskCache.Builder()
               .directory(context.cacheDir.resolve("news_images").toOkioPath())
               .maxSizeBytes(100L * 1024 * 1024)
               .build()
         }
         // DebugLogger zeigt in Logcat, woher ein Bild kommt.
         .logger(if (BuildConfig.DEBUG) DebugLogger() else null)
         .build()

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
 * Eine lange Liste zeigt beim Scrollen dieselben Bilder immer wieder. Ohne
 * Cache müsste Coil sie jedes Mal neu laden. Coil sucht zuerst im Memory Cache,
 * dann im Disk Cache und erst zuletzt im Netz.
 *
 * Ein Cache ist keine Datenbank. Android und Coil dürfen Bilder jederzeit
 * entfernen. Die App lädt sie dann neu. Gespeicherte Artikel liegen dagegen in
 * Room.
 *
 * Coil lädt die Bilder über einen eigenen HTTP-Client. Der API-Schlüssel
 * erreicht die fremden Bildserver deshalb nicht.
 *
 * Lernziele
 * - Sie können einen gemeinsamen ImageLoader für die App einrichten.
 * - Sie können Memory Cache und Disk Cache unterscheiden.
 * - Sie können einen Cache von dauerhaft gespeicherten Daten abgrenzen.
 */
