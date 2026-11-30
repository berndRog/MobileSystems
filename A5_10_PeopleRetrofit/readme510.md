# A5_10_PeopleRetrofit

English | [Deutsch](readme510_ger.md)

## Purpose and prerequisites

**A5_10 continues [A5_01_PeopleRoom3](../A5_01_PeopleRoom3/readme501.md) with a different data source.** The people list, form, navigation, image picker, use cases, and `IPersonRepository` contract remain familiar. A5_01 implements the contract with a local Room database and DAO; A5_10 implements it with Retrofit calls to a remote `PeopleApi`. The focus is the boundary between domain logic and HTTP, not a second Room database.

Students should know the repository and dependency-injection structure from A5_01, Kotlin coroutines/`Flow`, and basic JSON and HTTP methods.

## Learning objectives

After studying the module, students should be able to:

- Translate GET, POST, PUT, and DELETE operations into a Retrofit interface using `@Path` and `@Body`.
- Separate the JSON transport model `PersonDto` from the domain entity `Person` through mapping functions.
- Explain why a one-shot HTTP response cannot replace Room's observable `Flow` directly.
- Trace how Koin connects the shared Retrofit/OkHttp infrastructure, `IPersonWebservice`, and `PersonRepository`.
- Distinguish a local image file from the path string stored by `PeopleApi`.
- Preserve coroutine cancellation and map network failures before they reach the ViewModel.

## From Room to the Web API

| A5_01 | A5_10 |
| --- | --- |
| `IPersonDao` queries the local Room table. | `IPersonWebservice` sends requests to `PeopleApi`. |
| Room re-emits `Flow<List<PersonDto>>` after table changes. | GET returns one server snapshot. `PersonRepository` keeps the latest known list in an in-memory `MutableStateFlow`. |
| Room annotations define the persistence model. | `@Serializable` defines the JSON transport model; Retrofit annotations define the HTTP contract. |

`domain.repositories.IPersonRepository` exposes `findById()`, `create()`, `update()`, and `remove()`. The list UI observes `IPersonReadModel.observeListItems()` and receives immutable `PersonListItem` projections. `data.readmodels.PersonReadModel` maps the concrete repository's existing `observeAll()` stream; it makes no additional HTTP requests and maintains no separate state. On observation, the repository fetches a fresh list from the server. After a successful create, update, or delete, it adjusts its in-memory state so active UI collectors receive the change. This state is neither an offline database nor a durable cache. The repository maps technical failures through `NetworkExceptionMapper` and lets `CancellationException` propagate.

`IPersonWebservice` uses `peopleapi/v1/people` for list, count, and create requests; `peopleapi/v1/people/{id}` addresses one person. `PersonDto.imageUrl` is mapped to and from `Person.imagePath`.

The separate C# `PeopleApi` exposes this JSON-only OpenAPI v1 contract:

| Method and path | Purpose | Success status |
| --- | --- | --- |
| `GET /peopleapi/v1/people` | Return all people | `200` |
| `GET /peopleapi/v1/people/count` | Return the number of people | `200` |
| `GET /peopleapi/v1/people/{id}` | Return one person by UUID | `200` |
| `POST /peopleapi/v1/people` | Create a person from JSON | `201` |
| `PUT /peopleapi/v1/people/{id}` | Replace editable fields using JSON | `200` |
| `DELETE /peopleapi/v1/people/{id}` | Delete one person | `204` |

The route ID is a UUID. The JSON `PersonDto` has `id`, `firstName`, `lastName`, `email`, `phone`, and nullable `imageUrl`. The API may return `ProblemDetails` on errors such as invalid input (`400`), missing people (`404`), conflicts on create (`409`), or server failures (`500`). `imageUrl` is stored as a string; the API has no endpoint that receives or serves image files.

## Image boundary in A5_10

Images selected from the gallery or camera, and images created for seed data, remain files in the app's private Android storage (`people510`). The JSON request contains **only their local path as a nullable `imageUrl` string**. `PeopleApi` stores that string; it receives no image bytes and has no image-upload or image-delete endpoint in this module. A path from one device is therefore not a portable image URL for another client.

The create/update use cases commit the local image edit only after the person request succeeds. On delete, the server record is removed first; local file cleanup follows as a best-effort operation. `SeedApi` calls `countAll()` and creates example people only when the API is empty. Their locally generated image paths are sent through the same JSON person endpoint.

## Request and resource boundaries

Each new collection of `observeAll()` performs an initial list GET before observing the shared repository snapshot. The read model only projects that stream. Successful writes update the snapshot without another list GET. There is no polling or server push; another client's changes require a fresh collection, such as Retry. Retry joins the previous collector before subscribing again.

The adapters separate lifecycle-aware state collection from effect handling. System Back requests Cancel, while the toolbar arrow requests Save when the form is available. Navigation follows the ViewModel's closing effect. The navigation host owns the shared Snackbar; only the action of the delete-confirmation Snackbar sends ConfirmRemove. Dismissal leaves the person intact.

