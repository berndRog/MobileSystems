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
 * Car ist das fachliche Modell eines Autos. Es kennt weder Retrofit noch
 * Compose. Die Domain bleibt dadurch unabhängig von der Technik.
 *
 * Ein Auto erscheint in fünf Formen. CarForm hält die Eingaben. Car
 * beschreibt den geprüften Datensatz. CarDto beschreibt das JSON der API.
 * CarListItem enthält die Werte der Liste. CarSelectItem enthält den Namen
 * für die Auswahl bei der Probefahrt.
 *
 * Hersteller und Modell haben keinen Default. Ein Auto ohne diese Angaben
 * ist ungültig, deshalb verlangt der Compiler beide Werte. Preis, Bilder und
 * Verkäufer sind optional. personId verweist auf die Person, die das Auto
 * verkauft.
 *
 * displayName und primaryImagePath sind abgeleitete Werte. Sie stehen nicht
 * im Konstruktor und werden nicht gespeichert. equals vergleicht sie
 * deshalb nicht.
 *
 * Lernziele
 * - Sie können die fünf Automodelle ihren Schichten zuordnen.
 * - Sie können Pflichtwerte und optionale Werte im Domain-Modell
 *   unterscheiden.
 */
