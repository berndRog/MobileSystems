package de.rogallab.mobile.shared.data.local.io

import android.content.Context
import android.os.Build
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ImageMediaStoreInstrumentedTest {

   private val _context =
      ApplicationProvider.getApplicationContext<Context>()

   private val _mediaStore = ImageMediaStore(
      context = _context,
      _ioDispatcher = Dispatchers.IO,
   )

   private fun createSourceFile(): File =
      File(
         _context.cacheDir,
         "media-store-${UUID.randomUUID()}.jpg"
      ).apply {
         writeBytes(byteArrayOf(1, 2, 3, 4, 5))
      }

   @Test
   fun exportAndDeleteImage_scopedMediaStore_roundTripsEntry() = runTest {
      // From Android 10 on, the implementation uses scoped storage.
      // The test checks this storage path on a device or emulator.
      assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)

      val sourceFile = createSourceFile()
      val displayName = "export-${UUID.randomUUID()}.jpg"

      val imageUri = _mediaStore
         .exportImageToMediaStore(
            imagePath = sourceFile.absolutePath,
            groupName = "MobileSystemsTests",
            fileName = displayName,
         )
         .getOrThrow()

      assertEquals("content", imageUri.scheme)

      _context.contentResolver.query(
         imageUri,
         arrayOf(MediaStore.Images.Media.DISPLAY_NAME),
         null,
         null,
         null,
      )!!.use { cursor ->
         assertTrue(cursor.moveToFirst())
         assertEquals(displayName, cursor.getString(0))
      }

      val deleteResult =
         _mediaStore.deleteImageFromMediaStore(imageUri)

      assertTrue(deleteResult.isSuccess)

      _context.contentResolver.query(
         imageUri,
         arrayOf(MediaStore.Images.Media._ID),
         null,
         null,
         null,
      )!!.use { cursor ->
         assertEquals(0, cursor.count)
      }

      sourceFile.delete()
   }
}
