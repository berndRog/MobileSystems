package de.rogallab.mobile.testing

import de.rogallab.mobile.domain.repositories.IImageRepository

class FakeImageRepository : IImageRepository {
   var uploadResult: Result<String> = Result.success(IMAGE_URL)
   val uploaded = mutableListOf<String>()

   override suspend fun upload(imagePath: String): Result<String> {
      uploaded += imagePath
      return uploadResult
   }

   companion object {
      const val IMAGE_URL = "http://127.0.0.1:5082/usedcarsapi/v1/images/uploaded.jpg"
   }
}
