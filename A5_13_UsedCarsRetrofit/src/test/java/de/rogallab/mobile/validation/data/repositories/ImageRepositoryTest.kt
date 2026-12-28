package de.rogallab.mobile.validation.data.repositories

import de.rogallab.mobile.data.remote.IImageWebservice
import de.rogallab.mobile.data.remote.dtos.ImageUrlDto
import de.rogallab.mobile.data.repositories.ImageRepository
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.data.network.ServerUnreachableException
import java.io.File
import java.net.ConnectException
import kotlinx.coroutines.test.runTest
import okhttp3.MultipartBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ImageRepositoryTest {
   @get:Rule val folder = TemporaryFolder()
   private var _requests = 0
   private var _failure: Throwable? = null
   private val _web = object : IImageWebservice {
      override suspend fun upload(file: MultipartBody.Part): ImageUrlDto {
         _requests++
         _failure?.let { throw it }
         return ImageUrlDto("http://127.0.0.1:5082/usedcarsapi/v1/images/a.jpg")
      }
   }
   private val _repository = ImageRepository(_web, NetworkExceptionMapper())

   @Test fun missingFileFailsWithoutARequest() = runTest {
      val missing = File(folder.root, "missing.jpg").path

      assertTrue(_repository.upload(missing).isFailure)
      assertEquals(0, _requests)
   }

   @Test fun networkFailureIsClassified() = runTest {
      val image = folder.newFile("ada.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
      _failure = ConnectException("offline")

      val error = _repository.upload(image.path).exceptionOrNull()

      assertTrue(error is ServerUnreachableException)
      assertEquals(1, _requests)
   }
}
