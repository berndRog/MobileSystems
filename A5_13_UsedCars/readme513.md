# A5_13_UsedCars

English | [Deutsch](readme513_ger.md)

## Purpose

A5_13 uses the same UI architecture and domain contracts as [A5_02_UsedCarsRoom3](../A5_02_UsedCarsRoom3/readme502.md).
Room is replaced by Retrofit and the existing UsedCarsApi; persisted person and car images belong to the server.
[A5_11_PeopleImagesRetrofit](../A5_11_PeopleImagesRetrofit/readme511.md) supplies the reference patterns for uploads, temporary-file cleanup and localized network errors.

## Relationships and data source

| Concept | A5_02 (Room) | A5_13 (Retrofit) |
| --- | --- | --- |
| People, cars, test drives | Three entities, DAOs, and one `AppDatabase` | Three serializable DTOs, Retrofit webservices, and repositories |
| Seller → cars (1:N) | `CarDto.personId` foreign key; Room queries and JOINs | `CarDto.personId` in JSON; `GET usedcarsapi/v1/people/{id}/cars` retrieves a seller's cars |
| Person ↔ car via test drive (m:n) | `TDriveDto` association table and JOINs | `TDriveDto` carries `personId` and `carId` in API requests and responses |
| Observation | Room emits database changes | Repositories refresh from HTTP and publish the latest snapshot through `MutableStateFlow` |

The **seller** of a car and the **participant** in a test drive are different roles. A person can sell several cars; a person can also test-drive cars sold by someone else. `TDriveDto` has its own `id`, `start: Instant`, and `isCompleted` fields. Its `start` value is serialized as an ISO-8601 string. Unlike A5_02's nullable Room seller column, A5_13's `CarDto.personId` is a required `String`. Room's foreign keys, unique indexes, and JOINs are no longer implemented in this Android client; API-side data integrity depends on the server.


## Forms and responsibilities

PersonForm, CarForm (in `ui/cars/input_detail/comp`) and TDriveForm hold raw, possibly incomplete input.
Handlers preserve spaces, including the intermediate value `"Anna "`. Save normalizes a copy, places it in UiState,
validates it, and only then converts it to a domain entity. Price stays text until validation; blank means null,
negative values and integer overflow are rejected. Date/time uses `dd.MM.yyyy HH:mm`, the local time zone and Instant.
The REST Instant serializer remains in Data. TDrive requires driver and car IDs; nullable selection belongs only in its form.

Repositories handle JSON, Multipart and image endpoints. Person/Car create and update use cases coordinate persistence,
temporary-file cleanup and the image-session commit. Delete use cases receive an ID and reload the current entity.
The client does not implement cascading deletion or duplicate all server integrity rules.

## Snapshots, refresh and read projections

Each concrete repository retains exactly one in-memory inventory StateFlow. ReadModels store no second inventory.

- PersonReadModel supplies PersonListItem and PersonSelectItem.
- CarReadModel combines car and person snapshots for seller names (LEFT JOIN), supplies CarSelectItem,
  and uses the existing seller endpoint on demand for SellerCarItem.
- TDriveReadModel combines test-drive, person and car snapshots. Required missing references produce a failure.
- combine waits for initial results from all required sources. Compose does not resolve relationships or issue per-row GETs.
- A local Mutex serializes each repository's HTTP calls and snapshot updates. A late GET cannot overwrite a newer write.
  Different repositories can still load independently.
- An attempt counter lets concurrent load callers share the result, including a failure. Further projections reuse a
  successfully loaded snapshot. A new collection after a failed load retries that source; successful sources are retained.
- Explicit `refresh()` can reload a populated snapshot. A failed refresh returns its error without replacing the last list.
  A later successful single-item write therefore preserves unrelated known records.

This intentionally simple repository-specific coordination has a tradeoff: a write can wait for an in-flight GET of the same
repository. It is not an offline cache, and changes made by other clients require a refresh.

## REST contracts

The shared networkModule remains unchanged. All repositories use NetworkExceptionMapper, preserve classified exceptions,
status codes and causes, and propagate CancellationException. HTTP 404 on findById remains Result.success(null).
Serialization failures remain ordinary failures and receive the feature fallback at the UI boundary.

