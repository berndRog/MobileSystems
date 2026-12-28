package de.rogallab.mobile.ui.people

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.ui.people.create_update.PersonForm
import de.rogallab.mobile.ui.people.create_update.PersonValidator
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
   sdk = [35],
   application = Application::class,
)
class PersonValidatorTest {

   private val _validator =
      PersonValidator(ApplicationProvider.getApplicationContext())

   @Test
   fun validatePerson_validPersonReturnsNull() {
      val person = PersonForm(
         firstName = "Ada",
         lastName = "Lovelace",
         email = "ada@example.org",
         phone = "+49 511 123456",
      )

      assertNull(_validator.validatePerson(person))
   }

   @Test
   fun validateFirstName_tooShortReturnsError() {
      assertNotNull(_validator.validateFirstName("A"))
   }

   @Test
   fun validateEmail_invalidAddressReturnsError() {
      assertNotNull(_validator.validateEmail("not-an-email"))
   }

   @Test
   fun validatePhone_requiresAtLeastSevenDigits() {
      // Separators do not count as digits.
      assertNotNull(_validator.validatePhone("0511 12"))
      assertNull(_validator.validatePhone("0511 123"))
   }
}
