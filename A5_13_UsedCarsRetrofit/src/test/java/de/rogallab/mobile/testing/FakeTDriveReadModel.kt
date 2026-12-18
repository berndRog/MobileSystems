package de.rogallab.mobile.testing

import de.rogallab.mobile.domain.readmodels.ITDriveReadModel
import de.rogallab.mobile.domain.readmodels.TDriveListItem
import kotlinx.coroutines.flow.MutableStateFlow

class FakeTDriveReadModel(items: List<TDriveListItem> = emptyList()) : ITDriveReadModel {
   val itemsFlow = MutableStateFlow(Result.success(items))

   override suspend fun selectListItems(): Result<List<TDriveListItem>> = itemsFlow.value
}
