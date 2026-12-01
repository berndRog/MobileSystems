package de.rogallab.mobile.testing

import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import kotlinx.coroutines.flow.map
import de.rogallab.mobile.data.mapping.toPersonListItem
import de.rogallab.mobile.data.mapping.toPersonSelectItem
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakePersonRepository(
   people: List<Person> = emptyList(),
) : IPersonRepository, IPersonReadModel {

   val peopleFlow = MutableStateFlow(Result.success(people))

   var findResult: Result<Person?> = Result.success(null)
   var createResult: Result<Unit> = Result.success(Unit)
   var updateResult: Result<Unit> = Result.success(Unit)
   var removeResult: Result<Unit> = Result.success(Unit)

   val created = mutableListOf<Person>()
   val updated = mutableListOf<Person>()
   val removed = mutableListOf<Person>()

   override fun observeAll(): Flow<Result<List<Person>>> = peopleFlow

   override suspend fun findById(id: String): Result<Person?> =
      if (findResult.isFailure || findResult.getOrNull() != null) findResult
      else Result.success(peopleFlow.value.getOrDefault(emptyList()).firstOrNull { it.id == id })

   override fun observeListItems() = peopleFlow.map { result ->
      result.map { people -> people.map { it.toPersonListItem() } }
   }
   override fun observeSelectItems() = peopleFlow.map { result ->
      result.map { people -> people.map { it.toPersonSelectItem() } }
   }

   override suspend fun create(person: Person): Result<Unit> {
      if (createResult.isSuccess) created += person
      return createResult
   }

   override suspend fun update(person: Person): Result<Unit> {
      if (updateResult.isSuccess) updated += person
      return updateResult
   }

   override suspend fun remove(person: Person): Result<Unit> {
      if (removeResult.isSuccess) {
         removed += person
         val people = peopleFlow.value.getOrDefault(emptyList())
         peopleFlow.value = Result.success(people.filterNot { it.id == person.id })
      }
      return removeResult
   }
}
