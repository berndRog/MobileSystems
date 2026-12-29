package de.rogallab.mobile.validation.ui.people.create_update

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.R
import de.rogallab.mobile.ui.people.create_update.PersonValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PersonNameLengthTest {
   @Test
   @Config(qualifiers = "en")
   fun nameLengthBoundaryUsesFiftyCharactersInEnglish() {
      assertNameLengthBoundary()
   }

   @Test
   @Config(qualifiers = "de-rDE")
   fun nameLengthBoundaryUsesFiftyCharactersInGerman() {
      assertNameLengthBoundary()
   }

   private fun assertNameLengthBoundary() {
      val context = ApplicationProvider.getApplicationContext<Application>()
      val validator = PersonValidator(context)

      assertEquals(50, context.resources.getInteger(R.integer.char_max))
      assertNull(validator.validateFirstName("A".repeat(50)))
      assertNull(validator.validateLastName("B".repeat(50)))
      assertEquals(
         context.getString(R.string.error_firstname_too_long),
         validator.validateFirstName("A".repeat(51)),
      )
      assertEquals(
         context.getString(R.string.error_lastname_too_long),
         validator.validateLastName("B".repeat(51)),
      )
   }
}
