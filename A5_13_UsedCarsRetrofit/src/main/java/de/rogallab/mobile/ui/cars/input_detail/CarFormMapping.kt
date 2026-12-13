package de.rogallab.mobile.ui.cars.input_detail

import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.ui.cars.input_detail.comp.CarForm

// Domain -> Formular: Preis in Text für das TextField umwandeln.
fun Car.toCarForm(): CarForm = CarForm(
   id = id,
   manufacturer = manufacturer,
   model = model,
   priceInput = price?.toString().orEmpty(),
   imagePaths = imagePaths,
   personId = personId,
)

// Eingaben vor der Validierung normalisieren. Das Ergebnis bleibt ein CarForm,
// damit die UI die bereinigten Werte anzeigen kann.
fun CarForm.normalized(): CarForm = copy(
   manufacturer = manufacturer.trim(),
   model = model.trim(),
   priceInput = priceInput.trim(),
)

// Formular -> Domain: Erst nach erfolgreicher Validierung aufrufen.
fun CarForm.toCar(): Car = Car(
   id = id,
   manufacturer = manufacturer,
   model = model,
   price = priceInput.toIntOrNull(),
   imagePaths = imagePaths,
   personId = personId,
)
