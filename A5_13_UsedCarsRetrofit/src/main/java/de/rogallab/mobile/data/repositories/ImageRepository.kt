package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.remote.IImageWebservice
import de.rogallab.mobile.data.remote.toImageRequestPart
import de.rogallab.mobile.domain.repositories.IImageRepository
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.resultOf

class ImageRepository(
   private val _webservice: IImageWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : IImageRepository {

   override suspend fun upload(imagePath: String): Result<String> =
      resultOf(
         block = {
            // Eine fehlende Datei scheitert schon vor dem Request.
            val imageUrl = _webservice.upload(imagePath.toImageRequestPart()).imageUrl
            Alog.d(TAG, "upload: $imageUrl")
            imageUrl
         },
         mapException = _networkExceptionMapper::map,
      )

   companion object {
      private const val TAG = "<-ImageRepository"
   }
}

/*
 * Didaktik
 * Das Repository verbirgt den Upload vor der Domain. Nach außen nimmt es einen
 * Dateipfad und liefert eine URL. Multipart und Retrofit bleiben im Inneren.
 *
 * Bilder haben ein eigenes Repository, weil die API sie als eigene Ressource
 * führt. Ein Upload gehört noch zu keiner Person.
 *
 * Lernziele
 * - Sie können einen Upload hinter einem Interface der Domain verbergen.
 */
