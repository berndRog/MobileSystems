# A4_02_CameraXPermissions

English | [Deutsch](readme402_ger.md)

## Purpose and prerequisites

This project builds its own camera with CameraX. It takes photos and videos and stores them in the gallery. A viewer plays videos. Unlike [A4_01_ImagePicker](../A4_01_ImagePicker/readme401.md), the app controls the camera itself. It therefore needs runtime permissions.

A4_02 is a special case in the course. There are no people and no database. The focus is on CameraX, permissions and the MediaStore.

Shared provides ready-made infrastructure: private image storage, MediaStore for photos and videos, video picker, video player, effect transport and navigation.

Prerequisites are A4_01, MVI with UiState and effects, and coroutines.

## Learning goals

- You can request runtime permissions and handle every answer.
- You can bind CameraX to the lifecycle and release the camera again.
- You can store photos and videos in the gallery in two safe steps.
- You can choose scopes according to their task.

## Components

| Component | Task |
| --- | --- |
| `CameraAndAudioPermissionsHandler` | Requests camera and microphone and shows the content only with camera permission |
| `CameraAdapter` | Connects ViewModel, lifecycle and permissions with the screen |
| `CameraScreen` | Shows the viewfinder and the controls |
| `CameraViewModel` | Binds CameraX, takes photos and records videos |
| `PhotoUcSave` | Checks the private photo, exports it and deletes the private copy |
| `VideoUcFinish` | Publishes a video or discards an unusable recording |
| `VideoViewerAdapter`, `VideoViewerViewModel` | Connect picker, state and screen of the viewer |
| `VideoViewerScreen` | Shows the selection or the player |
| `IImageFileStorage` (Shared) | Creates the private file for the photo |
| `IImageMediaStore`, `IVideoMediaStore` (Shared) | Write photos and videos to the gallery |
| `VideoPickerHandlerSingle`, `VideoPlayer` (Shared) | Video selection and playback with ExoPlayer |
| `AppNavigation` | Single navigation from Shared with camera and viewer |

## Permissions

The app requests `CAMERA` and `RECORD_AUDIO` on the first start. Without camera permission it shows a hint with a button. The microphone is optional. Without it the video has no sound.

| Case | Display |
| --- | --- |
| Camera granted | Viewfinder and controls |
| Camera denied | Hint and "Allow access" |
| Camera permanently denied | Hint and "Open settings" |

After returning from the settings, the app checks the permissions again. After a rotation no second dialog appears. `rememberSaveable` keeps this information.

From Android 10 on, the MediaStore needs no write permission. The app can be installed without a camera. It then reports "The camera is unavailable."

## Binding the camera

`CameraAdapter` starts `bindToCamera` in a `LaunchedEffect`. The function binds Preview, ImageCapture and VideoCapture to the lifecycle. Then it waits with `awaitCancellation()`. When the user leaves the screen, Compose cancels the effect. `finally` releases the camera.

`bindToCamera` is not a user action. It is therefore not an intent.

## Saving a photo

1. The ViewModel creates an empty private JPEG file.
2. CameraX writes the photo into this file.
3. `PhotoUcSave` checks the file and exports it to the album `A4_02_CameraX`.
4. The private file is always deleted, even after an error.

So a half-written image never appears in the gallery.

## Saving a video

1. `IVideoMediaStore` creates a hidden entry (`IS_PENDING`).
2. The recorder writes directly into its descriptor. A private copy would use twice the space for large videos.
3. Only `VideoRecordEvent.Finalize` reports the end of the recording.
4. `VideoUcFinish` publishes the video or deletes the entry.

If the user rotates the device or leaves the app, the app releases the camera. CameraX ends the recording with `ERROR_SOURCE_INACTIVE`. The video up to that point is still usable and is saved. If the file is empty, for example after an immediate rotation, the app discards it and reports an error.

## Two scopes

| Scope | Task |
| --- | --- |
| `viewModelScope` | Preparation. Ends with the ViewModel. |
| `_finishScope` | Finishing photos and videos. Keeps running after `onCleared()`. |

Without `_finishScope` a hidden video or a private file could be left behind. The `EffectDispatcher` sends the messages in the coroutine of `_finishScope`.

## Navigation and viewer

A4_02 uses the single navigation from Shared, like [A4_01](../A4_01_ImagePicker/readme401.md). The navigator checks with `from` whether the visit is still on top. A double click on "Back to camera" therefore has no effect.

The viewer starts with the last recording or with the selection. System Back first closes the video and then the viewer.

As in A3_04, `AppNavigation` holds the `SnackbarHostState`. Each adapter has its own `Scaffold`. Only the active visit shows the host. A message from the camera therefore stays visible in the viewer. In the camera the snackbar sits above the button bar. The animation duration comes from `AppTiming` via Koin.

## Accepted limitations

- **A recording ends on rotation.** The app does not lock the orientation and does not continue the recording.
- **AndroidViewModel** is a simplification. CameraX needs the application context. A separate camera interface would be cleaner.
- **Only the back camera** is used.

## Tests

| Area | Content |
| --- | --- |
| Unit tests | Saving a photo and all error paths, camera not available, usable recordings, `VideoUcFinish`, viewer |
| Android tests | Permission flow without system dialog, controls, double click on "Back to camera" |
| `KoinSetupTest` | Starts Koin with the modules of `MainApplication` and resolves every ViewModel; a missing definition fails the test |

The unit tests need no camera. Only the hardware boundary is replaced.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Manual test

1. Start a video, rotate after 5 seconds. The video is in the gallery and plays.
2. Start a video, press Home, open the app again. Same result as 1.
3. Deny the camera, rotate the device. No second dialog.
4. Deny permanently, allow in the settings, return. The viewfinder appears.
5. Deny the microphone, record a video. Video without sound.

## Teaching materials

The teaching materials (in German) explain the topic across projects: [Images, camera and permissions](../TeachingMaterials/04_Images_CameraX/README.md), [Koin](../TeachingMaterials/00_Grundlagen/Koin_ger.md), and [Testing](../TeachingMaterials/00_Grundlagen/Testing_ger.md).

## Learning path

1. Follow the permission flow on the first start.
2. Follow a photo from the private file to the gallery.
3. Follow a video from the hidden entry to publication.
4. Explain why finishing runs in `_finishScope`.
5. Rotate the device during a recording. Which error code arrives, and what happens to the video?
