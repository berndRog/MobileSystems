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

The provider reads the current back-stack end inside each composable entry and compares the complete key value, including personId and entryId, through NavigationState.isActive. This remains reactive even when the provider is retained and several entries coexist during a transition. Different editor keys are distinguished; restored equal keys identify the same Navigation 3 content. Only the active entry composes a SnackbarHost. Predictive Back keeps the current owner until a committed pop; cancellation leaves that owner unchanged.

Material 3's SnackbarHost restarts the full timeout of the current message when a new host enters composition. Host changes can therefore extend its display duration. This is accepted here: the shared state preserves the message, its action continuation and queued messages. No custom countdown or queue is added.

PeopleAdapter delegates FAB/Snackbar clearance to Scaffold. PersonAdapter applies imePadding to its entire Scaffold; its snackbar and scrollable form remain above the keyboard. Both use standard TopAppBar insets, apply innerPadding once and consume it. AppNavigation contains no Scaffold, FAB sizes, IME arithmetic or manual snackbar padding. A Scaffold is a layout container, not an architectural boundary. This UI structure matches A5_01; Retrofit, explicit reads and server-image handling remain independent.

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
└── comp/
    ├── AppNavigation.kt
    └── AppNavDisplay.kt
```

| Group | Files and responsibility |
| --- | --- |
| Application navigation | NavigationKeys defines PeopleKey and PersonKey; AppNavigation maps entries to feature ViewModels/adapters and connects callbacks and Snackbar processing |
| Navigation technique | NavigationState, Navigator, AppNavDisplay and the transitional BackStackOperations match A5_01; NavigationAnimations and PopReason are supplied by Shared |

The local variant components remain identical to A5_01. Two common types now come from Shared, while BackStackOperations remains local until AP 7b.2. Application keys and wiring remain application-owned even when their structure resembles A5_01. The old AppNavigationState, TopLevelKey and unused AppBottomNavigation are removed. A5_10 has no tab selection, owner parameter, one-element stack map, RememberNavKey, NavigationEntries or separate AppNavEntryProvider file.

AppNavigation creates rememberNavigationState() and its remembered Navigator internally, without public test-state parameters. NavigationState owns one rememberNavBackStack(PeopleKey), a transient PopReason and a stable, unmodifiable live public stack view. Snapshot reads remain reactive through this view. There is no selected-destination state or numeric index to restore.

PersonKey contains only personId for feature lookup and entryId for a specific visit. Create and repeated edit requests get fresh visit identities; serialized equal keys still identify the same restored visit. No response DTO, server image, form state or ViewModel is stored in a key. Removing the artificial top-level interface leaves the concrete root class and detail serialization unchanged.

Navigator validates the originating key against the current stack end when a callback runs. Covered or removed entries, older visits and duplicate requests from a no-longer-active entry are rejected. Only an accepted pop changes PopReason. System Back delegates to navigateBack with CANCEL; at the sole root it returns false without changing the stack or reason. BackStackOperations retains root protection and the existing logging tag. There is no navigation-induced REST operation or image-session action.

AppNavDisplay receives the read-only back stack, provider and explicit Back callback. NavDisplay internally creates decorated entries using the permanent SaveableStateHolder and ViewModelStore decorators. No entry-list concatenation is needed. Transition duration still comes from AppTiming. At the single root the internal handler may be disabled and Android handles normal Activity Back; a false callback result also permits Activity exit.

Koin connects stateless repositories and read models to the webservice and NetworkExceptionMapper. Each editor receives an isolated image session shared with its delegate and save use cases. HTTP(S) URLs are not deleted as local files. Temporary upload files, commit, discard and cleanup are unchanged.

The existing feature controls closing. Toolbar Back requests Save for a usable form or Cancel after load failure. Editor System Back still sends PersonIntent.Cancel through NavigationBackHandler, including discard and busy guards. Successful Save completes the REST/server-image/session work before its closing effect; failed Save stays in the editor. Cancelling Predictive Back does not request completed closing.

The adapters and screens retain their local Scaffolds, FAB, IME handling, Insets, padding, overlays, picker handlers and tags. Shared Snackbar state and controller scope remain above destinations. Activity is read reactively in entry content; only the active entry composes a host, including overlapping transitions. Current messages, queue and original action callbacks survive navigation. Host changes restart the accepted timeout. Deletion remains confirmation before removal; only the action sends ConfirmRemove.

NavigationStateTest, NavigatorTest and BackStackOperationsTest follow the technical reference unchanged. NavigationRestorationTest uses StateRestorationTester with the production factory and full visit history; it is not a complete Process Death test. AppNavDisplayTest verifies actual decorator/store lifetime, hidden entry state, scrolling, pop cleanup and fresh visits. The old combined-state tests are replaced by state/operation tests; obsolete tab/index/icon expectations disappear with the removed abstraction. NavigationKeysTest retains root serialization and independent/restored visit checks. Existing feature tests remain unchanged.

AppNavigationTest retains its existing assertions and isolated A5_10 data ports. Its technical provider harness uses production state, Navigator and AppNavDisplay without injecting state into AppNavigation. Additional cases check old closing effects and a failed Save followed by successful retry in the same editor. No Room fake or live API dependency is added.

The learning path is Keys → NavigationState → Navigator → AppNavigation → AppNavDisplay, followed by saveable state and entry lifetime. Multiple-stack projects add top-level selection, owner checks, independently retained histories, entry composition and bottom navigation only when required. Shared extraction has started with the common helpers. The remaining variant components still depend on this application's PeopleKey, AppTiming and Koin wiring until AP 7b.2. No root/timing abstraction is introduced here.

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

## Explicit activation, retry and deletion

PeopleAdapter sends Read when its destination becomes active and CancelRead when it leaves. DisposableEffect is keyed by ViewModel and isActiveDestination: ordinary recomposition does not trigger another GET. Covered entries and cancelled predictive-back previews do not activate the list. There is no competing initial read in the ViewModel. Save and Cancel return through the existing closing effects; reactivation then reads the list.

Read and RetryLoad share one implementation. A replacement job cancels the previous read; ensureActive rejects late results. Only the current job resets isLoading, including cancellation before execution. Read errors stay in loadFailure and retain the previous listItems without an additional error snackbar. The existing error view and retry action are preserved.

Only the confirmation snackbar action sends ConfirmRemove. A successful deletion starts a separate read; failure of this GET is a read error, not a delete failure. Retry then repeats only the GET.

## Tests and teaching materials

Read model tests cover request counts, direct projection, ordering, empty responses, repeated reads, network/HTTP errors and cancellation. ViewModel tests use gates for concurrency, late responses and cancellation. Adapter/navigation tests count reads across Save, Cancel, recomposition and predictive back. Image, closing, snackbar, geometry and technical navigation tests are preserved. Current execution evidence is in the [validation report](../TeachingMaterials/05_Retrofit/Validation.md).

[Teaching materials](../TeachingMaterials/README.md) preserve full code examples, Mermaid diagrams, German explanations, slide text, references and the [Room comparison](../TeachingMaterials/11_ArchitectureComparison/RoomVsRetrofit.md). The persistence layer does not have to be reactive; the UI reacts to its UiState.

## No artificial REST delays

List reads, detail reads, Save and Delete start without delayRead or delayWrite. AppTiming contains only the unchanged animation duration; PeopleViewModel and PersonViewModel have no timing dependency. Tests coordinate in-flight requests through controlled gates. [AGENTS.md](../AGENTS.md) defines the shared architecture and maintenance rules.

## Shared navigation components – AP 7b.1

NavigationAnimations and PopReason now exist only under Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/. Enter, SAVE, CANCEL and predictive transitions are unchanged; each application still supplies its existing animation duration.

BackStackOperations is also present as an internal Shared helper. Its unchanged local copy and tests remain until AP 7b.2 (single) or AP 7b.3 (multiple), because local navigators cannot call Shared-internal functions. The local tree above therefore contains two fewer files. State, Navigator and Display have not yet moved; AppTiming injection and concrete keys remain local.

Feature closing, navigation effects, ViewModel/decorator lifetime, Snackbar, Scaffold and persistence remain unchanged. Central helper tests use only technical serializable keys. Execution evidence and temporary copies: [AP 7b.1 validation](../TeachingMaterials/03_Navigation3/SharedNavigationValidation7b1.md).