HTTP persistence and local image commit are separate steps. Save preserves the selected local file; obsolete originals can be cleaned up during commit. Ordinary file-cleanup failures are logged, and cancellation propagates. The server stores a path string and cannot provide that private file to other devices. Seeding and list loading run independently; the initial list GET is not guaranteed to wait for seeding.

## Run and inspect

Start the separate C# `PeopleApi` on the computer, listening on **`0.0.0.0:5080`**. `0.0.0.0` is the server's bind address, not an address to enter in the Android client. On the computer, check the API with `curl http://127.0.0.1:5080/peopleapi/v1/people/count`.

### Android Virtual Device (AVD)

Forward the emulator's port to the computer with ADB:

```bash
adb reverse tcp:5080 tcp:5080
```

Keep `Globals.baseUrl` at `http://127.0.0.1:5080/`. Through `adb reverse`, this address reaches the API on the computer. Reapply the forwarding rule after reconnecting or restarting the emulator if necessary.

### Physical test phone on the same Wi-Fi network

Find the computer's **LAN IP address** on that Wi-Fi network, for example `192.168.1.25`. Change `Globals.baseUrl` to `http://192.168.1.25:5080/`, then rebuild and reinstall the app. The phone's own `127.0.0.1` does not refer to the computer. No `adb reverse` rule is needed for this Wi-Fi route. Allow incoming TCP port 5080 through the computer's firewall and ensure the Wi-Fi network does not isolate devices; test the URL from the phone's browser if the app cannot connect. Replace the example IP with the actual address.

The app's manifest permits the HTTP traffic used by this teaching setup. Open this directory as an independent Android Studio project, or run its wrapper here:

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest # connected device or emulator required
```

The local tests cover DTO mapping, use cases, navigation, ViewModel behavior, image editing, and successful and failed repository deletion with fakes; they do not need a running API. The instrumented tests exercise swipe, create/save/cancel navigation, system Back, Snackbar placement, and real local gallery-file import. To investigate a network failure, check that the service is running and that the AVD forwarding or the computer's LAN IP configured in the app matches the selected setup.

## Effect handling

Shared's EffectDispatcher resolves ordinary message resources and delivers the existing Person and People effects. launchShowError and launchEmit start delivery from intents; showError, showMessage, and emit stay in running Retrofit/image operations. Success messages precede back navigation. `userMessageOr(fallback, stringProvider)` resolves network errors centrally in Shared/UI; other errors retain the feature fallback. Persistent load failures are logged once without an additional error effect. Retry waits for the previous list collector with `cancelAndJoin()`. The save guard also resets when delivery is cancelled. Delete confirmation text and its action label remain in the ViewModel.

## Shared UI architecture and local image sessions

A5_01 is the reference for local images; A5_11 is the reference for the Retrofit read projection and ViewModels. A5_10 uses the same `PersonForm`, input mapping, validator, intents, effects, busy state, and navigation. Raw input, including the intermediate trailing space in "Anna ", stays untouched until Save. Save normalizes a copy before validation, updates the form state, and persists that immutable snapshot.

Koin creates one `IImageEdit` session per editor and passes it to `ImageEditDelegate` and both save use cases. Separate editors do not share pending images. `PersonUiState.isSaving` is the only save flag; image processing has its own visible busy flag. Guards reject competing Save/Cancel/image operations and dispose late camera results. Accepted Cancel discards pending files; failed persistence keeps the pending image for retry or Cancel and leaves the original image intact.

Create and Update persist the person first and then commit the local image session. The selected local file remains available after success; it is **not** a temporary upload file. Delete accepts only an ID, reloads the current entity, deletes its server record, and then cleans up its current local image. HTTP 404 on `findById()` remains `Result.success(null)`.

| Concern | A5_01 | A5_10 | A5_11 |
| --- | --- | --- | --- |
| Person data | Room/DAO | Retrofit JSON | Retrofit JSON |
| List projection | Room query projection | Repository snapshot projection | Repository snapshot projection |
| Image persistence | Local app files | Local app files | Server image endpoints |
| Save image handling | Local commit | Local commit | Upload and temporary-file cleanup |
| Form, list state, retry, effects | Common architecture | Common architecture | Common architecture |

Tests also cover normalization and double-name prefixes, projection without repeated GETs, unsuccessful writes without snapshot changes, current-image deletion by ID, immutable save input, concurrent operations, cancellation, retry without overlapping collectors, Koin session isolation, and localized errors with one log entry. Unit and instrumented UI tests use controlled dependencies and require no live PeopleApi.

## Suggested learning path

1. Compare `IPersonDao` in A5_01 with `IPersonWebservice` here. Match each repository operation to an HTTP method and endpoint.
2. Follow one `Person` through `toPersonDto()`, the JSON request, the response, and `toPerson()`.
3. Change a person's name and trace the server response into the repository's `MutableStateFlow` and the visible list.
4. Select an image and identify which component owns the file and what the server actually stores. Explain why the resulting path works only in the client's storage context.
5. Disconnect the API and inspect how `NetworkExceptionMapper` and the UI handle the failure without replacing coroutine cancellation.
