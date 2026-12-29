package de.rogallab.mobile.validation.ui.people.create_update

import de.rogallab.mobile.ui.people.create_update.*
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IImageRepository
import de.rogallab.mobile.domain.usecases.PersonUcSave
import kotlinx.coroutines.async
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import de.rogallab.mobile.shared.data.local.io.ImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.people.create_update.PersonEditorMode
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GalleryImageIntegrationTest {
   private val _context = ApplicationProvider.getApplicationContext<Context>()

   @Test fun galleryUriIsCopiedToReadablePrivateImageAndPersonState() = runBlocking {
      val storage = ImageFileStorage(_context, "gallery-test-${UUID.randomUUID()}")
      val source = storage.createCameraImageFile().getOrThrow()
      var copiedPath: String? = null
      try {
         // A real JPEG behind a controlled content Uri; no gallery app is launched.
         val bitmap = Bitmap.createBitmap(3, 2, Bitmap.Config.ARGB_8888)
         bitmap.eraseColor(android.graphics.Color.BLUE)
         File(source.imagePath).outputStream().use { output ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 100, output))
         }
         bitmap.recycle()

         val repository = EmptyRepository()
         val imageUrl = "https://example.test/ada.jpg"
         val viewModel = PersonViewModel(
            personId = null,
            _repository = repository,
            _carReadModel = object : de.rogallab.mobile.domain.readmodels.ICarReadModel {
               override suspend fun selectListItems() = Result.success(emptyList<de.rogallab.mobile.domain.readmodels.CarListItem>())
               override suspend fun selectSelectItems() = Result.success(emptyList<de.rogallab.mobile.domain.readmodels.CarSelectItem>())
               override suspend fun findBySellerId(sellerId: String) = Result.success(emptyList<de.rogallab.mobile.domain.readmodels.SellerCarItem>())
            },
            _strings = StringProvider(_context),
            _validator = PersonValidator(_context),
            _storage = storage,
            _personUcSave = PersonUcSave(
               _personRepository = repository,
               _imageRepository = object : IImageRepository {
                  override suspend fun upload(imagePath: String): Result<String> {
                     assertEquals(copiedPath, imagePath)
                     return Result.success(imageUrl)
                  }
               },
               _imageFileStorage = storage,
            ),
            effectDelegate = EffectDelegate(),
         )

         withContext(Dispatchers.Main) {
            viewModel.onIntent(PersonIntent.GalleryImageSelected(source.contentUri))
         }
         copiedPath = withTimeout(5_000) {
            viewModel.stateFlow.first { it.mode == PersonEditorMode.Ready && it.form.imagePath != null }.form.imagePath
         }

         val copied = File(requireNotNull(copiedPath))
         assertNotEquals(File(source.imagePath).canonicalPath, copied.canonicalPath)
         assertTrue(copied.isFile)
         assertTrue(copied.length() > 0)
         val decoded = BitmapFactory.decodeFile(copied.absolutePath)
         assertEquals(3, decoded.width)
         assertEquals(2, decoded.height)
         decoded.recycle()
         assertEquals(copied.absolutePath, viewModel.stateFlow.value.form.imagePath)
         val saved = async(start = CoroutineStart.UNDISPATCHED) {
            withTimeout(5_000) { viewModel.effects.first() }
         }
         withContext(Dispatchers.Main) {
            viewModel.onIntent(PersonIntent.FirstNameChange("Ada"))
            viewModel.onIntent(PersonIntent.LastNameChange("Lovelace"))
            viewModel.onIntent(PersonIntent.Save)
         }
         assertEquals(PersonEffect.Saved("Ada Lovelace"), saved.await())
         assertEquals(imageUrl, repository.saved?.imagePath)
         org.junit.Assert.assertFalse(copied.exists())
      } finally {
         storage.deleteImageFromAppStorage(copiedPath)
         storage.deleteImageFromAppStorage(source.imagePath)
      }
   }

   private class EmptyRepository : IPersonRepository {
      var saved: Person? = null
      override suspend fun findById(id: String): Result<Person?> = Result.success(null)
      override suspend fun create(person: Person): Result<Unit> {
         saved = person
         return Result.success(Unit)
      }
      override suspend fun update(person: Person): Result<Unit> = Result.success(Unit)
      override suspend fun remove(id: String): Result<Unit> = Result.success(Unit)
   }
}
