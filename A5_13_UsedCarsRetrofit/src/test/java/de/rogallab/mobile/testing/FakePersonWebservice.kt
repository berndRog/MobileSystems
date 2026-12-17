package de.rogallab.mobile.testing

import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.data.remote.dtos.PersonDto
import retrofit2.Response

class FakePersonWebservice : IPersonWebservice {
   val calls = mutableListOf<String>()

   var people = mutableListOf<PersonDto>()
   var createResult = personDto()
   var updateResult = personDto()
   var getAllFailure: Throwable? = null
   var deleteResponse: Response<Unit> = Response.success(Unit)

   var createdDto: PersonDto? = null
   var updatedDto: PersonDto? = null

   override suspend fun getAll(): List<PersonDto> {
      calls += "getAll"
      getAllFailure?.let { throw it }
      return people
   }

   override suspend fun countAll(): Int {
      calls += "countAll"
      return people.size
   }

   override suspend fun getById(id: String): PersonDto {
      calls += "getById:$id"
      return people.first { person -> person.id == id }
   }

   override suspend fun create(person: PersonDto): PersonDto {
      calls += "create"
      createdDto = person
      return createResult.copy(id = person.id)
   }

   override suspend fun update(id: String, person: PersonDto): PersonDto {
      calls += "update:$id"
      updatedDto = person
      return updateResult.copy(id = id)
   }

   override suspend fun delete(id: String): Response<Unit> {
      calls += "delete:$id"
      return deleteResponse
   }

   companion object {
      const val IMAGE_URL =
         "http://127.0.0.1:5082/usedcarsapi/v1/images/person.jpg"

      fun personDto(
         id: String = "p1",
         imageUrl: String? = null,
      ) = PersonDto(
         id = id,
         firstName = "Ada",
         lastName = "Lovelace",
         email = null,
         phone = null,
         imageUrl = imageUrl,
      )
   }
}
