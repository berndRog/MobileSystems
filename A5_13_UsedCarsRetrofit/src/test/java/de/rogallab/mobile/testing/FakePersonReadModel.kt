package de.rogallab.mobile.testing
import de.rogallab.mobile.domain.readmodels.*

class FakePersonReadModel(private val _people: List<PersonSelectItem>) : IPersonReadModel {
   var observations = 0
      private set
   var failingObservations = 0

   override suspend fun selectListItems() = Result.success(emptyList<PersonListItem>())

   override suspend fun selectSelectItems(): Result<List<PersonSelectItem>> {
      observations++
      return if (observations <= failingObservations) Result.failure(IllegalStateException("offline"))
      else Result.success(_people)
   }
}
