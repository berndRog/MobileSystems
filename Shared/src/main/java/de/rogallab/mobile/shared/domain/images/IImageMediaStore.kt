package de.rogallab.mobile.shared.domain.images

import android.net.Uri

/**
 * Stellt Bildoperationen für den gemeinsamen Android-MediaStore bereit.
 *
 * Über diese Schnittstelle exportierte Bilder sind in Galerie-Apps sichtbar
 * und bleiben unabhängig vom privaten Quellbild.
 */
interface IImageMediaStore {

    // Kopiert eine private Bilddatei in die öffentliche Pictures-Sammlung.
    //
    // imagePath: Absoluter Pfad des privaten Quellbildes.
    // groupName: Unterverzeichnis von Pictures, etwa "PeopleRoom3".
    // fileName: Optionaler öffentlicher Name. Die Quellerweiterung bleibt erhalten.
    // result<Uri> des neu exportierten MediaStore-Bildes.
   suspend fun exportImageToMediaStore(
      imagePath: String,
      groupName: String,
      fileName: String? = null,
   ): Result<Uri>


   // Löscht eine konkrete MediaStore-Bild-Uri im Besitz der App.
   // Ein fehlendes Element gilt als bereits gelöscht.
   suspend fun deleteImageFromMediaStore(imageUri: Uri): Result<Unit>
}
