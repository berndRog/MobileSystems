# A5_10_PeopleRetrofit

English | [Deutsch](readme510_ger.md)

## Purpose and prerequisites

**A5_10 continues [A5_01_PeopleRoom3](../A5_01_PeopleRoom3/readme501.md) with a Web API and server-managed images.** The UI, use cases, and `IPersonRepository` contract remain familiar. Person data is transferred as JSON; dedicated `PeopleImagesApi` endpoints upload and delete images. The server stores each image and returns its URL.

Students should understand repositories and dependency injection from A5_01, Kotlin coroutines/Flow, HTTP and JSON basics, and A5_01's local image-editing workflow.

## Learning objectives

After studying the module, students should be able to:

- Explain why a device-local path cannot serve as a durable image resource for other clients.
- Keep person JSON requests separate from multipart image uploads and image deletion.
- Distinguish a temporary local image path from a server-owned HTTP(S) image URL.
- Trace the create, update, and delete flows across client files and server resources.
- Explain rollback after a failed second request and why local files are cleaned up only after success.
- Test image behavior through the repository and use cases without a live server.

## Person data and observable state

In A5_10, `IPersonWebservice` uses Retrofit for GET, POST, PUT, and DELETE on `peopleapi/v1/people`. `PersonDto` maps the JSON contract to the domain `Person`. The UI uses `IPersonRepository` for individual reads and writes and `IPersonReadModel` for list projections. Unlike Room, HTTP GET returns one snapshot. `PersonReadModel` loads it into the shared in-memory `PersonSnapshotStore`; successful repository operations update that same store. It is not offline persistence.

Koin supplies the project-specific `IPersonWebservice` and repository while `Shared` supplies Retrofit, OkHttp, JSON conversion, and `NetworkExceptionMapper`. Network errors are mapped to domain-facing results; coroutine cancellation propagates.

The separate C# project `PeopleImages` exposes the `PeopleImagesApi` OpenAPI v1 contract:

| Method and path | Purpose | Success status |
| --- | --- | --- |
| `GET /peopleapi/v1/people` | Return all people | `200` |
| `GET /peopleapi/v1/people/count` | Return the number of people | `200` |
| `GET /peopleapi/v1/people/{id}` | Return one person by UUID | `200` |
| `POST /peopleapi/v1/people` | Create a person from JSON | `201` |
| `PUT /peopleapi/v1/people/{id}` | Update editable fields using JSON | `200` |
| `DELETE /peopleapi/v1/people/{id}` | Delete one person | `204` |
| `POST /peopleapi/v1/people/{id}/image` | Upload or replace one image as multipart `file` | `200` |
| `DELETE /peopleapi/v1/people/{id}/image` | Remove the person's image | `200` |
| `GET /peopleapi/v1/images/{fileName}` | Download stored image bytes | `200` |

The route ID is a UUID. JSON `PersonDto` requires nonempty `firstName` and `lastName`; `email`, `phone`, and `imageUrl` can be null. JSON create ignores a supplied `imageUrl`, while JSON update preserves the current server image URL. Upload can fail with `400` for an empty, oversized, or unsupported file; requests for missing people or images return `404`. Other validation or create conflicts can return `400` or `409`, with `ProblemDetails` in the error response.

## Image lifecycle in A5_10

The person and image are separate server resources. `IPersonWebservice` adds `POST peopleapi/v1/people/{id}/image` with a multipart `file` part and `DELETE peopleapi/v1/people/{id}/image`. Both image operations return an updated `PersonDto`. The server controls `imageUrl`; create and update JSON requests do not set it directly. Mapping places the returned URL in `Person.imagePath`, so the same domain property can temporarily hold a local path before upload and a server URL afterward.

The image download route is not declared in `IPersonWebservice`: the app displays the returned URL through its image loader. That URL must be reachable from the Android device, not only from the computer running the API.

| Operation | Sequence |
| --- | --- |
| Create with an image | Create the person with JSON, then upload the selected local file. If upload fails, the repository tries to delete the newly created person. The local file remains available for retry. |
| Update with a new local image | Update person fields with JSON, then upload the replacement file. Delete the local temporary file only after the complete operation succeeds. |
| Update with an existing server URL | Update person fields; keep the current server image without uploading the URL as a file. |
| Update without an image | Update person fields, then call the image-delete endpoint. |
| Delete a person | Delete the person on the server; the server owns its stored image. Only an exceptional local temporary file is cleaned up on Android. |

