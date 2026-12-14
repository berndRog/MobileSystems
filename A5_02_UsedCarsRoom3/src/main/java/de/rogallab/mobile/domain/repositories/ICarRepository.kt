package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.Car

// Vertrag für Zugriffe auf einzelne Fahrzeuge.
// Lädt Fahrzeuge zum Bearbeiten oder Löschen und speichert Änderungen.
interface ICarRepository {

   // Liefert das Fahrzeug für CarViewModel oder CarUcDelete.
   suspend fun findById(id: String): Result<Car?>

   suspend fun create(car: Car): Result<Unit>
   suspend fun update(car: Car): Result<Unit>
   suspend fun remove(car: Car): Result<Unit>
}
