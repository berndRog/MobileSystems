package de.rogallab.mobile.testing

import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.data.remote.dtos.PersonDto
import retrofit2.Response

class FakePersonWebservice : IPersonWebservice {
   var people = mutableListOf(
      PersonDto(id = "p1", firstName = "Ada", lastName = "Lovelace"),
      PersonDto(id = "p2", firstName = "Grace", lastName = "Hopper"),
   )
   val calls = mutableListOf<String>()
   var getAllFailure: Throwable? = null
   var updateResult: PersonDto? = null
   var createFailure: Throwable? = null
   var updateFailure: Throwable? = null
   var deleteResponse: Response<Unit> = Response.success(Unit)
   var deletedId: String? = null

   override suspend fun getAll(): List<PersonDto> {
      calls += "getAll"
      getAllFailure?.let { throw it }
      return people.toList()
   }
   override suspend fun countAll() = people.size
   override suspend fun getById(id: String) = people.first { it.id == id }
   override suspend fun create(person: PersonDto): PersonDto {
      calls += "create"
      createFailure?.let { throw it }
      people += person
      return person
   }
   override suspend fun update(id: String, person: PersonDto): PersonDto {
      calls += "update"
      updateFailure?.let { throw it }
      val updated = updateResult ?: person
      people.removeAll { it.id == id }
      people += updated
      return updated
   }
   override suspend fun delete(id: String): Response<Unit> {
      calls += "delete"
      deletedId = id
      if (deleteResponse.isSuccessful) people.removeAll { it.id == id }
      return deleteResponse
   }
   companion object {
      const val IMAGE_PATH = "/images/current.jpg"
      fun personDto(imageUrl: String? = null) = PersonDto(
         id = "p1", firstName = "Ada", lastName = "Lovelace",
         email = "ada@example.org", phone = "+44 1234", imageUrl = imageUrl,
      )
   }
}
