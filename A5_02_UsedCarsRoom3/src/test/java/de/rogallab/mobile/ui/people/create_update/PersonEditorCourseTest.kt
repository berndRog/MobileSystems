package de.rogallab.mobile.ui.people.create_update

import android.app.Application
import app.cash.turbine.test
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.testing.PersonEditorFixture
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PersonEditorCourseTest {
   @get:Rule val main = MainDispatcherRule()
   private val _fixture = PersonEditorFixture()

   @After fun close() = _fixture.close()

   @Test fun savesRemovalOfTheImageReferenceWithoutDeletingTheFile() = runTest(main.testDispatcher) {
      val ada = Person(
         id = "p1",
         firstName = "Ada",
         lastName = "Lovelace",
         email = "ada@example.org",
         phone = "+44 12345",
         imagePath = "/images/ada.jpg",
      )
      _fixture.repository.findResult = Result.success(ada)
      val editor = _fixture.open(id = ada.id)
      runCurrent()

      editor.onIntent(PersonIntent.RemoveImage)
      assertNull(editor.stateFlow.value.form.imagePath)

      editor.effects.test {
         editor.onIntent(PersonIntent.Save)
         assertEquals(PersonEffect.Saved("Ada Lovelace"), awaitItem())
         assertEquals(ada.copy(imagePath = null), _fixture.repository.updated.single())
         assertTrue(_fixture.storage.deletedPaths.isEmpty())
      }
   }
}
