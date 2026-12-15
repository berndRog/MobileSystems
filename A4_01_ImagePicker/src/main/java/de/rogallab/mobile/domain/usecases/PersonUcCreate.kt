package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import de.rogallab.mobile.shared.domain.images.IImageEdit

/**
 * Speichert die vorbereitete neue Person und übernimmt danach die Bildauswahl
 * dieser Editor-Session. Scheitert das Speichern im Repository,
 * bleibt die Session für Retry oder Verwerfen offen.
 */
class PersonUcCreate(
   private val _repository: IPersonRepository,
   private val _imageEdit: IImageEdit,
) {

   suspend operator fun invoke(person: Person): Result<Unit> =
      resultOf(
         block = {
            currentCoroutineContext().ensureActive()
            _repository.create(person).getOrThrow()
            currentCoroutineContext().ensureActive()

            // Erst nach erfolgreichem Speichern wird die aktuelle Bildauswahl
            // zum neuen Ausgangszustand der Session.
            _imageEdit.commit()
         },
      )
}

/*
 * Didaktik und Lernziele
 *
 * - Der Use Case beschreibt die vollständige Anwendungsoperation
 *   "Person mit Bild anlegen" und koordiniert dafür Repository und ImageEdit.
 *
 * - Die Bild-Session wird erst nach einem erfolgreichen Repository-Zugriff
 *   übernommen. Bei einem Fehler kann der Benutzer den Speichervorgang erneut
 *   versuchen oder die Bearbeitung abbrechen.
 *
 * Lernziele:
 *
 * - Zusammengesetzte Anwendungslogik aus dem ViewModel auslagern.
 * - Technische Abhängigkeiten über Constructor Injection bereitstellen.
 * - Die Reihenfolge von Datenbankzugriff und Bildverwaltung begründen.
 */
