package de.rogallab.mobile.validation.ui.people

import android.app.Application
import android.net.Uri
import app.cash.turbine.test
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.testing.EditorFixture
import de.rogallab.mobile.testing.FakeImageRepository
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.people.create_detail.PersonEditorMode
import de.rogallab.mobile.ui.people.create_detail.*
import kotlinx.coroutines.CompletableDeferred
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
class PersonEditorValidationTest {
   @get:Rule val main = MainDispatcherRule()
   private val fixture = EditorFixture()

   @After fun close() = fixture.close()

   @Test fun repeatedSaveWritesTheOriginalSnapshotOnlyOnce() = runTest(main.testDispatcher) {
      val release = CompletableDeferred<Unit>()
      var calls = 0
      val repository = object : IPersonRepository by fixture.repository {
         override suspend fun create(person: Person): Result<Unit> {
            calls++
            release.await()
            return fixture.repository.create(person)
         }
      }
      val editor = fixture.open(repository = repository).withName()

      editor.effects.test {
         editor.onIntent(PersonIntent.Save)
         assertEquals(PersonEditorMode.Saving, editor.stateFlow.value.mode)
         editor.onIntent(PersonIntent.Save)
         editor.onIntent(PersonIntent.FirstNameChange("Grace"))
         editor.onIntent(PersonIntent.Cancel)
         runCurrent()
         assertEquals(1, calls)
         assertTrue(fixture.repository.created.isEmpty())
         expectNoEvents()

         release.complete(Unit)
         assertEquals(PersonEffect.Saved("Ada Lovelace"), awaitItem())
         assertEquals("Ada", fixture.repository.created.single().firstName)
         editor.onIntent(PersonIntent.Save)
         runCurrent()
         assertEquals(1, calls)
         expectNoEvents()
      }
   }

   @Test fun cancelBlocksSaveBeforeAnyoneConsumesTheEffect() = runTest(main.testDispatcher) {
      val editor = fixture.open().withName()
      editor.onIntent(PersonIntent.Cancel)
      editor.onIntent(PersonIntent.Save)
      editor.onIntent(PersonIntent.Cancel)
      runCurrent()

      editor.effects.test {
         assertEquals(PersonEffect.Cancelled, awaitItem())
         assertTrue(fixture.repository.created.isEmpty())
         expectNoEvents()
      }
   }

   @Test fun blocksSaveUntilGalleryImportFinishes() = runTest(main.testDispatcher) {
      val release = CompletableDeferred<Result<String>>()
      val storage = object : IImageFileStorage by fixture.storage {
         override suspend fun copyImageToAppStorage(sourceUri: Uri): Result<String> =
            release.await()
      }
      val editor = fixture.open(storage = storage).withName()
      editor.onIntent(PersonIntent.GalleryImageSelected(Uri.parse("content://gallery/ada")))
      assertEquals(PersonEditorMode.ImportingImage, editor.stateFlow.value.mode)

      editor.onIntent(PersonIntent.Save)
      runCurrent()
      assertTrue(fixture.repository.created.isEmpty())

      release.complete(Result.success("/images/new.jpg"))
      runCurrent()
      assertEquals(PersonEditorMode.Ready, editor.stateFlow.value.mode)

      editor.effects.test {
         editor.onIntent(PersonIntent.Save)
         assertEquals(PersonEffect.Saved("Ada Lovelace"), awaitItem())
         assertEquals(listOf("/images/new.jpg"), fixture.images.uploaded)
         assertEquals(FakeImageRepository.IMAGE_URL, fixture.repository.created.single().imagePath)
      }
   }

   @Test fun failedImportAndCancelKeepThePersistedImageReference() = runTest(main.testDispatcher) {
      // The persisted reference is a server URL. Cancel must not touch it.
      val saved = Person(id = "p1", firstName = "Ada", lastName = "Lovelace",
         imagePath = "http://127.0.0.1:5082/usedcarsapi/v1/images/original.jpg")
      fixture.repository.findResult = Result.success(saved)
      fixture.storage.copyResult = Result.failure(IllegalStateException("copy failed"))
      val editor = fixture.open(id = saved.id)
      runCurrent()

      editor.effects.test {
         editor.onIntent(PersonIntent.GalleryImageSelected(Uri.parse("content://gallery/broken")))
         assertTrue(awaitItem() is PersonEffect.ShowError)
         assertEquals(saved.imagePath, editor.stateFlow.value.form.imagePath)

         editor.onIntent(PersonIntent.CameraImageTaken("/images/replacement.jpg"))
         editor.onIntent(PersonIntent.RemoveImage)
         assertNull(editor.stateFlow.value.form.imagePath)
         editor.onIntent(PersonIntent.Cancel)
         assertEquals(PersonEffect.Cancelled, awaitItem())
         assertTrue(fixture.storage.deletedPaths.isEmpty())
         assertTrue(fixture.images.uploaded.isEmpty())
         assertTrue(fixture.repository.updated.isEmpty())
         assertEquals(saved, fixture.repository.findById(saved.id).getOrThrow())
      }
   }

   private fun PersonViewModel.withName(): PersonViewModel = apply {
      onIntent(PersonIntent.FirstNameChange("Ada"))
      onIntent(PersonIntent.LastNameChange("Lovelace"))
   }
}
