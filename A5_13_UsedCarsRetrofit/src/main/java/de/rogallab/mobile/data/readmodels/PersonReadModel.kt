package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.data.mapping.toPersonListItem
import de.rogallab.mobile.data.mapping.toPersonSelectItem
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.readmodels.PersonSelectItem
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.resultOf

class PersonReadModel(
   private val _webservice: IPersonWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : IPersonReadModel {
   override suspend fun selectListItems(): Result<List<PersonListItem>> =
      resultOf(
         // Der Server liefert die Liste bereits sortiert.
         block = { _webservice.getAll().map { it.toPersonListItem() } },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun selectSelectItems(): Result<List<PersonSelectItem>> =
      resultOf(
         block = { _webservice.getAll().map { it.toPersonSelectItem() } },
         mapException = _networkExceptionMapper::map,
      )
}

/*
 * Didaktik
 * Lesen und Schreiben sind hier getrennt. Das Repository lädt und schreibt
 * einzelne Personen. Das ReadModel lädt Listen. Beide verwenden denselben
 * Webservice.
 *
 * Liste und Auswahl brauchen verschiedene Werte. Beide Mappings führen direkt
 * vom DTO zum Listeneintrag, ohne Umweg über Person.
 *
 * Lernziele
 * - Sie können eine suspend-Funktion für einen einmaligen Abruf schreiben.
 */
