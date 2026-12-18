package de.rogallab.mobile.data.remote

import de.rogallab.mobile.data.remote.dtos.ImageUrlDto
import okhttp3.MultipartBody
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface IImageWebservice {
   // Der Upload kennt weder Person noch Auto. Die Antwort enthält nur die
   // URL. Erst ein späterer Request für Person oder Auto verweist darauf.
   @Multipart
   @POST("usedcarsapi/v1/images")
   suspend fun upload(
      @Part file: MultipartBody.Part,
   ): ImageUrlDto
}

/*
 * Didaktik
 * Ein Bild ist eine Datei und passt nicht gut in JSON. Multipart überträgt die
 * Datei unverändert. Der Name "file" ist Teil des Vertrags mit der API.
 *
 * Bild, Person und Auto sind getrennte Ressourcen mit eigenen Adressen.
 * Darum gibt es auch getrennte Interfaces.
 *
 * Lernziele
 * - Sie können eine Datei mit Retrofit als Multipart hochladen.
 */
