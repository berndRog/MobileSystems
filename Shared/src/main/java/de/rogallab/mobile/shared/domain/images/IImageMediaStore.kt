package de.rogallab.mobile.shared.domain.images

import android.net.Uri

/**
 * Stellt Bildoperationen für den gemeinsam genutzten Android-MediaStore bereit.
 *
 * Der Export legt eine eigenständige Kopie für den Zugriff über den MediaStore
 * an. Die private Quelldatei bleibt davon unabhängig.
 */
interface IImageMediaStore {

    /**
     * Exportiert eine private Bilddatei in den gemeinsamen
     * MediaStore unter Pictures.
     * @param imagePath Absoluter Pfad der privaten Quelle.
     * @param groupName Relatives Unterverzeichnis, etwa `PeopleRoom3`.
     * @param fileName Optionaler Anzeigename.
     *    Die Endung stammt aus der Quelldatei.
     * @return Bei Erfolg die Content-URI des Exports.
     */
   suspend fun exportImageToMediaStore(
      imagePath: String,
      groupName: String,
      fileName: String? = null,
   ): Result<Uri>


   /**
    * Löscht den durch [imageUri] bezeichneten MediaStore-Eintrag. Ein bereits
    * fehlender Eintrag gilt als erledigt.
    */
   suspend fun deleteImageFromMediaStore(imageUri: Uri): Result<Unit>
}
