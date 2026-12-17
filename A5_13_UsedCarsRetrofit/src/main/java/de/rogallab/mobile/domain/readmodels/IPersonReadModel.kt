package de.rogallab.mobile.domain.readmodels

interface IPersonReadModel {
   suspend fun selectListItems(): Result<List<PersonListItem>>
   suspend fun selectSelectItems(): Result<List<PersonSelectItem>>
}
