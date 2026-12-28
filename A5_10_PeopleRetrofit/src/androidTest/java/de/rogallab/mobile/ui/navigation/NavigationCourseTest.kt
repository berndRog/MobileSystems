package de.rogallab.mobile.ui.navigation

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.ui.navigation.comp.AppNavigation
import de.rogallab.mobile.ui.theme.AppTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.loadKoinModules
import org.koin.core.context.unloadKoinModules
import org.koin.dsl.module

@RunWith(AndroidJUnit4::class)
class NavigationCourseTest {
   @get:Rule val compose = createComposeRule()
   private val _repository = RecordingRepository()

   // The test replaces the REST access. It needs no running server.
   private val _testModule = module {
      single<IPersonRepository> { _repository }
      single<IPersonReadModel> { _repository }
   }

   @Before fun setUp() = loadKoinModules(_testModule)
   @After fun tearDown() = unloadKoinModules(_testModule)

   @Test fun createThenCancelReturnsToList() {
      val context = ApplicationProvider.getApplicationContext<Context>()

      compose.setContent { AppTheme { AppNavigation() } }
      compose.onNodeWithText(context.getString(R.string.people_list)).assertIsDisplayed()

      compose.onNodeWithText(context.getString(R.string.action_create), useUnmergedTree = true).performClick()
      compose.onNodeWithText(context.getString(R.string.person_create)).assertIsDisplayed()
      compose.onNodeWithText(context.getString(R.string.action_cancel), useUnmergedTree = true).performClick()

      compose.onNodeWithText(context.getString(R.string.people_list)).assertIsDisplayed()
      compose.runOnIdle { assertTrue(_repository.created.isEmpty()) }
   }

   private class RecordingRepository : IPersonRepository, IPersonReadModel {
      val created = mutableListOf<Person>()

      override suspend fun selectListItems(): Result<List<PersonListItem>> =
         Result.success(emptyList())
      override suspend fun findById(id: String): Result<Person?> = Result.success(null)
      override suspend fun create(person: Person): Result<Unit> {
         created += person
         return Result.success(Unit)
      }
      override suspend fun update(person: Person): Result<Unit> = Result.success(Unit)
      override suspend fun remove(id: String): Result<Unit> = Result.success(Unit)
   }
}
