# MobileSystems

English | [Deutsch](readme_ger.md)

This repository contains independent Android app projects (`A2_*`, `A3_*`, `A4_*`, `A5_*`, and later sections) and two Android libraries: `Shared` for all apps and `PeopleData` for the person data of chapters 2 to 4. Open an **app directory directly** in Android Studio, for example `A5_10_PeopleRetrofit`. Its Gradle build includes only that app, `Shared` and, for A2_04 to A4_01, `PeopleData`; the repository root is not an aggregate build.

## Set up a fresh clone

Install the Android SDK and set `ANDROID_HOME` to its location. On a Mac with Android Studio's default SDK location:

```bash
export ANDROID_HOME="$HOME/Library/Android/sdk"
```

Use the actual SDK path on another computer. The builds need the SDK platform and build tools configured by the project. The Gradle wrapper and Java 21 toolchain are configured in the repository; the first build may download missing components.

`local.properties` is ignored by Git, including symbolic links with that name. Neither the root file nor app-local files are present after a fresh clone. The build scripts still work when `ANDROID_HOME` points to a valid SDK. For Android Studio, you can let the IDE create `local.properties` in each opened app, or create an app-local file containing `sdk.dir=/absolute/path/to/Android/sdk`. Older apps do not inherit a root-level `local.properties`. Do not put `sdk.dir` in `gradle.properties` or commit machine-specific SDK paths.

## Learning progression

The projects build on one another. Each step adds one main concept to the previous examples:

- `A2_01_Count`: introduce observable Compose state, state hoisting, and recomposition.
- `A2_02_Layout`: arrange content with `Column`, `Row`, and `Box`, compare image scaling and use an image as background.
- `A2_03_TextField`: connect text input to stateholders, MVVM, and MVI.
- `A2_04_LazyColumn`: display keyed lists and connect list events to observed Room data.
- `A3_01_Material`: build a form with Material 3, validate input, and provide texts in two languages.
- `A3_02_EffectHandling`: separate persistent UI state from one-time messages and errors.
- `A3_03_Navigation`: connect list and editor with Navigation 3 and a single back stack.
- `A3_04_SwipeGestures`: swipe to open a person or to delete it after a question.
- `A3_05_SwipeDeleteUndo`: hide people at once, offer Undo, and delete them only afterwards.
- `A4_01_ImagePicker`: take images from gallery and camera and store their path with the person.
- `A4_02_CameraXPermissions`: build an own camera with CameraX, request runtime permissions, store photos and videos in the gallery.
- `A5_01_PeopleRoom3`: persist people in Room 3 behind a repository.
- `A5_02_UsedCarsRoom3`: model sellers, cars, and test drives with Room relationships.
- `A5_10_PeopleRetrofit`: store people and images on a server; upload the image first, then save the person.
- `A5_11_NewsApiRetrofit`: search news through REST, save articles in Room, two tabs with their own back stacks.
- `A5_12_NewsApiPagingRetrofit`: load search results page by page while scrolling and cache images.
- `A5_13_UsedCarsRetrofit`: store people, cars, and test drives on a server; upload several images, load finished lists, and let the server check bookings.

The persistence examples form these pairs:

| Room 3 | Retrofit |
| --- | --- |
| `A5_01_PeopleRoom3` | `A5_10_PeopleRetrofit` |
| `A5_02_UsedCarsRoom3` | `A5_13_UsedCarsRetrofit` |

`A5_11_NewsApiRetrofit` combines a REST API with local Room persistence.

## Project guides

Each app project and both libraries have an English and a German guide. Follow the app rows from Compose fundamentals through effects, navigation, images, Room, and web APIs:

