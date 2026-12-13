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

A5_10 uses Retrofit with the existing PeopleImagesAPI contract. PersonDto maps directly to PersonListItem for lists; details and writes still use Person and PersonForm. Repository and read model retain no feature inventory. The server remains authoritative. The immutable PeopleUiState in the ViewModel is reactive; HTTP reads are one-shot operations.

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

IPersonReadModel.selectListItems() is a suspending one-shot read: exactly one GET per call, direct DTO projection and network error classification through resultOf. A simple case-insensitive last-name/first-name sort of each response preserves the previous display order without retaining data. Retrofit suspend calls need no extra IO dispatcher.

Koin connects stateless repositories and read models to the webservice and NetworkExceptionMapper. Each editor receives an isolated image session shared with its delegate and save use cases. HTTP(S) URLs are not deleted as local files. Temporary upload files, commit, discard and cleanup are unchanged.

Create compensation remains best effort: the existing rollback runs in NonCancellable, but a failed DELETE can still leave server resources. Update has no atomic rollback across JSON and image requests. Person fields may already have changed on the server when a later request fails. Further seed, image and compensation analysis belongs to AP 6f.2c.

`findById()` translates HTTP 404 into successful absence. Other network failures retain their technical cause and HTTP status through `NetworkExceptionMapper`; `userMessageOr` resolves user text through Shared resources. Persistent load errors stay in UiState and are logged there. Transient errors use EffectDispatcher. Cancellation is propagated instead of displayed.

System Back requests Cancel; the toolbar arrow requests Save when the form is available. Navigation follows the closing effect after processing. Only the delete-confirmation action sends ConfirmRemove; dismissal does not delete a person. State collection and effect handling have separate lifecycles.

AppNavigation remembers the shared SnackbarHostState and SnackbarController, whose coroutine scope lives above NavDisplay. The EntryProvider defined in AppNavigation passes the shared state to both adapters. Each adapter owns its screen Scaffold with TopAppBar, SnackbarHost and, for People, the FAB slot. The controller queues messages; the active adapter renders them. Screens remain stateless and know neither navigation nor snackbar management.

The provider reads the current back-stack end inside each composable entry and compares the complete key value, including personId and entryId, through SingleNavigationState.isActive. This remains reactive even when the provider is retained and several entries coexist during a transition. Different editor keys are distinguished; restored equal keys identify the same Navigation 3 content. Only the active entry composes a SnackbarHost. Predictive Back keeps the current owner until a committed pop; cancellation leaves that owner unchanged.

Material 3's SnackbarHost restarts the full timeout of the current message when a new host enters composition. Host changes can therefore extend its display duration. This is accepted here: the shared state preserves the message, its action continuation and queued messages. No custom countdown or queue is added.

PeopleAdapter delegates FAB/Snackbar clearance to Scaffold. PersonAdapter applies imePadding to its entire Scaffold; its snackbar and scrollable form remain above the keyboard. Both use standard TopAppBar insets, apply innerPadding once and consume it. AppNavigation contains no Scaffold, FAB sizes, IME arithmetic or manual snackbar padding. A Scaffold is a layout container, not an architectural boundary. This UI structure matches A5_01; Retrofit, explicit reads and server-image handling remain independent.

```text
AppNavigation: SingleNavigationState + SingleNavigator + shared Snackbar state/controller
└─ SingleNavDisplay → NavDisplay + entry decorators
   ├─ PeopleAdapter: Scaffold → TopAppBar, active SnackbarHost, FAB, content
   └─ PersonAdapter: Scaffold + IME → TopAppBar, active SnackbarHost, content/overlay
```

## Shared single-backstack navigation – AP 7b.2

Only these application-specific files remain:

```text
ui/navigation/
├── NavigationKeys.kt
└── comp/
    └── AppNavigation.kt
```

Shared owns BackStackOperations, NavigationAnimations and PopReason, plus a separate single-backstack variant:

```text
shared/ui/navigation/single/
├── SingleNavigationState.kt
├── SingleNavigator.kt
└── SingleNavDisplay.kt
```

