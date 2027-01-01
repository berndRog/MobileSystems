# A4_01_ImagePicker

English | [Deutsch](readme401_ger.md)

## Purpose and prerequisites

This project adds an image to each person. The image comes from the gallery or the camera. It builds on [A3_04_SwipeGestures](../A3_04_SwipeGestures/readme304.md).

Shared provides ready-made infrastructure: image storage, pickers, effect transport, `resultOf` and navigation.

PeopleData provides the Room database with its DAO and the sample data.

Prerequisites are A3_04, MVI with UiState and effects, and coroutines and Flow.

## Learning objectives

- You can integrate gallery and camera through Shared.
- You can distinguish content URI, FileProvider URI and private image path.
- You can explain why the app copies a gallery image.
- You can handle a result from another app as an intent.
- You can derive the allowed actions from an `EditorMode`.
- You can separate the stored image path from the lifetime of the file.

## Components

| Component | Responsibility |
| --- | --- |
| `GalleryPickerHandlerSingle` (Shared) | Opens the gallery and returns the content URI of one image |
| `CameraPickerHandler` (Shared) | Prepares a file, starts the camera and checks the result |
| `IImageFileStorage` (Shared) | Copies, checks and deletes image files in private storage |
| `ImageRenderer` (Shared) | Shows an image or a placeholder |
| `PersonAdapter` | Connects pickers, ViewModel and screen |
| `PersonViewModel` | Controls loading, input, image import, Save and Cancel |
| `PersonForm` | Holds the input and the current image path |
| `PeopleViewModel` | Observes the list and deletes after confirmation |
| `PersonRepository` | Observes the list and writes single people |
| `SeedDatabase`, `Seed` (PeopleData) | Fill an empty database at app start |
| `AppNavigation` | Connects navigation, ViewModels and Snackbar |

The ViewModel uses the repository and the image storage directly. There are no use cases here, because saving is a single write.

## Three addresses for one image

| Address | Example | Who uses it? |
| --- | --- | --- |
| Content URI of the gallery | `content://media/…` | The app reads the selected image with it. Access is only temporary. |
| FileProvider URI | `content://….fileprovider/…` | The camera app writes to a private file of this app with it. |
| Private image path | `/data/user/0/…/people41/….jpg` | Form, database and image display of this app |

The database always contains only the private image path.

## Image from the gallery

1. The user selects an image in the photo picker.
2. The adapter sends `GalleryImageSelected` with the content URI.
3. The ViewModel changes to the mode `ImportingImage`.
4. `copyImageToAppStorage()` copies the image to private storage.
5. The form receives the path of the copy, and the editor is `Ready` again.

The copy is needed because the app may lose access to the original later. The user can also delete the original. If no image is selected, the adapter sends no intent.

## Image from the camera

1. The handler first creates an empty private file.
2. The camera app receives the FileProvider URI of this file and writes the photo to it.
3. Android reports only whether the capture succeeded.
4. The handler checks that the file exists and is not empty.
5. The adapter sends `CameraImageTaken` with the private path. No copy is needed.

If the capture is canceled, the handler deletes the prepared file. Neither way needs a permission in the manifest, because another app takes the photo. [A4_02_CameraXPermissions](../A4_02_CameraXPermissions/readme402.md) shows a camera inside the app.

## Editor

| Mode | Meaning | Allowed actions |
| --- | --- | --- |
| `Loading` | The person is being loaded | Cancel |
| `LoadFailed` | The person is missing or loading failed | Cancel, and Retry for `Failed` |
| `Ready` | The form is ready | All except Retry |
| `ImportingImage` | A gallery image is being copied | Text input, Cancel |
| `Saving` | Room is storing the person | None |

`EditorMode` is a `sealed interface`. `LoadFailed` carries the load failure itself, so the UiState has no separate error field. `allows()` checks the rules of the table in one place. The mode changes before the coroutine starts, so a second click on Save has no effect.

**Save:** normalize the form → validate → build the person → repository → DAO. After a success the ViewModel sends `Saved`. After an error the form is kept.

**Cancel:** The ViewModel sends `Cancelled`. Room stays unchanged. NavDisplay handles System Back with a preview and `PopReason.CANCEL`. Only during `Saving` does the adapter intercept Back and discard it.

The arrow in the TopAppBar saves. After a load failure it cancels.

## What happens to the files?

| Action | Effect on the form | Effect on files |
| --- | --- | --- |
| Gallery | New path after copying | A new file is created |
| Camera | New path after the capture | The picker has already created the file |
| Remove image | Path becomes `null` | The file remains |
| Save | Room takes the current path | No change |
| Cancel | Room keeps the old path | No change |

## List, effects and navigation

The repository observes the database as a Flow. After every write the list shows the change without another call. A read error ends the Flow. Retry starts a new observation.

**Delete:** swipe → `RequestRemove` → Snackbar with action → `ConfirmRemove` → `_repository.remove(id)`. If the Snackbar disappears without the action, the person remains.

| Editor effect | `AppNavigation` |
| --- | --- |
| `Saved(fullName)` | `navigateBack(…, PopReason.SAVE)`, then a Snackbar |
| `Cancelled` | `navigateBack(…, PopReason.CANCEL)` |
| `ShowError(message)` | Snackbar while the visit is active |

The [navigation teaching materials](../TeachingMaterials/03_Navigation3/README.md) (in German) explain more.

## Deliberately accepted limitations

- **Image files remain.** This applies after Cancel, after replacing or removing an image, and after deleting a person. A real app must remove the photos of deleted people.
- **A camera result can be lost.** If Android stops the app during a capture, the editor reloads the person afterwards. It drops a result that arrives during `Loading` without a message.
- **Unsaved input is lost** if Android stops the process.
- **An update without a match goes unnoticed.** The DAO from PeopleData does not report how many rows it changed.
- **Sample data returns.** If you delete all people, the next start fills the database again.
- **Artificial delays** make loading and saving visible. `AppTiming` defines them, and unit tests set them to zero.

## Tests

| Area | Content |
| --- | --- |
| Course tests | Form, editor, Compose, gallery import and navigation |
| `validation` packages | Repository including list observation, repeated Save, failed import, delete confirmation, System Back and state restoration |
| `KoinSetupTest` | Starts Koin with the modules of `MainApplication` and resolves every ViewModel; a missing definition fails the test |

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Teaching materials

The teaching materials (in German) explain the topic across projects: [Images, camera and permissions](../TeachingMaterials/04_Images_CameraX/README.md), [Koin](../TeachingMaterials/00_Grundlagen/Koin_ger.md), and [Testing](../TeachingMaterials/00_Grundlagen/Testing_ger.md).

## Learning path

1. Trace a gallery image from the picker to the path in the form.
2. Trace a camera image. At which point is the file created?
3. Explain why only the gallery image is copied.
4. Press Save while an image is being copied. What prevents the write?
5. Change an image and cancel. Check the list and the image directory `people41`.
6. Cancel a capture in the camera app. Which file disappears?
7. Trace a deletion from the swipe to the new list.

## Continue with A5_01

[A5_01_PeopleRoom3](../A5_01_PeopleRoom3/readme501.md) uses the same editor and the same navigation. The new topic there is persistence: entity, DAO and database belong to the project.
