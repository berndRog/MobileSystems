package de.rogallab.mobile.testing

import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import kotlin.coroutines.cancellation.CancellationException

class FakePersonRepository : IPersonRepository {
   var findResult: Result<Person?> = Result.success(null)
   var createResult: Result<Unit> = Result.success(Unit)
   var updateResult: Result<Unit> = Result.success(Unit)
   var removeResult: Result<Unit> = Result.success(Unit)

   val created = mutableListOf<Person>()
   val updated = mutableListOf<Person>()
   val removed = mutableListOf<String>()

   override suspend fun findById(id: String): Result<Person?> = findResult.throwCancellation()

   override suspend fun create(person: Person): Result<Unit> {
      if (createResult.isSuccess) created += person
      return createResult.throwCancellation()
   }

   override suspend fun update(person: Person): Result<Unit> {
      if (updateResult.isSuccess) updated += person
      return updateResult.throwCancellation()
   }

   override suspend fun remove(id: String): Result<Unit> {
      if (removeResult.isSuccess) {
         removed += id
      }
      return removeResult.throwCancellation()
   }
}

private fun <T> Result<T>.throwCancellation(): Result<T> = onFailure {
   if (it is CancellationException) throw it
}
