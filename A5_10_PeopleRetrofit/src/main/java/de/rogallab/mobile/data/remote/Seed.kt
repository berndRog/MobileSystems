package de.rogallab.mobile.data.remote

import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.images.ImageFileFormat
import de.rogallab.mobile.shared.domain.utilities.sanitizeEmailInput
import de.rogallab.mobile.shared.domain.utilities.sanitizePhoneInput
import java.util.Locale
import kotlin.random.Random

class Seed(
   private val _imageFileStorage: IImageFileStorage,
) {

   // Feste IDs und Random(0) erzeugen immer dieselben Beispieldaten.
   suspend fun createPeople(): List<Person> {

      val people = mutableListOf<Person>()

      val firstNames = listOf(
         "Arne", "Berta", "Cord", "Dagmar", "Ernst", "Frieda", "Günter", "Hanna",
         "Ingo", "Johanna", "Klaus", "Luise", "Martin", "Nadja", "Otto", "Patrizia",
         "Quirin", "Rebecca", "Stefan", "Tanja", "Uwe", "Veronika", "Walter", "Xenia",
         "Yannick", "Zwantje",
      )
      val lastNames = listOf(
         "Arndt", "Bauer", "Conrad", "Diehl", "Engel", "Fischer", "Graf", "Hoffmann",
         "Imhoff", "Jung", "Klein", "Lang", "Meier", "Neumann", "Olbrich", "Peters",
         "Quart", "Richter", "Schmidt", "Thormann", "Ulrich", "Vogel", "Wagner", "Xander",
         "Yakov", "Zander",
      )
      val emailProviders = listOf(
         "t-online.de", "gmx.de", "web.de", "freenet.de",
         "posteo.de", "mailbox.org", "tuta.com", "mail.de",
      )
      val random = Random(0)

      val drawables = listOf(
         R.drawable.man_01, R.drawable.woman_01, R.drawable.man_02, R.drawable.woman_02,
         R.drawable.man_03, R.drawable.woman_03, R.drawable.man_04, R.drawable.woman_04,
         R.drawable.man_05, R.drawable.woman_05, R.drawable.man_06, R.drawable.woman_06,
         R.drawable.man_07, R.drawable.woman_07, R.drawable.man_08, R.drawable.woman_08,
         R.drawable.man_09, R.drawable.woman_09, R.drawable.man_10, R.drawable.woman_10,
         R.drawable.man_11, R.drawable.woman_11, R.drawable.man_12, R.drawable.woman_12,
         R.drawable.man_13, R.drawable.woman_13,
      )

      drawables.forEachIndexed { index, drawableId ->

         val firstName = firstNames[index]
         val lastName = lastNames[index]

         val provider = emailProviders[index % emailProviders.size]
         val email = sanitizeEmailInput(
            "${firstName.lowercase(Locale.ROOT)}." +
               "${lastName.lowercase(Locale.ROOT)}@$provider"
         )

         val phone = sanitizePhoneInput(
            "0${random.nextInt(1234, 9999)} " +
               "${random.nextInt(100, 999)}-" +
               "${random.nextInt(10, 9999)}"
         )

         val id = String.format(
            Locale.ROOT,
            "%02d000000-0000-0000-0000-000000000000",
            index + 1,
         )

         // Das lokale Bild ist nur eine Vorlage für den Upload.
         // getOrThrow beendet den Seed bei einem Fehler.
         val imagePath = _imageFileStorage.saveDrawableToAppStorage(
            drawableResId = drawableId,
            fileName = id,
            format = ImageFileFormat.Jpeg,
            quality = 90,
         ).getOrThrow()

         people.add(
            Person(
               firstName = firstName,
               lastName = lastName,
               email = email,
               phone = phone,
               imagePath = imagePath,
               id = id,
            )
         )
      }

      return people
   }
}

/*
 * Didaktik
 * Feste IDs und Namen machen die Beispieldaten reproduzierbar. IDs und Namen
 * entsprechen den 26 Personen aus A5_01. So lassen sich beide Apps direkt
 * vergleichen. Die E-Mail-Adressen unterscheiden sich.
 *
 * Die Daten entstehen in der App und nicht auf dem Server. Die Bilder liegen
 * als Drawables bereit. Seed schreibt daraus lokale JPEG-Dateien. SeedApi lädt
 * sie danach wie jedes andere neue Bild hoch.
 *
 * Lernziele
 * - Sie können reproduzierbare Beispieldaten erzeugen.
 */
