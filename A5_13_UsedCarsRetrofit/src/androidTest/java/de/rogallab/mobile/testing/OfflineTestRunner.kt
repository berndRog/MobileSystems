package de.rogallab.mobile.testing

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.di.effectModule
import de.rogallab.mobile.domain.repositories.IImageRepository
import de.rogallab.mobile.shared.di.imageStorageModule
import de.rogallab.mobile.shared.di.utilitiesModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.dsl.module

class OfflineTestRunner : AndroidJUnitRunner() {
   override fun newApplication(
      classLoader: ClassLoader?,
      className: String?,
      context: Context?,
   ): Application = super.newApplication(classLoader, OfflineTestApplication::class.java.name, context)
}

class OfflineTestApplication : Application() {
   override fun onCreate() {
      super.onCreate()
      // UI tests supply their own read models and repositories.
      startKoin {
         androidContext(this@OfflineTestApplication)
         modules(
            utilitiesModule(),
            imageStorageModule("usedcars-test"),
            effectModule(),
            appModule(),
            module {
               single<IImageRepository> {
                  object : IImageRepository {
                     override suspend fun upload(imagePath: String): Result<String> =
                        Result.success("https://example.test/" + imagePath.substringAfterLast('/'))
                  }
               }
            },
         )
      }
   }
}
