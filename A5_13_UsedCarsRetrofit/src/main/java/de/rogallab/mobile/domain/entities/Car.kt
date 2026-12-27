package de.rogallab.mobile.domain.entities

import de.rogallab.mobile.shared.domain.utilities.newUuid

data class Car(
   val manufacturer: String,
   val model: String,
   val price: Int? = null,
   val imagePaths: List<String> = emptyList(),
   val personId: String? = null,
   val id: String = newUuid(),
) {
   val displayName: String
      get() = "$manufacturer $model".trim()

   // Das erste Bild der Liste ist das Hauptbild.
   val primaryImagePath: String?
      get() = imagePaths.firstOrNull { imagePath ->
         imagePath.isNotBlank()
      }
}


/*
 * Didaktik
 * Hersteller und Modell haben keinen Default. Ein Auto ohne diese Angaben
 * ist ungültig. Deshalb verlangt der Compiler beide Werte.
 * Preis, Bilder und Verkäufer sind optional.
 *
 * Lernziele
 * - Sie können Pflichtwerte und optionale Werte im Domain-Modell unterscheiden.
 */
