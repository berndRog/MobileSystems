package de.rogallab.mobile.ui.camerax

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.concurrent.futures.CallbackToFutureAdapter
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.google.common.util.concurrent.ListenableFuture
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.usecases.PhotoUcSave
import de.rogallab.mobile.domain.usecases.VideoUcFinish
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.*
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import java.io.File
import java.util.concurrent.Executor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(
   sdk = [35],
   application = Application::class,
   shadows = [
      CameraViewModelTest.CaptureShadow::class,
      CameraViewModelTest.ProviderCompanionShadow::class,
   ],
   instrumentedPackages = ["androidx.camera.core", "androidx.camera.lifecycle"],
)
class CameraViewModelTest {
   private val _dispatcher = StandardTestDispatcher()
   private val _storage = RecordingStorage()
   private val _mediaStore = RecordingMediaStore()
   private val _store = ViewModelStore()
   private lateinit var _viewModel: CameraViewModel

   @Before
   fun setUp() {
      Dispatchers.setMain(_dispatcher)
      CaptureShadow.request = null
      CaptureShadow.startFailure = null
      val videoStore = UnusedVideoStore()
      _viewModel = CameraViewModel(
         ApplicationProvider.getApplicationContext(),
         _storage,
         videoStore,
         PhotoUcSave(_storage, _mediaStore),
         VideoUcFinish(videoStore),
         object : IStringProvider {
            override fun getString(resId: Int, vararg args: Any): String = resId.toString()
         },
         EffectDelegate(),
      )
      _store.put("camera", _viewModel)
   }

   @After
   fun tearDown() {
      _store.clear()
      Dispatchers.resetMain()
      ProviderCompanionShadow.failure = null
      CaptureShadow.request = null
      CaptureShadow.startFailure = null
   }

   @Test
   fun initialState_hasNoPreviewRecordingOrPublishedVideo() {
      assertNull(_viewModel.stateFlow.value.surfaceRequest)
      assertFalse(_viewModel.stateFlow.value.isRecording)
      assertNull(_viewModel.stateFlow.value.lastVideoUri)
      assertEquals(0, _storage.privateCalls)
   }

   @Test
   fun takePhoto_exportFailure_deletesPrivatePathAndEmitsError() = runTest(_dispatcher) {
      _mediaStore.exportFails = true
      _viewModel.effects.test {
         _viewModel.onIntent(CameraIntent.TakePhoto)
         runCurrent()
         requireNotNull(CaptureShadow.request).callback.onImageSaved(
            ImageCapture.OutputFileResults(null),
         )
         runCurrent()

         assertEquals(listOf(_storage.path), _storage.confirmed)
         assertEquals(listOf(_storage.path), _mediaStore.exported)
         assertEquals(listOf(_storage.path), _storage.deleted)
         assertEquals(CameraEffect.ShowError(R.string.camera_photo_failed.toString()), awaitItem())
         assertFalse(_viewModel.stateFlow.value.isRecording)
         assertNull(_viewModel.stateFlow.value.lastVideoUri)
         expectNoEvents()
      }
   }

   @Test
   fun takePhoto_privateFileFailure_emitsErrorAndStopsBeforeCapture() = runTest(_dispatcher) {
      _storage.creation = Result.failure(java.io.IOException("disk full"))
      _viewModel.effects.test {
         _viewModel.onIntent(CameraIntent.TakePhoto)
         runCurrent()

         assertEquals(CameraEffect.ShowError(R.string.camera_photo_failed.toString()), awaitItem())
         assertEquals(1, _storage.privateCalls)
         assertNull(CaptureShadow.request)
         assertTrue(_storage.confirmed.isEmpty())
         assertTrue(_storage.deleted.isEmpty())
         assertTrue(_mediaStore.exported.isEmpty())
         expectNoEvents()
      }
   }

