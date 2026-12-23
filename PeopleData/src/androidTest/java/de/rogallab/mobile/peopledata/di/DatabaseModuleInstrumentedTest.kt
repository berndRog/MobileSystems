package de.rogallab.mobile.peopledata.di

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.peopledata.data.local.IPersonDao
import de.rogallab.mobile.peopledata.data.local.Seed
import de.rogallab.mobile.peopledata.data.local.SeedDatabase
import de.rogallab.mobile.peopledata.data.local.database.AppDatabasePerson
import de.rogallab.mobile.shared.domain.images.CameraImageFile
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.images.ImageFileFormat
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.core.module.Module
import org.koin.dsl.koinApplication
import org.koin.dsl.module

@RunWith(AndroidJUnit4::class)
class DatabaseModuleInstrumentedTest {

   @Test
   fun databaseModule_providesDatabaseAndDaoAsSingletons() = withDatabase { koin ->
      val database1 = koin.get<AppDatabasePerson>()
      val database2 = koin.get<AppDatabasePerson>()
      val dao1 = koin.get<IPersonDao>()
      val dao2 = koin.get<IPersonDao>()

      assertSame(database1, database2)
      assertSame(dao1, dao2)
   }

   @Test
   fun databaseModule_providesSeedDatabaseAsSingleton() = withDatabase { koin ->
      assertSame(koin.get<SeedDatabase>(), koin.get<SeedDatabase>())
      assertSame(koin.get<Seed>(), koin.get<Seed>())
   }

   @Test
   fun databaseModule_withoutImageStorage_seedsWithoutDetails() = withDatabase { koin ->
      assertTrue(koin.get<SeedDatabase>().seedPeople(withDetails = false))
      assertEquals(26, koin.get<IPersonDao>().count())
   }

   @Test
   fun databaseModule_withImageStorage_injectsStorage() {
      for (storageFirst in listOf(false, true)) {
         val storage = RecordingImageFileStorage()
         val storageModule = module { single<IImageFileStorage> { storage } }
         withDatabase(
            appModules = { databaseModule ->
               if (storageFirst) listOf(storageModule, databaseModule)
               else listOf(databaseModule, storageModule)
            },
         ) { koin ->
            assertTrue(koin.get<SeedDatabase>().seedPeople(withDetails = true))
            assertTrue(storage.savedImages > 0)
         }
      }
   }

   private fun withDatabase(
      appModules: (Module) -> List<Module> = { listOf(it) },
      test: suspend (Koin) -> Unit,
   ) = runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val databaseName = "shared-module-test-${UUID.randomUUID()}.db"
      val application = koinApplication {
         androidContext(context)
         modules(appModules(databaseModulePerson(databaseName = databaseName)))
      }

      try {
         val database = application.koin.get<AppDatabasePerson>()
         try {
            test(application.koin)
         }
         finally {
            database.close()
         }
      }
      finally {
         application.close()
         context.deleteDatabase(databaseName)
      }
   }

   private class RecordingImageFileStorage : IImageFileStorage {
      var savedImages = 0
         private set

      override suspend fun saveDrawableToAppStorage(
         drawableResId: Int,
         fileName: String,
         format: ImageFileFormat,
         quality: Int,
      ): Result<String> {
         savedImages++
         return Result.success("/test-images/$fileName.jpg")
      }

      override suspend fun copyImageToAppStorage(sourceUri: Uri): Result<String> =
         Result.failure(UnsupportedOperationException())

      override suspend fun createCameraImageFile(): Result<CameraImageFile> =
         Result.failure(UnsupportedOperationException())

      override suspend fun createPrivateImageFile(): Result<String> =
         Result.failure(UnsupportedOperationException())

      override suspend fun confirmCameraImageFile(imagePath: String): Result<String> =
         Result.failure(UnsupportedOperationException())

      override suspend fun deleteImageFromAppStorage(imagePath: String?): Result<Unit> =
         Result.failure(UnsupportedOperationException())
   }
}
