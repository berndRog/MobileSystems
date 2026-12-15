# A4_01_ImagePicker

A4_01 builds on A3_04_SwipeGestures. The list retains swipe-to-detail and deletion with snackbar confirmation. The editor adds gallery import, camera capture, image replacement and removal. A3_05 teaches undo as a separate exercise.

## Learning objectives

- Connect the Photo Picker and the external camera through Activity Result handlers.
- Distinguish a gallery content URI, a FileProvider URI and a private file path.
- Edit raw values in `PersonForm` and save a validated `Person` snapshot.
- Follow the reactive list projection and the repository write operations.
- Explain when an editor session cleans up originals and unsaved replacements.
- Trace a navigation effect from the ViewModel to the app navigator.

## Image acquisition and the editor session

| Source | Shared handler | Editor input |
| --- | --- | --- |
| Gallery | `GalleryPickerHandlerSingle` starts `PickVisualMedia` for one image | `GalleryImageSelected` carries a content URI. The delegate imports it into private storage. |
| Camera | `CameraPickerHandler` prepares a file, launches `TakePicture` with a FileProvider URI and confirms capture | `CameraImageTaken` carries the private path. The handler attempts to remove the temporary file if capture is cancelled. |

`PersonAdapter` connects the handlers to intents. `PersonScreen` receives values and callbacks. The delegate returns changes to the ViewModel, which stores the selected path in `PersonUiState.form.imagePath`. The renderer shows the image or a placeholder.

Koin provides one `IImageEdit` per editor visit, shared by the delegate and both save use cases. Replacement and removal can clean up unused files from the same visit immediately. Create and update persist the person before committing the new selection. Cancel discards unsaved files before emitting its navigation effect. Busy and closing guards protect in-progress operations and rejected camera results go through the delegate for cleanup.

## Form, list and persistence

The ViewModel keeps text input in `PersonForm`. Save normalizes and validates a snapshot and maps it to `Person`. Blank optional contacts become `null`. Text normalization preserves image paths.

`IPersonReadModel.observeListItems()` exposes a reactive `Flow<Result<List<PersonListItem>>>`. Its source is the Shared Room DAO. Retry waits for the previous collection to finish. The repository provides lookup, create, update and remove through the same injected DAO. The delete use case loads the current person by ID, calls the repository and then attempts image cleanup.

Ordinary cleanup failures after a completed delete are logged. Cancellation propagates. The ViewModels send messages and navigation requests through the effect dispatcher, while persistent load failures stay in UI state.

## Navigation and snackbars

`AppNavigation` uses Shared's `rememberSingleNavigationState`, `SingleNavigator` and `SingleNavDisplay`. The list is the root. A `PersonKey` contains the nullable person ID and the serialized ID of that visit. The navigator uses value equality when checking the key supplied by a callback.

The list ViewModel and shared snackbar state live above the display. Each editor visit owns its ViewModel. Each adapter manages its own scaffold and the active entry renders the snackbar. Only the confirmation action triggers deletion. A completed system back in the editor discards the session. Cancelling the predictive gesture keeps the editor and its session active. Restoration tests verify serialized app keys and visit identity.

## Transition to A5_01_PeopleRoom3

Both projects use the same navigation, MVI, form and image-editing concepts. A4_01 uses Shared's `AppDatabasePerson`, `IPersonDao`, `PersonDto` and `databaseModulePerson`. The domain entity, mapping, repository, read model and seeding live in A4_01. Its database and private image directory remain `people41.db` and `people41`.

Shared orders the list by first name and defines writes that return `Unit`. A successful result represents a completed DAO call. A5_01 declares its own Room stack and can check affected rows. A4_01 seeds an empty database during app startup.

[AppNavigation](src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt) · [PersonViewModel](src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt) · [AP 10.2](../TeachingMaterials/03_Navigation3/SharedNavigationMigration10_2_ger.md)
