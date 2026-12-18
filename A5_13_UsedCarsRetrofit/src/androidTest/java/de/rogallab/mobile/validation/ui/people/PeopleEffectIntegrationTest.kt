package de.rogallab.mobile.validation.ui.people

import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.R as SharedR
import de.rogallab.mobile.shared.data.network.ServerUnreachableException
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import kotlinx.coroutines.Dispatchers
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PeopleEffectIntegrationTest {
   @Test fun navigationResourceAndNetworkMessages_useTheSameEffectSource() = runBlocking {
      val context = ApplicationProvider.getApplicationContext<android.content.Context>()
      val source = MutableStateFlow<Result<List<Person>>>(Result.success(emptyList()))
      // No live API is needed to exercise the Android scope and real resources.
      val repository = object : IPersonRepository {
         override suspend fun findById(id: String): Result<Person?> = Result.success(null)
         override suspend fun create(person: Person): Result<Unit> = Result.success(Unit)
         override suspend fun update(person: Person): Result<Unit> = Result.success(Unit)
         override suspend fun remove(id: String): Result<Unit> = Result.success(Unit)
      }
      val readModel = object : IPersonReadModel {
         override suspend fun selectListItems() =
            source.value.map { people -> people.map {
                  PersonListItem(it.id, it.fullName, it.email, it.phone, it.imagePath)
               } }

         override suspend fun selectSelectItems() =
            Result.success(emptyList<de.rogallab.mobile.domain.readmodels.PersonSelectItem>())
      }
      val store = ViewModelStore()
      try {
         val vm = withContext(Dispatchers.Main) {
            PeopleViewModel(readModel, repository, StringProvider(context), EffectDelegate()).also {
               store.put("people", it)
               it.onIntent(PeopleIntent.Detail("p1"))
            }
         }
         withTimeout(5_000) {
            assertEquals(PeopleEffect.NavigateTo("p1"), vm.effects.first())
            withContext(Dispatchers.Main) { vm.onIntent(PeopleIntent.RequestRemove("missing")) }
            assertEquals(PeopleEffect.ShowMessage(context.getString(R.string.error_person_not_found)), vm.effects.first())
            val technicalMessage = "Controlled network error"
            source.value = Result.failure(ServerUnreachableException(technicalMessage))
            withContext(Dispatchers.Main) { vm.onIntent(PeopleIntent.Read) }
            val error = vm.stateFlow.first { it.loadFailure != null }.loadFailure!!
            assertEquals(context.getString(SharedR.string.error_server_unreachable), error)
            assertFalse(error.contains(technicalMessage))
            org.junit.Assert.assertNull(kotlinx.coroutines.withTimeoutOrNull(150) { vm.effects.first() })
         }
      } finally {
         withContext(Dispatchers.Main) { store.clear() }
      }
   }
}
