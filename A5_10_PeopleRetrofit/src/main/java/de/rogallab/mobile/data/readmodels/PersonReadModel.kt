package de.rogallab.mobile.data.readmodels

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
            // Der Server liefert die Liste bereits sortiert.
            _webservice.getAll()
               .map { it.toPersonListItem() }
         },
         mapException = _networkExceptionMapper::map,
      )
}

/*
 * Didaktik
 * Lesen und Schreiben sind hier getrennt. Das Repository lädt und schreibt
 * einzelne Personen. Das ReadModel lädt die ganze Liste. Beide verwenden
 * denselben Webservice.
 *
 * In A5_01 liefert das ReadModel einen Flow. Room meldet damit jede Änderung.
 * HTTP kennt nur Anfrage und Antwort. Ein Aufruf liefert deshalb genau eine
 * Liste. Wann die App neu lädt, entscheidet das ViewModel.
 *
 * Die Liste verwendet PersonListItem. Das Mapping führt direkt vom DTO dorthin,
 * ohne Umweg über Person.
 *
 * Lernziele
 * - Sie können eine suspend-Funktion für einen einmaligen Abruf schreiben.
 * - Sie können den Unterschied zu einem Flow aus Room erklären.
 */
