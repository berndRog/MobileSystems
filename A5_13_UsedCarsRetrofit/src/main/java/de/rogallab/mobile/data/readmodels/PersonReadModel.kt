package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonListItem
import de.rogallab.mobile.data.mapping.toPersonSelectItem
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.readmodels.PersonSelectItem
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.resultOf

class PersonReadModel(
   private val webservice: IPersonWebservice,
   private val networkExceptionMapper: NetworkExceptionMapper,
) : IPersonReadModel {
   override suspend fun selectListItems(): Result<List<PersonListItem>> =
      resultOf(
         block = { webservice.getAll().map { it.toPerson().toPersonListItem() } },
         mapException = networkExceptionMapper::map,
      )

   override suspend fun selectSelectItems(): Result<List<PersonSelectItem>> =
      resultOf(
         block = { webservice.getAll().map { it.toPerson().toPersonSelectItem() } },
         mapException = networkExceptionMapper::map,
      )
}
