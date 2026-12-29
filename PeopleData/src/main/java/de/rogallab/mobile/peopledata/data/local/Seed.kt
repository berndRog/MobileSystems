package de.rogallab.mobile.peopledata.data.local

import de.rogallab.mobile.peopledata.R
import de.rogallab.mobile.peopledata.data.local.dtos.PersonDto
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.images.ImageFileFormat
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.sanitizeEmailInput
import de.rogallab.mobile.shared.domain.utilities.sanitizePhoneInput
import java.util.Locale
import kotlin.random.Random

class Seed(
   private val _imageFileStorage: IImageFileStorage? = null,
) {
   suspend fun createPeople(withDetails: Boolean): List<PersonDto> {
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
      val people = firstNames.mapIndexed { index, firstName ->
         PersonDto(
            firstName = firstName,
            lastName = lastNames[index],
            id = String.format(Locale.ROOT, "%02d000000-0000-0000-0000-000000000000", index + 1),
         )
      }
      if (!withDetails) return people

      val storage = checkNotNull(_imageFileStorage)
      val emailProviders = listOf(
         "gmail.com", "icloud.com", "outlook.com", "t-online.de", "gmx.de",
         "freenet.de", "mailbox.org", "posteo.de", "yahoo.com", "web.de",
      )
      val drawables = listOf(
         R.drawable.man_01, R.drawable.woman_01, R.drawable.man_02, R.drawable.woman_02,
         R.drawable.man_03, R.drawable.woman_03, R.drawable.man_04, R.drawable.woman_04,
         R.drawable.man_05, R.drawable.woman_05, R.drawable.man_06, R.drawable.woman_06,
         R.drawable.man_07, R.drawable.woman_07, R.drawable.man_08, R.drawable.woman_08,
         R.drawable.man_09, R.drawable.woman_09, R.drawable.man_10, R.drawable.woman_10,
         R.drawable.man_11, R.drawable.woman_11, R.drawable.man_12, R.drawable.woman_12,
         R.drawable.man_13, R.drawable.woman_13,
      )
      // Random(0) erzeugt bei jedem Start dieselben Telefonnummern.
      val random = Random(0)
      return people.mapIndexed { index, person ->
         val provider = emailProviders[index % emailProviders.size]
         val email = sanitizeEmailInput(
            "${person.firstName.lowercase(locale = Locale.ROOT)}." +
               "${person.lastName.lowercase(locale = Locale.ROOT)}@$provider",
         )
         val phone = sanitizePhoneInput(
            "0${random.nextInt(1234, 9999)} " +
               "${random.nextInt(100, 999)}-" +
               "${random.nextInt(10, 9999)}",
         )
         // Ein Fehler beim Kopieren bricht vor dem ersten Insert ab.
         val imagePath = storage.saveDrawableToAppStorage(
            drawableResId = drawables[index],
            fileName = person.id,
            format = ImageFileFormat.Jpeg,
            quality = 90,
         ).getOrThrow()
         Alog.d("<-Seed", "Uri: $imagePath")

         person.copy(email = email, phone = phone, imagePath = imagePath)
      }
   }
}

/*
 * Didaktik
 * Feste Personen-IDs und Dateinamen machen die Beispielbilder reproduzierbar.
 *
 * Lernziele
 * - Sie können einer Beispielperson dauerhaft eine Bilddatei zuordnen.
 */