   @Test
   fun takePhoto_passesPrivatePathToCameraXAndWaitsForCallback() = runTest(_dispatcher) {
      _viewModel.effects.test {
         _viewModel.onIntent(CameraIntent.TakePhoto)
         runCurrent()

         assertEquals(1, _storage.privateCalls)
         assertEquals(File(_storage.path), requireNotNull(CaptureShadow.request).output.file)
         assertTrue(_storage.confirmed.isEmpty())
         assertTrue(_storage.deleted.isEmpty())
         assertTrue(_mediaStore.exported.isEmpty())
         expectNoEvents()
      }
   }

   @Test
   fun takePhoto_savedCallback_confirmsExportsAndDeletesReturnedPath() = runTest(_dispatcher) {
      _viewModel.effects.test {
         _viewModel.onIntent(CameraIntent.TakePhoto)
         runCurrent()
         requireNotNull(CaptureShadow.request).callback.onImageSaved(
            ImageCapture.OutputFileResults(null),
         )
         runCurrent()

         assertEquals(listOf(_storage.path), _storage.confirmed)
         assertEquals(listOf(_storage.path), _mediaStore.exported)
         assertEquals(listOf(_storage.path), _storage.deleted)
         assertEquals(CameraEffect.ShowMessage(R.string.camera_photo_saved.toString()), awaitItem())
         expectNoEvents()
      }
   }

   @Test
   fun takePhoto_captureError_deletesPrivatePathWithoutPublishing() = runTest(_dispatcher) {
      _viewModel.effects.test {
         _viewModel.onIntent(CameraIntent.TakePhoto)
         runCurrent()
         requireNotNull(CaptureShadow.request).callback.onError(
            ImageCaptureException(ImageCapture.ERROR_CAPTURE_FAILED, "capture failed", null),
         )
         runCurrent()

         assertEquals(listOf(_storage.path), _storage.deleted)
         assertTrue(_storage.confirmed.isEmpty())
         assertTrue(_mediaStore.exported.isEmpty())
         assertEquals(CameraEffect.ShowError(R.string.camera_photo_failed.toString()), awaitItem())
         expectNoEvents()
      }
   }

   @Test
   fun takePhoto_startThrows_deletesPrivatePathAndEmitsError() = runTest(_dispatcher) {
      CaptureShadow.startFailure = IllegalStateException("camera unavailable")
      _viewModel.effects.test {
         _viewModel.onIntent(CameraIntent.TakePhoto)
         runCurrent()

         assertEquals(listOf(_storage.path), _storage.deleted)
         assertTrue(_storage.confirmed.isEmpty())
         assertTrue(_mediaStore.exported.isEmpty())
         assertEquals(CameraEffect.ShowError(R.string.camera_photo_failed.toString()), awaitItem())
         expectNoEvents()
      }
   }

   @Test
   fun takePhoto_confirmationFailure_deletesPrivatePathAndDoesNotExport() = runTest(_dispatcher) {
      _storage.confirmationFails = true
      _viewModel.effects.test {
         _viewModel.onIntent(CameraIntent.TakePhoto)
         runCurrent()
         requireNotNull(CaptureShadow.request).callback.onImageSaved(
            ImageCapture.OutputFileResults(null),
         )
         runCurrent()

         assertEquals(listOf(_storage.path), _storage.confirmed)
         assertEquals(listOf(_storage.path), _storage.deleted)
         assertTrue(_mediaStore.exported.isEmpty())
         assertEquals(CameraEffect.ShowError(R.string.camera_photo_failed.toString()), awaitItem())
         expectNoEvents()
      }
   }

   @Test
   fun cameraInitializationFailure_emitsOneUnavailableEffect() = runTest(_dispatcher) {
      ProviderCompanionShadow.failure = IllegalStateException("no available camera")
      _viewModel.effects.test {
         _viewModel.bindToCamera(testLifecycleOwner())

         assertEquals(CameraEffect.ShowError(R.string.camera_unavailable.toString()), awaitItem())
         expectNoEvents()
      }
   }

