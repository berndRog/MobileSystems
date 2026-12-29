package de.rogallab.mobile.ui.cars.create_update

import de.rogallab.mobile.domain.entities.Car

// Aus der Zahl wird ein Text für das Eingabefeld.
fun Car.toCarForm(): CarForm = CarForm(
   id = id,
   manufacturer = manufacturer,
   model = model,
   priceInput = price?.toString().orEmpty(),
   imagePaths = imagePaths,
   personId = personId,
)

// Erst Save entfernt Leerzeichen am Rand. Das Formular zeigt danach die
// bereinigten Werte.
fun CarForm.normalized(): CarForm = copy(
   manufacturer = manufacturer.trim(),
   model = model.trim(),
   priceInput = priceInput.trim(),
)

// Der Aufrufer hat das Formular vorher geprüft.
fun CarForm.toCar(): Car = Car(
   id = id,
   manufacturer = manufacturer,
   model = model,
   price = priceInput.toIntOrNull(),
   imagePaths = imagePaths,
   personId = personId,
)