| Project | Focus | Guides |
| --- | --- | --- |
| `A2_01_Count` | Counter state, state hoisting, and recomposition | [English](A2_01_Count/readme201.md) · [Deutsch](A2_01_Count/readme201_ger.md) |
| `A2_02_Layout` | `Column`, `Row`, `Box`, and images | [English](A2_02_Layout/readme202.md) · [Deutsch](A2_02_Layout/readme202_ger.md) |
| `A2_03_TextField` | Text input with stateholder, MVVM, and MVI variants | [English](A2_03_TextField/readme203.md) · [Deutsch](A2_03_TextField/readme203_ger.md) |
| `A2_04_LazyColumn` | Keyed person list, Room observation, and list events | [English](A2_04_LazyColumn/readme204.md) · [Deutsch](A2_04_LazyColumn/readme204_ger.md) |
| `A3_01_Material` | Form with Material 3, validation, and two languages | [English](A3_01_Material/readme301.md) · [Deutsch](A3_01_Material/readme301_ger.md) |
| `A3_02_EffectHandling` | One-time UI effects | [English](A3_02_EffectHandling/readme302.md) · [Deutsch](A3_02_EffectHandling/readme302_ger.md) |
| `A3_03_Navigation` | Navigation 3 with a single back stack | [English](A3_03_Navigation/readme303.md) · [Deutsch](A3_03_Navigation/readme303_ger.md) |
| `A3_04_SwipeGestures` | Swipe actions and delete confirmation | [English](A3_04_SwipeGestures/readme304.md) · [Deutsch](A3_04_SwipeGestures/readme304_ger.md) |
| `A3_05_SwipeDeleteUndo` | Hiding and Undo | [English](A3_05_SwipeDeleteUndo/readme305.md) · [Deutsch](A3_05_SwipeDeleteUndo/readme305_ger.md) |
| `A4_01_ImagePicker` | Images from gallery and camera | [English](A4_01_ImagePicker/readme401.md) · [Deutsch](A4_01_ImagePicker/readme401_ger.md) |
| `A4_02_CameraXPermissions` | Own camera with CameraX, permissions and MediaStore | [English](A4_02_CameraXPermissions/readme402.md) · [Deutsch](A4_02_CameraXPermissions/readme402_ger.md) |
| `A5_01_PeopleRoom3` | People stored in Room 3 | [English](A5_01_PeopleRoom3/readme501.md) · [Deutsch](A5_01_PeopleRoom3/readme501_ger.md) |
| `A5_02_UsedCarsRoom3` | Sellers, cars, and test drives with Room relationships | [English](A5_02_UsedCarsRoom3/readme502.md) · [Deutsch](A5_02_UsedCarsRoom3/readme502_ger.md) |
| `A5_10_PeopleRetrofit` | People stored through the PeopleApi with image upload | [English](A5_10_PeopleRetrofit/readme510.md) · [Deutsch](A5_10_PeopleRetrofit/readme510_ger.md) |
| `A5_11_NewsApiRetrofit` | Read-only News API search; selected articles saved locally in Room | [English](A5_11_NewsApiRetrofit/readme511.md) · [Deutsch](A5_11_NewsApiRetrofit/readme511_ger.md) |
| `A5_12_NewsApiPagingRetrofit` | News read model with Paging, German language filtering and Coil caching | [English](A5_12_NewsApiPagingRetrofit/readme512.md) · [Deutsch](A5_12_NewsApiPagingRetrofit/readme512_ger.md) |
| `A5_13_UsedCarsRetrofit` | A5_02's people, cars, and test drives through the UsedCarsApi | [English](A5_13_UsedCarsRetrofit/readme513.md) · [Deutsch](A5_13_UsedCarsRetrofit/readme513_ger.md) |
| `Shared` (library) | Reusable UI, image, Room, network, and DI components | [English](Shared/readme.md) · [Deutsch](Shared/readme_ger.md) |
| `PeopleData` (library) | Room database and sample data for people, chapters 2 to 4 | [English](PeopleData/readme.md) · [Deutsch](PeopleData/readme_ger.md) |

## Test layout

Tests use the normal Android source sets: `src/test/java` for local JVM tests and `src/androidTest/java` for tests requiring Android or Compose on a device. Test packages mirror production packages. Module-local helpers live in `de.rogallab.mobile.testing`.