`ImageRequestPart` verifies that a local file exists, chooses a media type, and builds the multipart part. It rejects HTTP(S) URLs. `PersonUcCreate` and `PersonUcUpdate` remove a temporary picker file after success; an error preserves it for retry. These steps span independent HTTP operations, so a failed update may require another attempt rather than an atomic transaction.

`SeedApi` first checks `countAll()`. If the API is empty, it creates example people as JSON and uploads their generated images separately. After all requests succeed, it removes the local seed files. On failure, it tries to remove people created during that seed run.

## Collections, sessions and partial failures

Each new collection of `observeListItems()` performs one initial list GET in `PersonReadModel`. The read model replaces the shared store snapshot, observes its StateFlow and maps it into `PersonListItem` values on its injected dispatcher. Successful repository operations publish their server result through the same store without another list GET. There is no polling or server push. Retry waits for the old collector before subscribing again.

Koin supplies one shared `PersonSnapshotStore` to the repository and read model. Each editor receives one image session shared with its delegate and both save use cases. A5_10 wraps session storage so HTTP(S) URLs are never deleted as local files. Imported files are local transport state; after successful server operations the use case attempts cleanup and commits the session. Ordinary cleanup failures are logged; cancellation propagates.

Create compensation is best effort: rollback uses the current coroutine, so cancellation or a failing DELETE can leave the newly created person on the server. Seed rollback has the same cancellation limit and does not explicitly inspect unsuccessful DELETE statuses. A nonempty count then prevents another automatic seed. Update has no compensating rollback: JSON fields may already be saved when upload or image deletion fails. The in-memory snapshot changes only after the full operation succeeds; it may therefore differ from partially changed server state. These requests do not form an atomic transaction.

`findById()` translates HTTP 404 into successful absence. Other network failures retain their technical cause and HTTP status through `NetworkExceptionMapper`; `userMessageOr` resolves user text through Shared resources. Persistent load errors stay in UiState and are logged there. Transient errors use EffectDispatcher. Cancellation is propagated instead of displayed.

System Back requests Cancel; the toolbar arrow requests Save when the form is available. Navigation follows the closing effect after processing. Only the delete-confirmation action sends ConfirmRemove; dismissal does not delete a person. State collection and effect handling have separate lifecycles.

AppNavigation remembers the shared SnackbarHostState and SnackbarController, whose coroutine scope lives above NavDisplay. AppNavEntryProvider passes the shared state to both adapters. Each adapter owns its screen Scaffold with TopAppBar, SnackbarHost and, for People, the FAB slot. The controller queues messages; the active adapter renders them. Screens remain stateless and know neither navigation nor snackbar management.

The provider reads the current back-stack end inside each composable entry and compares the complete key value, including personId. This remains reactive even when the provider is retained and several entries coexist during a transition. Different editor keys are distinguished; restored equal keys identify the same Navigation 3 content. Only the active entry composes a SnackbarHost. Predictive Back keeps the current owner until a committed pop; cancellation leaves that owner unchanged.

Material 3's SnackbarHost restarts the full timeout of the current message when a new host enters composition. Host changes can therefore extend its display duration. This is accepted here: the shared state preserves the message, its action continuation and queued messages. No custom countdown or queue is added.

PeopleAdapter delegates FAB/Snackbar clearance to Scaffold. PersonAdapter applies imePadding to its entire Scaffold; its snackbar and scrollable form remain above the keyboard. Both use standard TopAppBar insets, apply innerPadding once and consume it. AppNavigation contains no Scaffold, FAB sizes, IME arithmetic or manual snackbar padding. A Scaffold is a layout container, not an architectural boundary. This UI structure matches A5_01; Retrofit, snapshot updates and server-image handling remain independent.

```text
AppNavigation: shared state + controller/scope + back stack
└─ NavDisplay
   ├─ PeopleAdapter: Scaffold → TopAppBar, active SnackbarHost, FAB, content
   └─ PersonAdapter: Scaffold + IME → TopAppBar, active SnackbarHost, content/overlay
```

## Common navigation standard

AppNavigation() creates its back stack internally and injects AppTiming. NavigationKeys assigns a serialized entryId to every editor visit, independently of personId. Equal restored keys remain valid; a new visit cannot be closed by a stale callback from an older visit. Existing saved keys without an entryId receive one on decoding; restoring old draft state across this key-schema update is not guaranteed.

