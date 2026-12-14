package de.rogallab.mobile.ui.cars.input_detail

import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.ui.cars.input_detail.comp.CarForm

// Beim Mapping ins Formular wird der Preis als Eingabetext abgebildet.
fun Car.toCarForm(): CarForm = CarForm(
   id = id,
   manufacturer = manufacturer,
   model = model,
   priceInput = price?.toString().orEmpty(),
   imagePaths = imagePaths,
   personId = personId,
)

// Die Normalisierung erzeugt eine Kopie des Formulars vor der Prüfung.
// So kann die UI die bereinigten Eingabewerte anzeigen.
fun CarForm.normalized(): CarForm = copy(
   manufacturer = manufacturer.trim(),
   model = model.trim(),
   priceInput = priceInput.trim(),
)

// Der Aufrufer validiert die Eingaben vor dem Domain-Mapping.
fun CarForm.toCar(): Car = Car(
   id = id,
   manufacturer = manufacturer,
   model = model,
   price = priceInput.toIntOrNull(),
   imagePaths = imagePaths,
   personId = personId,
)
