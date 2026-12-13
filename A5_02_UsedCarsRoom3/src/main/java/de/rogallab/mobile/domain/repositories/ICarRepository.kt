package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.Car

// Schreibseite für das Car-Aggregat.
// Ein Fahrzeug zum Bearbeiten oder Löschen laden und Änderungen speichern.
interface ICarRepository {

   // Lädt ein Aggregat zum Bearbeiten (CarViewModel) oder Löschen (CarUcDelete).
   suspend fun findById(id: String): Result<Car?>

   suspend fun create(car: Car): Result<Unit>
   suspend fun update(car: Car): Result<Unit>
   suspend fun remove(car: Car): Result<Unit>
}
