package de.rogallab.mobile.testing

import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.readmodels.PersonSelectItem

object EmptyPersonReadModel : IPersonReadModel {
   override suspend fun selectListItems() = Result.success(emptyList<PersonListItem>())
   override suspend fun selectSelectItems() = Result.success(emptyList<PersonSelectItem>())
}