   @Test
   fun cancelledCameraInitialization_propagatesCancellationWithoutAnEffect() = runTest(_dispatcher) {
      val cancelled = CancellationException("screen left")
      ProviderCompanionShadow.failure = cancelled
      _viewModel.effects.test {
         val result = runCatching { _viewModel.bindToCamera(testLifecycleOwner()) }

         assertSame(cancelled, result.exceptionOrNull())
         expectNoEvents()
      }
   }

   private fun testLifecycleOwner(): LifecycleOwner = object : LifecycleOwner {
      override val lifecycle = LifecycleRegistry.createUnsafe(this)
   }

   @Implements(ProcessCameraProvider.Companion::class)
   class ProviderCompanionShadow {
      @Implementation
      fun getInstance(context: Context): ListenableFuture<ProcessCameraProvider> =
         CallbackToFutureAdapter.getFuture { completer ->
            completer.setException(requireNotNull(failure))
            "Camera initialization failure"
         }

      companion object {
         var failure: Exception? = null
      }
   }

   // Only the hardware boundary is intercepted. Builders, callbacks and the
   // use-case orchestration stay real. No camera device is needed.
   @Implements(ImageCapture::class)
   class CaptureShadow {
      data class Request(
         val output: ImageCapture.OutputFileOptions,
         val callback: ImageCapture.OnImageSavedCallback,
      )

      @Implementation
      fun takePicture(
         output: ImageCapture.OutputFileOptions,
         executor: Executor,
         callback: ImageCapture.OnImageSavedCallback,
      ) {
         startFailure?.let { throw it }
         request = Request(output, callback)
      }

      companion object {
         var request: Request? = null
         var startFailure: RuntimeException? = null
      }
   }

   private class RecordingStorage : IImageFileStorage {
      val path = "/private/camerax/returned-image.jpg"
      var creation: Result<String> = Result.success(path)
      var privateCalls = 0
      var confirmationFails = false
      val confirmed = mutableListOf<String>()
      val deleted = mutableListOf<String?>()

      override suspend fun createPrivateImageFile(): Result<String> {
         privateCalls++
         return creation
      }
      override suspend fun createCameraImageFile(): Result<CameraImageFile> =
         error("CameraX must not request a FileProvider Uri")
      override suspend fun confirmCameraImageFile(imagePath: String): Result<String> {
         confirmed += imagePath
         return if (confirmationFails) Result.failure(IllegalStateException("empty image"))
         else Result.success(imagePath)
      }
      override suspend fun deleteImageFromAppStorage(imagePath: String?): Result<Unit> {
         deleted += imagePath
         return Result.success(Unit)
      }
      override suspend fun copyImageToAppStorage(sourceUri: Uri): Result<String> = error("unused")
      override suspend fun saveDrawableToAppStorage(
         drawableResId: Int, fileName: String, format: ImageFileFormat, quality: Int,
      ): Result<String> = error("unused")
   }

   private class RecordingMediaStore : IImageMediaStore {
      val exported = mutableListOf<String>()
      var exportFails = false
      override suspend fun exportImageToMediaStore(
         imagePath: String, groupName: String, fileName: String?,
      ): Result<Uri> {
         exported += imagePath
         assertEquals("A4_02_CameraX", groupName)
         assertTrue(requireNotNull(fileName).startsWith("IMG_"))
         return if (exportFails) Result.failure(java.io.IOException("gallery unavailable"))
         else Result.success(Uri.parse("content://test/saved"))
      }
      override suspend fun deleteImageFromMediaStore(imageUri: Uri): Result<Unit> = error("unused")
   }

   private class UnusedVideoStore : IVideoMediaStore {
      override suspend fun createPendingVideo(
         groupName: String, fileName: String?,
      ): Result<PendingVideo> = error("unused")
      override suspend fun publishVideo(videoUri: Uri): Result<Uri> = error("unused")
      override suspend fun deleteVideoFromMediaStore(videoUri: Uri): Result<Unit> = error("unused")
   }
}
