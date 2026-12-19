package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.peopledata.data.local.IPersonDao
import de.rogallab.mobile.peopledata.data.local.dtos.PersonDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakePersonDao : IPersonDao {
   private val _people = MutableStateFlow<List<PersonDto>>(emptyList())
   var deleteFailure: Throwable? = null

   override fun observeAll(): Flow<List<PersonDto>> = _people
   override suspend fun findById(personId: String): PersonDto? =
      _people.value.firstOrNull { it.id == personId }
   override suspend fun count(): Int = _people.value.size
   override suspend fun insert(personDto: PersonDto) {
      check(_people.value.none { it.id == personDto.id })
      _people.value = _people.value + personDto
   }
   override suspend fun update(personDto: PersonDto) {
      _people.value = _people.value.map { if (it.id == personDto.id) personDto else it }
   }
   override suspend fun delete(personDto: PersonDto) {
      deleteFailure?.let { throw it }
      _people.value = _people.value.filterNot { it.id == personDto.id }
   }
}
