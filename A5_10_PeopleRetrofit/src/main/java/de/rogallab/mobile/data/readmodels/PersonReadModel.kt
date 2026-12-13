package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.data.remote.dtos.PersonDto
import de.rogallab.mobile.data.mapping.toPersonListItem
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.resultOf

class PersonReadModel(
   private val _webservice: IPersonWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : IPersonReadModel {
   override suspend fun selectListItems(): Result<List<PersonListItem>> =
      resultOf(
         block = {
            // Die bisherige Sortierung nach Nach-/Vorname ohne Groß-/Kleinschreibung erhalten.
            _webservice.getAll()
               .sortedWith(
                  compareBy<PersonDto> { it.lastName.lowercase() }
                     .thenBy { it.firstName.lowercase() },
               )
               .map { it.toPersonListItem() }
         },
         mapException = _networkExceptionMapper::map,
      )
}

/*
 * Didaktik und Lernziele
 *
 * Ein Read liefert genau die Antwort eines REST-Aufrufs.
 * Remote-DTOs werden direkt auf ListItems projiziert.
 * Es gibt keinen fachlichen Bestand, Flow oder eigenen CoroutineScope.
 * resultOf reicht Cancellation weiter; der Mapper klassifiziert Netzwerkfehler.
 */
