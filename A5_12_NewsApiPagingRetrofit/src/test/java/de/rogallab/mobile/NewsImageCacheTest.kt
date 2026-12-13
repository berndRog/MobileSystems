package de.rogallab.mobile

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import coil3.decode.DataSource
import coil3.request.CachePolicy
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
class NewsImageCacheTest {
   @Test fun images_areReusedFromMemoryThenDisk_withoutAnotherNetworkRequest() = runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val requests = AtomicInteger()
      val apiKeys = mutableListOf<String?>()
      val png = java.io.ByteArrayOutputStream().use { output ->
         javax.imageio.ImageIO.write(java.awt.image.BufferedImage(8, 8,
            java.awt.image.BufferedImage.TYPE_INT_ARGB), "png", output)
         output.toByteArray()
      }
      val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
      server.createContext("/image.png") { exchange ->
         requests.incrementAndGet()
         synchronized(apiKeys) { apiKeys += exchange.requestHeaders.getFirst("X-Api-Key") }
         exchange.responseHeaders.add("Content-Type", "image/png")
         exchange.sendResponseHeaders(200, png.size.toLong())
         exchange.responseBody.use { it.write(png) }
         exchange.close()
      }
      server.start()
      val factory = MainApplication()
      var loader = factory.newImageLoader(context).newBuilder()
         // Die JVM kann Coils plattformspezifischen ImageDecoder nicht ausführen; produktive Caches und Fetcher erhalten.
         .components { add(coil3.decode.BitmapFactoryDecoder.Factory()) }
         .build()
      try {
         val request = ImageRequest.Builder(context)
            .data("http://127.0.0.1:${server.address.port}/image.png")
            .size(32, 32)
            .build()
         val network = loader.execute(request)
         assertTrue("Expected a decoded network image: $network", network is SuccessResult)
         assertEquals(DataSource.NETWORK, (network as SuccessResult).dataSource)
         assertNotNull(loader.memoryCache)
         assertEquals(100L * 1024 * 1024, requireNotNull(loader.diskCache).maxSize)
         assertEquals(DataSource.MEMORY_CACHE, (loader.execute(request) as SuccessResult).dataSource)
         assertEquals(1, requests.get())

         // Den Loader neu erstellen, um die Wiederverwendung des Disk Cache über den Memory Cache hinaus nachzuweisen.
         loader.shutdown()
         loader = factory.newImageLoader(context).newBuilder()
         // Die JVM kann Coils plattformspezifischen ImageDecoder nicht ausführen; produktive Caches und Fetcher erhalten.
         .components { add(coil3.decode.BitmapFactoryDecoder.Factory()) }
         .build()
         assertEquals(DataSource.DISK, (loader.execute(request) as SuccessResult).dataSource)
         assertEquals(1, requests.get())

         // Das Umgehen beider Caches muss tatsächlich erneut laden, nicht bloß schnell anzeigen.
         val uncached = request.newBuilder()
            .memoryCachePolicy(CachePolicy.DISABLED)
            .diskCachePolicy(CachePolicy.DISABLED)
            .build()
         assertEquals(DataSource.NETWORK, (loader.execute(uncached) as SuccessResult).dataSource)
         assertEquals(2, requests.get())

         // Ein gestoppter Quellserver weist die Offline-Wiederverwendung des Disk Cache nach; Memory Cache explizit ausschließen.
         server.stop(0)
         loader.memoryCache?.clear()
         val diskOnly = request.newBuilder()
            .memoryCachePolicy(CachePolicy.DISABLED)
            .build()
         assertEquals(DataSource.DISK, (loader.execute(diskOnly) as SuccessResult).dataSource)
         val networkDisabled = diskOnly.newBuilder()
            .networkCachePolicy(CachePolicy.DISABLED)
            .build()
         assertEquals(DataSource.DISK, (loader.execute(networkDisabled) as SuccessResult).dataSource)
         assertEquals(2, requests.get())

         // Eine URL ohne Disk-Cache-Eintrag garantiert keine Offline-Inhalte.
         val missing = networkDisabled.newBuilder()
            .data("http://127.0.0.1:${server.address.port}/not-cached.png")
            .build()
         assertTrue(loader.execute(missing) is ErrorResult)
         assertEquals(2, requests.get())
         assertTrue(apiKeys.all { it == null })
      } finally {
         loader.diskCache?.clear()
         loader.shutdown()
         server.stop(0)
      }
   }
}
