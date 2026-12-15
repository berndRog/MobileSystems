package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import de.rogallab.mobile.shared.domain.images.IImageEdit

/**
 * Speichert die bearbeitete Person, bevor die Editor-Session die Bildauswahl
 * übernimmt. Editor-Delegate und beide Use Cases zum Speichern
 * verwenden dieselbe Session.
 */
class PersonUcUpdate(
   private val _repository: IPersonRepository,
   private val _imageEdit: IImageEdit,
) {

   suspend operator fun invoke(person: Person): Result<Unit> =
      resultOf(
         block = {
            currentCoroutineContext().ensureActive()
            _repository.update(person).getOrThrow()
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
 * - Der Use Case bündelt das Aktualisieren der Person mit dem Abschluss der
 *   laufenden Bildbearbeitung zu einer fachlich zusammengehörigen Operation.
 *
 * - Ein bisher gespeichertes Originalbild darf erst entfernt werden, nachdem
 *   der neue imagePath erfolgreich im Repository gespeichert wurde.
 *
 * Lernziele:
 *
 * - Mehrschrittige Anwendungslogik in einem Use Case kapseln.
 * - Persistierte Originaldaten bei fehlgeschlagenen Updates schützen.
 * - Use Cases unabhängig vom Android-UI-Lebenszyklus testen.
 */
