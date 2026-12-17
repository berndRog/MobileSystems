package de.rogallab.mobile.ui.people.create_detail

import de.rogallab.mobile.ui.common.EditorMode
import android.app.Application
import android.net.Uri
import app.cash.turbine.test
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.testing.EditorFixture
import de.rogallab.mobile.testing.FakeImageRepository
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
   private val fixture = EditorFixture()

   @After fun close() = fixture.close()

   @Test fun loadsAnExistingPerson() = runTest(main.testDispatcher) {
      val person = Person(id = "p1", firstName = "Ada", lastName = "Lovelace")
      fixture.repository.findResult = Result.success(person)
      val editor = fixture.open(id = person.id)

      assertEquals(EditorMode.Loading, editor.stateFlow.value.mode)
      runCurrent()
      assertEquals(EditorMode.Ready, editor.stateFlow.value.mode)
      assertEquals(person.toPersonForm(), editor.stateFlow.value.form)
   }

   @Test fun rejectsSaveWithoutLastName() = runTest(main.testDispatcher) {
      val editor = fixture.open()
      editor.onIntent(PersonIntent.FirstNameChange("Ada"))

      editor.effects.test {
         editor.onIntent(PersonIntent.Save)
         assertTrue(awaitItem() is PersonEffect.ShowError)
         assertTrue(fixture.repository.created.isEmpty())
         assertEquals(EditorMode.Ready, editor.stateFlow.value.mode)
      }
   }

   @Test fun keepsTheFormAfterAnExpectedSaveFailure() = runTest(main.testDispatcher) {
      fixture.repository.createResult = Result.failure(IllegalStateException("write failed"))
      val editor = fixture.open()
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
      val editor = fixture.open()
      editor.onIntent(PersonIntent.CameraImageTaken("/images/camera.jpg"))

      assertEquals("/images/camera.jpg", editor.stateFlow.value.form.imagePath)
      assertTrue(fixture.storage.copiedUris.isEmpty())
   }

   @Test fun savesTheUploadedReferenceOnUpdate() = runTest(main.testDispatcher) {
      val ada = Person(id = "p1", firstName = "Ada", lastName = "Lovelace")
      fixture.repository.findResult = Result.success(ada)
      val editor = fixture.open(id = ada.id)
      runCurrent()
      editor.onIntent(PersonIntent.GalleryImageSelected(Uri.parse("content://gallery/ada")))
      runCurrent()

      editor.effects.test {
         editor.onIntent(PersonIntent.Save)
         assertEquals(PersonEffect.Saved("Ada Lovelace"), awaitItem())
         // The copied gallery image is uploaded. The person stores the URL.
         assertEquals(listOf("/images/copied.jpg"), fixture.images.uploaded)
         assertEquals(FakeImageRepository.IMAGE_URL, fixture.repository.updated.single().imagePath)
         assertTrue(fixture.repository.created.isEmpty())
      }
   }

   @Test fun cancelsWithoutPersisting() = runTest(main.testDispatcher) {
      val editor = fixture.open()
      editor.effects.test {
         editor.onIntent(PersonIntent.Cancel)
         assertEquals(PersonEffect.Cancelled, awaitItem())
         assertTrue(fixture.repository.created.isEmpty())
         assertTrue(fixture.repository.updated.isEmpty())
      }
   }
}
