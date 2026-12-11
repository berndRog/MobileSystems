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

AppNavigation remembers the shared SnackbarHostState and SnackbarController, whose coroutine scope lives above NavDisplay. The EntryProvider defined in AppNavigation passes the shared state to both adapters. Each adapter owns its screen Scaffold with TopAppBar, SnackbarHost and, for People, the FAB slot. The controller queues messages; the active adapter renders them. Screens remain stateless and know neither navigation nor snackbar management.

The provider reads the current back-stack end inside each composable entry and compares the complete key value, including personId and entryId, through NavigationState.isActive. This remains reactive even when the provider is retained and several entries coexist during a transition. Different editor keys are distinguished; restored equal keys identify the same Navigation 3 content. Only the active entry composes a SnackbarHost. Predictive Back keeps the current owner until a committed pop; cancellation leaves that owner unchanged.

Material 3's SnackbarHost restarts the full timeout of the current message when a new host enters composition. Host changes can therefore extend its display duration. This is accepted here: the shared state preserves the message, its action continuation and queued messages. No custom countdown or queue is added.

PeopleAdapter delegates FAB/Snackbar clearance to Scaffold. PersonAdapter applies imePadding to its entire Scaffold; its snackbar and scrollable form remain above the keyboard. Both use standard TopAppBar insets, apply innerPadding once and consume it. AppNavigation contains no Scaffold, FAB sizes, IME arithmetic or manual snackbar padding. A Scaffold is a layout container, not an architectural boundary. This UI structure matches A5_01; Retrofit, snapshot updates and server-image handling remain independent.

```text
AppNavigation: NavigationState + Navigator + shared Snackbar state/controller
└─ AppNavDisplay → NavDisplay + entry decorators
   ├─ PeopleAdapter: Scaffold → TopAppBar, active SnackbarHost, FAB, content
   └─ PersonAdapter: Scaffold + IME → TopAppBar, active SnackbarHost, content/overlay
```

## Common single-back-stack standard

A5_10 follows the single-back-stack reference in A5_01. **Navigation technique is source-identical; application navigation follows the same architecture.** REST persistence is not replaced by Room.

```text
ui/navigation/
├── NavigationState.kt
├── Navigator.kt
├── NavigationKeys.kt
├── BackStackOperations.kt
├── NavigationAnimations.kt
├── PopReason.kt
└── comp/
    ├── AppNavigation.kt
    └── AppNavDisplay.kt
```

| Group | Files and responsibility |
| --- | --- |
| Application navigation | NavigationKeys defines PeopleKey and PersonKey; AppNavigation maps entries to feature ViewModels/adapters and connects callbacks and Snackbar processing |
| Navigation technique | NavigationState, Navigator, AppNavDisplay, BackStackOperations, NavigationAnimations and PopReason are copied unchanged from A5_01 |

The six technical files include identical imports, comments and didactic blocks. Application keys and wiring remain application-owned even when their structure resembles A5_01. The old AppNavigationState, TopLevelKey and unused AppBottomNavigation are removed. A5_10 has no tab selection, owner parameter, one-element stack map, RememberNavKey, NavigationEntries or separate AppNavEntryProvider file.

AppNavigation creates rememberNavigationState() and its remembered Navigator internally, without public test-state parameters. NavigationState owns one rememberNavBackStack(PeopleKey), a transient PopReason and a stable, unmodifiable live public stack view. Snapshot reads remain reactive through this view. There is no selected-destination state or numeric index to restore.

PersonKey contains only personId for feature lookup and entryId for a specific visit. Create and repeated edit requests get fresh visit identities; serialized equal keys still identify the same restored visit. No response DTO, server image, form state or ViewModel is stored in a key. Removing the artificial top-level interface leaves the concrete root class and detail serialization unchanged.

Navigator validates the originating key against the current stack end when a callback runs. Covered or removed entries, older visits and duplicate requests from a no-longer-active entry are rejected. Only an accepted pop changes PopReason. System Back delegates to navigateBack with CANCEL; at the sole root it returns false without changing the stack or reason. BackStackOperations retains root protection and the existing logging tag. There is no navigation-induced REST operation or image-session action.

AppNavDisplay receives the read-only back stack, provider and explicit Back callback. NavDisplay internally creates decorated entries using the permanent SaveableStateHolder and ViewModelStore decorators. No entry-list concatenation is needed. Transition duration still comes from AppTiming. At the single root the internal handler may be disabled and Android handles normal Activity Back; a false callback result also permits Activity exit.

PeopleViewModel remains above destination entries, retaining its read-model observation and shared snapshot through editor visits. PersonViewModel is resolved inside each decorated entry with parametersOf(key.personId). Covered visits retain their stores; popped visits release them after display disposal. Reopening the same person uses a fresh ViewModel. Koin, PersonSnapshotStore, read model, repository and use cases are unchanged.

The existing feature controls closing. Toolbar Back requests Save for a usable form or Cancel after load failure. Editor System Back still sends PersonIntent.Cancel through NavigationBackHandler, including discard and busy guards. Successful Save completes the REST/server-image/session work before its closing effect; failed Save stays in the editor. Cancelling Predictive Back does not request completed closing.

The adapters and screens retain their local Scaffolds, FAB, IME handling, Insets, padding, overlays, picker handlers and tags. Shared Snackbar state and controller scope remain above destinations. Activity is read reactively in entry content; only the active entry composes a host, including overlapping transitions. Current messages, queue and original action callbacks survive navigation. Host changes restart the accepted timeout. Deletion remains confirmation before removal; only the action sends ConfirmRemove.

NavigationStateTest, NavigatorTest and BackStackOperationsTest follow the technical reference unchanged. NavigationRestorationTest uses StateRestorationTester with the production factory and full visit history; it is not a complete Process Death test. AppNavDisplayTest verifies actual decorator/store lifetime, hidden entry state, scrolling, pop cleanup and fresh visits. The old combined-state tests are replaced by state/operation tests; obsolete tab/index/icon expectations disappear with the removed abstraction. NavigationKeysTest retains root serialization and independent/restored visit checks. Existing feature tests remain unchanged.

AppNavigationTest retains its existing assertions and isolated A5_10 data ports. Its technical provider harness uses production state, Navigator and AppNavDisplay without injecting state into AppNavigation. Additional cases check old closing effects and a failed Save followed by successful retry in the same editor. No Room fake or live API dependency is added.

The learning path is Keys → NavigationState → Navigator → AppNavigation → AppNavDisplay, followed by saveable state and entry lifetime. Multiple-stack projects add top-level selection, owner checks, independently retained histories, entry composition and bottom navigation only when required. Shared extraction remains future work: the technical files still depend on this application's PeopleKey, AppTiming and Koin wiring. No root/timing abstraction is introduced here.

Navigation code uses three-space indentation, multiline declarations from two parameters, trailing commas, helpful named arguments, English explanatory comments and German didactic blocks.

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
