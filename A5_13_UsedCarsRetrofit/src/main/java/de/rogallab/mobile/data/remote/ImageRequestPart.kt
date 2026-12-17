package de.rogallab.mobile.data.remote

import java.io.File
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody

internal fun String.toImageRequestPart(): MultipartBody.Part {

   val file = File(this)
   require(file.isFile) {
      "The selected image file does not exist: $this"
   }

   // Andere Formate lehnt die API mit HTTP 400 ab.
   val contentType = when (file.extension.lowercase()) {
      "jpg", "jpeg" -> "image/jpeg"
      "png" -> "image/png"
      "webp" -> "image/webp"
      else -> "application/octet-stream"
   }.toMediaType()

   return MultipartBody.Part.createFormData(
      "file",
      file.name,
      file.asRequestBody(contentType),
   )
}

/*
 * Didaktik
 * Die Funktion macht aus einem Dateipfad einen Teil eines Multipart-Requests.
 * Name und Medientyp gehören zum Vertrag mit der API. Die Datei selbst liest
 * OkHttp erst beim Senden. Sie liegt deshalb nicht vollständig im Speicher.
 *
 * Lernziele
 * - Sie können aus einer Datei einen MultipartBody.Part erzeugen.
 */