The separate C# `UsedCarsApi` exposes this OpenAPI v1 contract. All routes below start with `/usedcarsapi/v1`:

| Resource path | Methods and results |
| --- | --- |
| `/people` | `GET` all (`200`), `POST` JSON person (`201`) |
| `/people/count` | `GET` count (`200`) |
| `/people/{id}` | `GET` one (`200`), `PUT` JSON update (`200`), `DELETE` (`204`) |
| `/people/{id}/cars` | `GET` cars offered by this seller (`200`) |
| `/people/{id}/test-drive-cars` | `GET` cars linked through test drives (`200`) |
| `/people/{id}/image` | `POST` multipart `file` upload or replacement (`200`), `DELETE` image (`200`) |
| `/cars` | `GET` all (`200`), `POST` JSON car (`201`) |
| `/cars/count` | `GET` count (`200`) |
| `/cars/{id}` | `GET` one (`200`), `PUT` JSON update (`200`), `DELETE` (`204`) |
| `/cars/{id}/images` | `POST` one multipart `file` upload (`200`) |
| `/cars/{id}/images/{fileName}` | `DELETE` one car image (`200`) |
| `/tdrives` | `GET` all (`200`), `POST` JSON test drive (`201`) |
| `/tdrives/count` | `GET` count (`200`) |
| `/tdrives/{id}` | `GET` one (`200`), `PUT` JSON update (`200`), `DELETE` (`204`) |
| `/images/{fileName}` | `GET` stored image bytes (`200`; `404` when absent) |

Route IDs are UUIDs. The API DTOs contain `PersonDto` with one nullable `imageUrl`, `CarDto` with a nullable list of `imageUrls` and a seller `personId`, and `TDriveDto` with participant `personId`, `carId`, `start` as a date-time string, and `isCompleted`. The Android `CarDto` requires `personId` and represents absent image lists as empty. Person JSON create ignores a submitted `imageUrl`; JSON update preserves the existing URL. Images are changed through the separate endpoints. Invalid person-image uploads may return `400`, missing people or images `404`, and conflicting person creation `409`, with `ProblemDetails` where specified by the API.

The server also exposes `/people/{id}/test-drive-cars`; the current Android Retrofit interfaces declare the seller-car route but not this test-drive-car route. The image download route is likewise consumed through returned image URLs rather than an explicit Retrofit method.


## Images and sample data

People have one server image (`PersonDto.imageUrl`); cars can have several (`CarDto.imageUrls`). The domain's `imagePath` or `imagePaths` can temporarily contain local picker/seed paths. After upload, they contain server URLs. JSON create/update and image transfer are separate requests:

- `POST /people/{id}/image` uploads a person's image; `DELETE /people/{id}/image` removes it.
- `POST /cars/{id}/images` uploads a car image; `DELETE /cars/{id}/images/{fileName}` removes one.
- `PersonRepository` and `CarRepository` upload local images after creating the JSON resource. If an upload fails, they attempt to delete the new resource. During car updates, existing remote URLs are retained, removed images are deleted, and new local files are uploaded.

These multi-request operations are not atomic transactions. `SeedApi` runs only when all three API collections are empty. It creates people, then cars, then test drives; uploads their images separately; and removes temporary local files after success. On failure it attempts to delete created test drives, cars, and people in reverse order.

The returned person and car image URLs must be reachable from the Android device. A reachable JSON API alone does not guarantee that images will load if their URLs contain an inaccessible host address.


## Editor sessions, effects and retry

Koin binds each repository port to the same concrete singleton used by its ReadModels. The projection dispatcher is injectable.
Each PersonViewModel or CarViewModel receives one isolated IImageEdit session shared by its ImageEditDelegate and both save use cases.
Person uses REPLACE/1; Car uses APPEND and the existing image limit. The URL-protected app factory is loaded after imageStorageModule.

HTTP(S) references never reach local file deletion. Local upload files are removed only after the complete repository operation
succeeds. Failed persistence keeps them available for retry or Cancel. Camera results arriving while saving or closing are rejected
through the shared delegate. Pickers remain composed while busy/error UI replaces the form.

