package de.rogallab.mobile.ui.people.create_update

import android.app.Application
import android.net.Uri
import app.cash.turbine.test
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.testing.EditorFixture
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
   private val _fixture = EditorFixture()

   @After fun close() = _fixture.close()

   @Test fun loadsAnExistingPerson() = runTest(main.testDispatcher) {
      val person = Person(id = "p1", firstName = "Ada", lastName = "Lovelace")
      _fixture.repository.findResult = Result.success(person)
      val editor = _fixture.open(id = person.id)

      assertEquals(EditorMode.Loading, editor.stateFlow.value.mode)
      runCurrent()
      assertEquals(EditorMode.Ready, editor.stateFlow.value.mode)
      assertEquals(person.toPersonForm(), editor.stateFlow.value.form)
   }

   @Test fun rejectsSaveWithoutLastName() = runTest(main.testDispatcher) {
      val editor = _fixture.open()
      editor.onIntent(PersonIntent.FirstNameChange("Ada"))

      editor.effects.test {
         editor.onIntent(PersonIntent.Save)
         assertTrue(awaitItem() is PersonEffect.ShowError)
         assertTrue(_fixture.repository.created.isEmpty())
         assertEquals(EditorMode.Ready, editor.stateFlow.value.mode)
      }
   }

   @Test fun keepsTheFormAfterAnExpectedSaveFailure() = runTest(main.testDispatcher) {
      _fixture.repository.createResult = Result.failure(IllegalStateException("write failed"))
      val editor = _fixture.open()
      editor.onIntent(PersonIntent.FirstNameChange("Ada"))
      editor.onIntent(PersonIntent.LastNameChange("Lovelace"))

      editor.effects.test {
         editor.onIntent(PersonIntent.Save)
         assertTrue(awaitItem() is PersonEffect.ShowError)
         assertEquals(EditorMode.Ready, editor.stateFlow.value.mode)
         assertEquals("Lovelace", editor.stateFlow.value.form.lastName)
         expectNoEvents()
      }
   }

   @Test fun storesTheConfirmedCameraPathWithoutCopying() = runTest(main.testDispatcher) {
      val editor = _fixture.open()
      editor.onIntent(PersonIntent.CameraImageTaken("/images/camera.jpg"))

      assertEquals("/images/camera.jpg", editor.stateFlow.value.form.imagePath)
      assertTrue(_fixture.storage.copiedUris.isEmpty())
   }

   @Test fun savesTheImportedReferenceOnUpdate() = runTest(main.testDispatcher) {
      val ada = Person(id = "p1", firstName = "Ada", lastName = "Lovelace")
      _fixture.repository.findResult = Result.success(ada)
      val editor = _fixture.open(id = ada.id)
      runCurrent()
      editor.onIntent(PersonIntent.GalleryImageSelected(Uri.parse("content://gallery/ada")))
      runCurrent()

      editor.effects.test {
         editor.onIntent(PersonIntent.Save)
         assertEquals(PersonEffect.Saved("Ada Lovelace"), awaitItem())
         assertEquals("/images/copied.jpg", _fixture.repository.updated.single().imagePath)
         assertTrue(_fixture.repository.created.isEmpty())
      }
   }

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

   @Test fun cancelsWithoutPersisting() = runTest(main.testDispatcher) {
      val editor = _fixture.open()
      editor.effects.test {
         editor.onIntent(PersonIntent.Cancel)
         assertEquals(PersonEffect.Cancelled, awaitItem())
         assertTrue(_fixture.repository.created.isEmpty())
         assertTrue(_fixture.repository.updated.isEmpty())
      }
   }
}
