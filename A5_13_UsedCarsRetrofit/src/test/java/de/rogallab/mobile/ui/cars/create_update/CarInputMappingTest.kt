package de.rogallab.mobile.ui.cars.create_update

import de.rogallab.mobile.domain.entities.Car
import org.junit.Assert.*
import org.junit.Test

class CarInputMappingTest {
   @Test fun emptyPriceBecomesNull() {
      val form = CarForm(manufacturer = "VW", model = "Golf", priceInput = "")
      assertNull(form.toCar().price)
   }

   @Test fun normalizedTrimsTheTextInput() {
      val form = CarForm(manufacturer = " VW ", model = " Golf ", priceInput = " 12000 ")
      val normalized = form.normalized()
      assertEquals("VW", normalized.manufacturer)
      assertEquals("Golf", normalized.model)
      assertEquals(12000, normalized.toCar().price)
   }

   @Test fun carSurvivesTheRoundTripThroughTheForm() {
      val car = Car(manufacturer = "VW", model = "Golf", price = 12000,
         imagePaths = listOf("/images/a.jpg", "/images/b.jpg"), id = "c1", personId = "p1")
      assertEquals(car, car.toCarForm().toCar())
   }
}