All six ViewModels expose persistent load failures and retry. Detail failures distinguish NotFound and Failed; selection sources
have independent loading/failure fields and retry intents. Successful data and edited input survive failures of other sources.
Retry waits for the old collector using cancelAndJoin. Valid existing selection IDs do not cause a blanket Save lock.

Persistent errors are localized through Shared/UI userMessageOr and logged once with their original Throwable; they do not emit
an additional error effect. Save/delete/image errors use EffectDispatcher. Success message and navigation remain sequential.
UiState owns isSaving and isEditingImages; closing guards coordinate Save, Cancel and late outcomes.
System Back follows the guarded Cancel path. Existing serialized navigation keys are retained.
A navigation-wide SnackbarHost stays above the bottom bar, keyboard and list FABs.

## Run and test

Start the separate C# `UsedCarsApi` on the computer, listening on **`0.0.0.0:5082`**. `0.0.0.0` is the server's bind address, not an Android client URL. On the computer, check the API with `curl http://127.0.0.1:5082/usedcarsapi/v1/people/count`.

### Android Virtual Device (AVD)

Forward the emulator's port to the computer with ADB:

```bash
adb reverse tcp:5082 tcp:5082
```

Keep `Globals.baseUrl` at `http://127.0.0.1:5082/`. Through `adb reverse`, this address reaches the API on the computer. Reapply the rule after reconnecting or restarting the emulator if necessary.

### Physical test phone on the same Wi-Fi network

Find the computer's **LAN IP address** on that Wi-Fi network, for example `192.168.1.25`. Change `Globals.baseUrl` to `http://192.168.1.25:5082/`, then rebuild and reinstall the app. The phone's `127.0.0.1` refers to the phone itself. No `adb reverse` rule is needed for this Wi-Fi route. Allow incoming TCP port 5082 through the computer's firewall and ensure the Wi-Fi network does not isolate devices. Replace the example IP with the actual address. Returned `imageUrl` and `imageUrls` must also use a host address reachable from the phone.

The app manifest permits HTTP for this example. From this project directory:

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

Local unit tests cover DTO mapping, `Instant` serialization, image handling and deletion state in repositories, test-drive loading and sorting, and selected ViewModel behavior. They use fake webservices where needed and do not require a running API. To use the app, check that the API is running and that AVD forwarding or the computer's LAN IP configured in the app matches the selected setup.


## Regression tests

Unit tests cover forms, raw double-name input, price bounds, time conversion, immutable save snapshots, session isolation,
URLs and upload cleanup, multi-image operations, persistent load failures, independent retries and cancellation.
Repository/read-model tests count requests, hold GETs behind deterministic gates, check preservation after refresh failure,
and verify dependent names after writes. Existing HTTP, image-endpoint, mapping and serializer tests remain.

Instrumented tests cover real resources, local JPEG import and cleanup, list retry, selections, Save/Back coordination,
navigation and Snackbar placement. The effect integration test checks load failures in UiState. Automated tests need no running API.

## Reference findings and deferred WP6 work

A5_02 is unchanged. Its car deletion resource still expects two arguments while its ViewModel passes displayName once.
Its offered-car error path stores a persistent error and emits an additional error effect. Those inconsistencies are corrected
only in A5_13. Its German person-confirmation resource also lacks a space before the verb; that text was not copied.
Closing checks were added to A5_13 detail/selection callbacks where the reference does not consistently check accepted closing.

WP6 remains separate: existing Create rollback, compensation after partially successful updates/uploads, cancellation during
those multi-request operations, ignored rollback responses and Seed rollback remain unchanged. A failed multi-request operation
can leave server data newer than the last published snapshot. Snapshot serialization is not a server transaction.

## Learning path

1. Compare the common forms, projection contracts and ViewModels with A5_02.
2. Follow the single repository snapshot into list and selection projections; count initial and retry requests.
3. Trace JSON, image upload, returned URL, local cleanup and session commit.
4. Compare Room JOIN/constraint behavior with combined REST snapshots and server integrity decisions.
5. Distinguish UI cancellation safety from the deferred compensation guarantees of WP6.
