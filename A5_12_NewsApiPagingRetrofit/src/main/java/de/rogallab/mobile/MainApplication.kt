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
   override fun newImageLoader(context: Context): ImageLoader =
      ImageLoader.Builder(context)
         .memoryCache {
            MemoryCache.Builder().maxSizePercent(context, 0.20).build()
         }
         .diskCache {
            DiskCache.Builder()
               .directory(context.cacheDir.resolve("news_images").toOkioPath())
               .maxSizeBytes(100L * 1024 * 1024)
               .build()
         }
         // Protokolliert MEMORY_CACHE / DISK / NETWORK je Bild ausschließlich in Debug-Builds.
         .logger(if (BuildConfig.DEBUG) DebugLogger() else null)
         // Coil verwendet einen eigenen Bild-Client: Den NewsAPI-Key niemals an Bild-Hosts senden.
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
 * - Shared stellt die gemeinsame Netzwerk-Infrastruktur einschließlich Retrofit,
 *   Kotlinx-Json und Fehlerklassifikation bereit. newsapi.org ergibt automatisch
 *   ConnectionPolicy.INTERNET: validiertes Internet über WLAN oder Mobilfunk.
 * - Nur der API-Key-Interceptor ist projektspezifisch. Er ergänzt einen Header;
 *   NewsAPI verwendet denselben Shared-Client und keinen API-Key in der URL.
 *   Der separate Coil-Bildclient übernimmt diesen Authentifizierungsheader nicht.
 * - Room 3, Webservice-Vertrag, ReadModel, lokales Repository und ViewModels bleiben in dieser App.
 * - Ein Coil-Singleton teilt 20 % Memory-Cache und maximal 100 MiB Disk-Cache
 *   zwischen Suchliste und gespeicherten Artikeln. Bilddateien sind ein Cache,
 *   keine garantierte Offline-Kopie; Android darf cacheDir bereinigen.
 * - cachedIn speichert Paging-Seiten im ViewModel; Coil speichert Bilder.
 *   Room speichert ausschließlich die vom Benutzer ausgewählten Artikel.
 */
