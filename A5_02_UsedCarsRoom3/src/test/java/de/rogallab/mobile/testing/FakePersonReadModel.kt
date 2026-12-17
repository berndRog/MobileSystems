package de.rogallab.mobile.testing

import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.readmodels.PersonSelectItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow

class FakePersonReadModel(
   people: List<PersonSelectItem> = emptyList(),
) : IPersonReadModel {
   val selectItems = MutableStateFlow(Result.success(people))
   // The first observations fail while this value is greater than zero.
   var failingObservations = 0
   var observations = 0
      private set

   override fun observeListItems(): Flow<Result<List<PersonListItem>>> =
      MutableStateFlow(Result.success(emptyList()))

   override fun observeSelectItems(): Flow<Result<List<PersonSelectItem>>> = flow {
      observations++
      if (failingObservations-- > 0) emit(Result.failure(IllegalStateException("offline")))
      else selectItems.collect { emit(it) }
   }
}
