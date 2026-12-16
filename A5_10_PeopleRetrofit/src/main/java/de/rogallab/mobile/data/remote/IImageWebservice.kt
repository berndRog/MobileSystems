package de.rogallab.mobile.data.remote

import de.rogallab.mobile.data.remote.dtos.ImageUrlDto
import okhttp3.MultipartBody
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface IImageWebservice {
   // Der Upload kennt keine Person. Die Antwort enthält nur die URL.
   // Erst ein späterer Person-Request verweist auf das Bild.
   @Multipart
   @POST("peopleapi/v1/images")
   suspend fun upload(
      @Part file: MultipartBody.Part,
   ): ImageUrlDto
}