AppNavEntryProvider receives List<NavKey> as a live read-only view. It reads activity inside entry composition and sends onNavigateTo(from, destination) / onNavigateBack(from, reason). Only AppNavigation validates the originating key and calls BackStackOperations.add/remove, including root protection and logging. Entries are explicitly decorated once with SaveableState and ViewModelStore decorators, matching the multi-stack examples. No public stack/state injection or separate navigator is used.

PopReason uses SAVE and CANCEL. Successful editor closing requests SAVE only after persistence and image-session processing; accepted Cancel requests CANCEL. Failed or blocked operations do not pop. A cancelled predictive gesture changes neither stack nor reason. Root protection does not intercept Android's default Back at the application root; the UI test checks Activity exit separately.

The shared SnackbarHostState and controller scope remain above NavDisplay; only the active adapter renders a host. Queued operations and original action callbacks survive navigation. Material 3 restarts the full timeout at host changes; that extension is accepted without a custom queue or timer.

## Run and inspect

Start the separate C# project `PeopleImages` on the computer, listening on **`0.0.0.0:5081`**. `0.0.0.0` is the server's bind address, not an Android client URL. On the computer, check the API with `curl http://127.0.0.1:5081/peopleapi/v1/people/count`.

### Android Virtual Device (AVD)

Forward the emulator's port to the computer with ADB:

```bash
adb reverse tcp:5081 tcp:5081
```

Keep `Globals.baseUrl` at `http://127.0.0.1:5081/`. Through `adb reverse`, this address reaches the API on the computer. Reapply the forwarding rule after reconnecting or restarting the emulator if necessary.

### Physical test phone on the same Wi-Fi network

Find the computer's **LAN IP address** on that Wi-Fi network, for example `192.168.1.25`. Change `Globals.baseUrl` to `http://192.168.1.25:5081/`, then rebuild and reinstall the app. The phone's `127.0.0.1` refers to the phone itself. No `adb reverse` rule is needed for this Wi-Fi route. Allow incoming TCP port 5081 through the computer's firewall and ensure the Wi-Fi network does not isolate devices. Replace the example IP with the actual address.

Check the returned `imageUrl` as well: if it contains a host name or address that the phone cannot reach, the person data may load while the image does not. The image URL must point to the API using an address reachable from the phone, such as the computer's LAN IP. The app's manifest permits the HTTP traffic used by this teaching setup. Open this directory as an independent Android Studio project, or run its wrapper here:

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest # connected device or emulator required
```

`PersonRepositoryImageTest` uses a fake web service to cover create/upload, rollback, reuse of server URLs, replacement upload, and image deletion. Other local tests cover mapping, use cases, ViewModel behavior, navigation, and successful and failed repository deletion. They do not need a running API. Instrumented tests cover swipe actions, controlled gallery imports, Save/Cancel and overlay guards, snackbar positioning, queued messages across host changes, action callbacks, editor identity, timeout restart and predictive back completion/cancellation. These UI tests use isolated data ports and do not require a live API. To investigate a network failure, check that the service is running and that AVD forwarding or the computer's LAN IP configured in the app matches the selected setup.

## Effect handling

Both ViewModels use Shared's EffectDispatcher as in A3_02 and A4_01. launchShowError, launchShowMessage, and launchEmit start delivery from intents; showError, showMessage, and emit stay in running operations. Save confirmation and navigation are sent sequentially. Load failures remain in UiState; delete confirmation retains its text, action label, and ID. The image session, guards, UNDISPATCHED starts, and try/catch/finally remain intact. Camera cleanup failures already logged by Shared are forwarded without a Throwable. PersonForm, PersonListItem, and UI flows match the Room/Retrofit reference; persistence remains project-specific.

## Suggested learning path

1. Compare A5_01's `IPersonDao` with `IPersonWebservice`. Identify the person JSON endpoints and the separate image upload and deletion endpoints.
2. Follow a selected local file through `ImageRequestPart`, multipart upload, the returned `PersonDto.imageUrl`, and the UI image.
3. Trace create with a failed upload and explain the repository's rollback and retention of the local file.
4. Compare update with a local path, a server URL, and no image. Predict the HTTP requests for each case.
5. Explain which side owns each resource after a successful upload and why deleting a server URL as a local file would be wrong.