AppNavigation passes PeopleKey to rememberSingleNavigationState and explicitly passes the AppTiming animation duration to SingleNavDisplay. Technical navigation knows no concrete app keys, Koin, Room, Retrofit or feature ViewModels. There are no local technical copies or compatibility wrappers.

SingleNavigationState exposes a stable, read-only, reactive backstack view. Mutation and the PopReason setter remain Shared-internal. SingleNavigator checks the complete current visit key when each callback executes. Covered, removed and obsolete visits cannot push or close entries. Rejected pops preserve PopReason. System Back at the root returns false; existing Activity exit behavior is preserved.

SingleNavDisplay keeps SaveableStateHolder and ViewModelStore decorators at a permanent composition location. Covered entries retain form state, scroll state and ViewModelStores. A completed pop releases its store; another visit to the same entity has a new entryId and a fresh ViewModel. Save/Cancel transitions and Predictive Back remain unchanged.

The list ViewModel stays above entries; each detail ViewModel belongs to its decorated entry. Feature closing and busy guards remain in features. AppNavigation owns the shared SnackbarHostState and long-lived controller; adapters own local scaffolds, FAB and IME handling. Only the active visit composes a SnackbarHost.

Technical tests are centralized in Shared: SingleNavigationStateTest, SingleNavigatorTest, SingleNavDisplayTest, SingleNavigationRestorationTest and BackStackOperationsTest. The application additionally keeps NavigationRestorationTest with actual PeopleKey/PersonKey values, verifying the public Shared factory, complete visit history and guards across the module boundary. This is saveable-state restoration, not complete process-death coverage. AppNavigationTest and feature effect, save/cancel, Snackbar, geometry and gesture checks remain application-specific.

[Implementation, current module checks and measured balance](../TeachingMaterials/03_Navigation3/SharedNavigationValidation7b2.md).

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

## Explicit activation, retry and deletion

PeopleAdapter sends Read when its destination becomes active and CancelRead when it leaves. DisposableEffect is keyed by ViewModel and isActiveDestination: ordinary recomposition does not trigger another GET. Covered entries and cancelled predictive-back previews do not activate the list. There is no competing initial read in the ViewModel. Save and Cancel return through the existing closing effects; reactivation then reads the list.

Read and RetryLoad share one implementation. A replacement job cancels the previous read; ensureActive rejects late results. Only the current job resets isLoading, including cancellation before execution. Read errors stay in loadFailure and retain the previous listItems without an additional error snackbar. The existing error view and retry action are preserved.

Only the confirmation snackbar action sends ConfirmRemove. A successful deletion starts a separate read; failure of this GET is a read error, not a delete failure. Retry then repeats only the GET.

## Tests and teaching materials

Read model tests cover request counts, direct projection, ordering, empty responses, repeated reads, network/HTTP errors and cancellation. ViewModel tests use gates for concurrency, late responses and cancellation. Adapter/navigation tests count reads across Save, Cancel, recomposition and predictive back. Image, closing, snackbar, geometry and technical navigation tests are preserved. Current execution evidence is in the [validation report](../TeachingMaterials/05_Retrofit/Validation.md).

[Teaching materials](../TeachingMaterials/README.md) preserve full code examples, Mermaid diagrams, German explanations, slide text, references and the [Room comparison](../TeachingMaterials/11_ArchitectureComparison/RoomVsRetrofit.md). The persistence layer does not have to be reactive; the UI reacts to its UiState.

## No artificial REST delays

List reads, detail reads, Save and Delete start without delayRead or delayWrite. AppTiming contains only the unchanged animation duration; PeopleViewModel and PersonViewModel have no timing dependency. Tests coordinate in-flight requests through controlled gates. [AGENTS.md](../AGENTS.md) defines the shared architecture and maintenance rules.

Navigation acceptance AP 7b.4: 13 technical Shared files and two local integration files per reference application. Technical tests are centralized; actual app-key restoration, feature paths and layout/gesture checks stay local. Current results and remaining findings: [AP 7b.4](../TeachingMaterials/03_Navigation3/SharedNavigationValidation7b4.md).
