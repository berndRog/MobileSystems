package de.rogallab.mobile.shared.ui.common

import android.app.Application
import android.net.Uri
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
   sdk = [35],
   application = Application::class,
)
class ToImageModelTest {

   @Test
   fun ui_contentUriString_returnsUri() {
      val value = "content://images/person/1"

      val model = value.toImageModel()

      assertTrue(model is Uri)
      assertEquals(value, model.toString())
   }

   @Test
   fun ui_fileUriString_returnsUri() {
      val value = "file:///tmp/person.jpg"

      val model = value.toImageModel()

      assertTrue(model is Uri)
      assertEquals(value, model.toString())
   }

   // Coil loads online images from the unchanged URL string.
   @Test
   fun ui_webUrls_stayStrings() {
      for (value in listOf("http://localhost/1.jpg", "https://example.org/1.jpg")) {
         val model: Any = value.toImageModel()

         assertEquals(value, model)
      }
   }

   @Test
   fun ui_plainPath_returnsFile() {
      val value = "/data/user/0/app/files/images/person.jpg"

      val model = value.toImageModel()

      assertTrue(model is File)
      assertEquals(value, (model as File).path)
   }
}