- `A2_01_Count`: local ViewModel state test and an instrumented counter-button test.
- `A2_02_Layout`: an instrumented test checks the heading and vertical order of the three boxes; the layout example has no separate local JVM test.
- `A2_03_TextField`: local MVVM/MVI state tests and instrumented tests for save-button enablement and the MVI adapter.
- `A2_04_LazyColumn`: a local person-mapping test and an instrumented list-card interaction test.
- `A3_01_Material`: mapping, validation, editor, list, and repository, form and list on the device.
- `A3_02_EffectHandling`: effects in the ViewModel, Snackbar on the device, editor, list, and repository.
- `A3_03_Navigation`: the way to the editor and back, predictive Back, state restoration, editor, list, and repository.
- `A3_04_SwipeGestures`: both swipe gestures, deletion with a question, editor, repository, and navigation.
- `A3_05_SwipeDeleteUndo`: Undo without a write, deletion after the Snackbar ends, failures, scrolling after Undo, editor, repository, and navigation.
- `A4_01_ImagePicker`: form, editor, image import, repository, delete confirmation, and navigation.
- `A4_02_CameraXPermissions`: saving photos and videos with all error paths, camera not available, permission flow, and navigation to the viewer.
- `A5_01_PeopleRoom3`: DAO, repository, editor, image import, list, and navigation.
- `A5_02_UsedCarsRoom3`: relationships, foreign keys, JOINs, use case for test drives, three editors and lists, and navigation.
- `A5_10_PeopleRetrofit`: order of image upload and save, requests sent to the API, repository, list, editor, and UI behavior.
- `A5_11_NewsApiRetrofit`: search, saved articles, read model, DAO, repository, requests sent to the API, and navigation; on request a test against the real News API.
- `A5_12_NewsApiPagingRetrofit`: loading, appending and retrying pages, image cache, saved articles, requests sent to the API, and navigation; on request a test against the real News API.
- `A5_13_UsedCarsRetrofit`: saving a car with several images, lists with one request each, rejected bookings, requests sent to the API, the three editors and lists, and navigation.
- `Shared`: local tests cover utilities, storage, `SnackbarController`, `EffectDelegate`, and visual removal. Instrumented tests cover Android-backed storage, image picking, and Compose components.
- `PeopleData`: a local test covers `PersonDto`. Instrumented tests cover the DAO and the Koin database module.

The apps target Android API 37. Android-related local tests using Robolectric 4.16.1 select supported test API 35 with `@Config(sdk = [35])`; this does not change the production target. `MainDispatcherRule` switches `Alog` to non-Android output so pure JVM tests do not call `android.util.Log`.

Tests need not be physically next to production files, but they must belong to a Gradle test source set. Larger projects can use Gradle `testFixtures` or a separate test-support module; these teaching projects keep their small helpers in each module.

### Build and test all apps

From the repository root, run the three scripts in order. Each script also works on its own and from another working directory.

```bash
export ANDROID_HOME="$HOME/Library/Android/sdk" # adjust to your machine
./scripts/assembleDebug.sh && \
./scripts/testDebugUnitTest.sh && \
./scripts/connectedDebugAndroidTest.sh
```

1. `assemble.sh` deletes each app's local Gradle configuration cache, prints its name, and runs `assembleDebug`.
2. `test.sh` prints each app's name and runs local JVM tests with `testDebugUnitTest`.
3. `androidtest.sh` prints each app's name and runs `connectedDebugAndroidTest` on a connected device or emulator. It marks apps without Android tests as skipped. It fails if an app has Android tests but Gradle produces no test results, even when Gradle exits successfully.

Each script stops at the first failure. `&&` starts the next phase only after the previous one succeeds. Only the per-app configuration cache is removed; Gradle's global cache of downloaded dependencies remains. The scripts use `--quiet --warning-mode=none` to hide routine Gradle messages while keeping failures visible. For diagnosis, run the affected app's Gradle task without those options.

