package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.data.mapping.toTDriveListItem
import de.rogallab.mobile.data.remote.ITDriveWebservice
import de.rogallab.mobile.domain.readmodels.ITDriveReadModel
import de.rogallab.mobile.domain.readmodels.TDriveListItem
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.resultOf

class TDriveReadModel(
   private val _webservice: ITDriveWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : ITDriveReadModel {
   // Ein Request genügt. Der Server liefert die Namen von Fahrer und Auto mit.
   override suspend fun selectListItems(): Result<List<TDriveListItem>> =
      resultOf(
         block = { _webservice.getListItems().map { it.toTDriveListItem() } },
         mapException = _networkExceptionMapper::map,
      )
}