The test runners run `Shared` once through the first app and `PeopleData` once through the first app that includes it. Both libraries have separate rows in the test report.

If multiple devices are connected, select one explicitly, for example:

```bash
ANDROID_SERIAL=emulator-5554 ./scripts/connectedDebugAndroidTest.sh
```

This also avoids an installation conflict if another device has the same application ID installed with a different signing certificate. Instrumented tests need a device or emulator; builds and local JVM tests do not.

To rerun one app with full Gradle output, use `./gradlew -p A3_05_SwipeDeleteUndo testDebugUnitTest` or `ANDROID_SERIAL=emulator-5554 ./gradlew -p A3_05_SwipeDeleteUndo connectedDebugAndroidTest`. Local test reports are under `A3_05_SwipeDeleteUndo/build/reports/tests/testDebugUnitTest/`; Android test reports are under `A3_05_SwipeDeleteUndo/build/reports/androidTests/connected/debug/`.

The scripts build the apps one at a time. Gradle can execute tasks within a build in parallel according to `gradle.properties`. Concurrent app builds are not supported by this layout because they share the output directories of `Shared` and `build-logic`.

## Export an app as a standalone project

From the repository root:

```bash
bash scripts/createStandAlone.sh A5_01_PeopleRoom3
# Optional: another destination directory that does not exist yet
bash scripts/createStandAlone.sh A5_01_PeopleRoom3 --destination /path/to/PeopleStandalone
```

Requires Bash 3.2 or later and rsync. The default destination is a sibling of MobileSystems named after the app. Its parent must exist outside the repository; existing destinations are never overwritten.

The export contains `app/`, `shared/`, `build-logic/`, the Gradle wrapper, version catalog and ProGuard rules. If the app includes `PeopleData`, the export also contains `peopledata/`. Shared symbolic links become real files. Gradle paths and module dependencies are adjusted, preserving the original application ID. Source projects remain unchanged. Build outputs, caches, IDE files and `local.properties` are excluded.

Open the **exported project root** in Android Studio and configure its SDK location, or use `ANDROID_HOME`. Verify it with `./gradlew :app:assembleDebug :app:testDebugUnitTest :shared:testDebugUnitTest`. If the export includes `peopledata/`, also run `./gradlew :peopledata:testDebugUnitTest`. Configure app-specific local settings such as `NEWS_API_KEY` again in the export.

## Create and open another app

From the repository root:

```bash
./scripts/create-app-project.sh A6_01_Sensors
```

The name must match `A<section>_<two-digit number>_<Name>`, for example `A6_01_Sensors`. The directory and its derived application ID must be unused. The script creates a starter app with a manifest and `MainActivity`, copies the Gradle settings and app build file from `A2_02_Layout`, and links the shared Gradle files and wrapper. If a root `local.properties` exists, the new app gets an ignored link to it. The script does not copy another app's source code or change `Shared`.

Check the new project with:

```bash
cd A6_01_Sensors
./gradlew projects
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

The `projects` output should show this app as the root project and only `:Shared` as a module. Open `MobileSystems/A6_01_Sensors` through **File → Open** in Android Studio and sync Gradle. Opening the repository root does not load all apps.

All apps use the common `gradle/libs.versions.toml` catalog and Kotlin convention plugins in `build-logic`: `mobile.android.application` for apps and `mobile.android.library` for `Shared` and `PeopleData`. Sync already open app projects after changing either. Put app-specific dependencies and BuildConfig fields in that app's `build.gradle.kts`.

`A5_11_NewsApiRetrofit` accepts `NEWS_API_KEY` as a Gradle property or in its own `local.properties`; a root `local.properties` is a fallback. Without a key, its `BuildConfig.NEWS_API_KEY` is empty. Keep keys out of Git.

Commit new project files and the versioned Gradle symlinks. `local.properties` and links with that name stay local. On Windows, Git and Windows must support symbolic links for the shared wrapper and Gradle files.
