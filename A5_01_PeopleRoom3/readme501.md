# A5_01_PeopleRoom3

## Purpose and prerequisites

This teaching project persists people in a local Room 3 database. The list and editor illustrate unidirectional data flow, separate display/form models, image editing and typed effects. The persistence implementation belongs to this module; Shared supplies image storage, image-session coordination, effect transport and presentation utilities.

Prerequisites are Kotlin data classes and nullability, basic SQL, coroutines and Flow, Compose state hoisting, and constructor injection with Koin.

## Learning objectives

Students can:

- Define a Room entity and DAO, and explain generated database access through KSP.
- Separate editable input, domain entities, persistent rows and display projections.
- Trace a user action through Intent, ViewModel, UiState and Compose.
- Distinguish persistent load failures from transient message/navigation effects.
- Explain normalization, validation and an immutable Save snapshot.
- Coordinate database persistence with a separately managed image session.
- Trace dependency lifetimes and the session shared by one editor and its use cases.

## Components and model boundaries

| Component | Responsibility |
| --- | --- |
| `MainApplication` | Starts Koin and opens Room asynchronously |
| `di/appModules.kt` | Connects database, DAO, ports, use cases and ViewModels |
| `PersonForm` | Holds editable raw text and the current image selection |
| `PersonValidator` | Returns null for valid input or a localized error string |
| `Person` | Domain entity used by repository operations and use cases |
| `PersonDto` | Room-annotated representation of one table row |
| `PersonListItem` | Read-only values needed by the list |
| `PersonRepository` | Maps domain/DTO values, performs writes and single-person lookup |
| `PersonReadModel` | Projects observed rows directly to list items |
| `PersonViewModel` | Coordinates the form, Save/Cancel and image actions |
| `PeopleViewModel` | Observes list items, retries loads and requests confirmed deletion |
| Adapters and screens | Connect feature state/actions to rendering and host callbacks |
| `AppNavigation` | Connects navigation state, operations, ViewModels and shared Snackbar state/controller |

These models are explicit boundaries, not interchangeable copies. `PersonInputMapping.kt` maps form/domain values; `data/mapping/mappings.kt` maps DTO, domain and projection values. Mapping itself does not establish validity.

## Room schema and operation contracts

`PersonDto` defines `@Entity(tableName = "Person")`:

| Column | Kotlin type | Meaning |
| --- | --- | --- |
| `id` | `String` | Primary-key identity |
| `firstName`, `lastName` | `String` | Required name values |
| `email`, `phone` | `String?` | Optional contact values |
| `imagePath` | `String?` | Reference to a separately stored app image |

`AppDatabase` registers this entity and exposes `IPersonDao`. Koin configures `people51.db`, schema version 1, `BundledSQLiteDriver`, the query coroutine context and the creation callback. Room generates the database and DAO implementations through KSP.

The DAO sorts observations by last name and first name. Inserts use `OnConflictStrategy.ABORT`; update and delete return affected-row counts. The repository checks write results and uses `resultOf()` to convert operation exceptions to `Result.failure`. Cancellation is rethrown.

`findById()` returning `Result.success(null)` means that the row is absent. It differs from a failed lookup. Reactive list observation belongs to `IPersonReadModel`, not the repository write port.

## Input, Save and observation

**Input:** TextField callback → adapter → change Intent → ViewModel → updated form in UiState → rendering.

Input handlers retain raw values, including leading/trailing spaces and the intermediate double-name value `"Anna "`. Field validation provides hints without rewriting those values.

**Save:** normalize form → publish normalized form in UiState → validate → map to a domain snapshot → create/update use case → repository → DTO mapping → DAO → Room → image-session commit.

Only a valid form is mapped for persistence. Blank optional contact fields become null; normalization trims name edges without removing inner spaces. The write operation uses its captured snapshot rather than rereading the editor state.

**Observe:** Room invalidation → DAO Flow → `PersonReadModel` projection → `Flow<Result<List<PersonListItem>>>` → `PeopleViewModel` → UiState → adapter → list.

The read model has no separate inventory. `map` projects rows, `flowOn` selects the upstream dispatcher, and `catch` emits a failed result while preserving cancellation. Stable list-item ids preserve row identity when changed names affect ordering.

## Load outcomes and retry

The list adapter renders loading, persistent failure or list content. Retry sets a synchronous loading guard, waits for the preceding collector with `cancelAndJoin()`, and then starts a new observation. Load failures do not also generate error Snackbars.

The editor distinguishes `NotFound` from `Failed`. An absent person offers leaving the editor; a technical load failure offers retrying the original id. Create mode starts with an empty form and no person lookup.

`collectAsStateWithLifecycle()` controls the adapter's state collection. It does not automatically stop all ViewModel work. `EffectHandler` separately collects through `LaunchedEffect` while composed. Coroutine cancellation is control flow, not a user-visible failure.

## Images and dependency lifetimes

Image files remain in app storage; Room stores their paths. Each editor resolves one `IImageEdit` session. Its delegate and both parameterized Save-use-case factories receive that same instance through `parametersOf(imageEdit)`. Different editor instances receive separate sessions. Person image selection uses `REPLACE` with a limit of one image.

Gallery and camera handlers deliver results to the ViewModel. `ImageEditDelegate` handles adoption/import and selection limits; the session tracks original and currently selected paths. Replacing or removing an unused new image can clean it immediately. Persisted originals are protected until a successful Save commits the session. Cancel discards new session files and preserves originals.

The delete use case receives an id, reloads the current person, deletes its row, then performs best-effort image cleanup. Ordinary cleanup failures are logged; cancellation still propagates. Room transactions and local file operations are separate resources, not one atomic operation.

Picker handlers stay composed when loading or failure replaces the form and when Save overlays it. Camera preparation and ViewModel image work form the combined image-busy state. UI restrictions supplement the ViewModel's Save, image and closing guards.

Koin singletons share database/DAO services and feature ports. Factories provide use cases and qualified EffectDelegates. Navigation-entry ViewModelStores scope editor state independently of singleton infrastructure. The injected IO context serves Room; its dispatcher serves read-model processing. `AppTiming` supplies demonstration delays that tests can override.

## Effects, deletion confirmation and navigation

**Effect:** ViewModel → EffectDelegate → adapter's EffectHandler → host callback → navigation or Snackbar.

EffectDispatcher resolves strings through `IStringProvider` and logs supplied causes. It does not own persistent load state. Suspend methods stay in the caller's coroutine; only launch-prefixed methods start a new coroutine. Save sends its confirmation and navigation requests sequentially; sending is not an acknowledgement of completed UI handling.

**Confirmed deletion:** swipe → RequestRemove → ConfirmRemove effect → adapter → host action Snackbar → action callback → ConfirmRemove intent → delete use case. Timeout or dismissal leaves the row untouched. The list changes through the subsequent Room observation, not an optimistic removal.

Error Snackbars are timed and may be dismissed early; they do not require acknowledgement. AppNavigation remembers one SnackbarHostState and one SnackbarController above NavDisplay. The controller's coroutine scope survives navigation, so both the current message and queued showSnackbar calls survive a destination change.

Each adapter owns its screen Scaffold: TopAppBar, SnackbarHost, and the People FAB slot. AppNavigation's EntryProvider passes the shared state and queries NavigationState.isActive inside each entry's composable content by comparing the complete key value, including personId and the serialized entryId, with the current back-stack end. This is a reactive read of the Navigation 3 SnapshotStateList, not a Boolean frozen when constructing the provider. Different PersonKey values are distinguished; restored equal keys continue to identify the same Navigation 3 content. Only the active entry composes a SnackbarHost, including while outgoing and incoming entries coexist during animation. Predictive Back retains the current owner until a committed pop; cancellation leaves that owner unchanged.

Material 3's SnackbarHost starts its timeout in a LaunchedEffect when it enters composition. Moving the current message to a different host restarts its full display duration; repeated navigation can therefore extend it. This is accepted for this example. SnackbarHostState retains the message, its action continuation and its queue; no custom countdown, global screen layout manager or queue is added.

Scaffolds handle the components they actually lay out. PeopleAdapter delegates FAB/Snackbar clearance to Scaffold. PersonAdapter applies imePadding to the entire Scaffold, so its snackbar and scrollable form remain above the keyboard. Both apply and consume innerPadding once and use TopAppBar's standard system insets. AppNavigation contains no Scaffold, FAB sizes, IME arithmetic or manual snackbar padding. A Scaffold is a layout container, not an architectural boundary.

```text
AppNavigation: NavigationState + Navigator + shared Snackbar state/controller
└─ AppNavDisplay → NavDisplay + entry decorators
   ├─ PeopleAdapter: Scaffold → TopAppBar, active SnackbarHost, FAB, content
   └─ PersonAdapter: Scaffold + IME → TopAppBar, active SnackbarHost, content/overlay
```

System Back in the editor requests Cancel and respects its guards. The toolbar arrow requests Save when a form is available, or Cancel on load failure. `NavDisplay.onBack` is a back-stack fallback; it does not itself discard an image session. Save/Cancel effects determine the pop animation. Serializable NavKeys describe destinations; decorators associate saveable state and ViewModels with entries.

## Initialization and error boundaries

`SeedDatabase.onCreate(connection)` runs on first database creation, not on every open or when an existing table is empty. It uses Room's supplied connection, bound SQL parameters and explicit SQL NULL values instead of recursively opening a DAO. Schema, seed rows and database version are part of the creation transaction. Image-file side effects are not part of that SQL transaction.

`MainApplication` opens a reader connection in an application-owned IO scope to trigger creation. `resultOf()` returns operation failures and rethrows cancellation; the application's `onFailure` callback performs logging. Later DAO access can try opening the database again.

## Tests and learning path

Existing tests cover form mapping, repository/DAO result contracts, read-model projection, use cases, image sessions, coordination, retry, cancellation, navigation and resources. Seed tests distinguish first creation from reopening an intentionally emptied database. Unit tests with fake DAOs differ from tests of real Room queries; gallery/navigation instrumentation covers Android integration.

1. Read the four models and identify who creates and consumes each one.
2. Trace one name change from TextField to UiState, including `"Anna "`.
3. Follow Save through normalization, validation, mapping and persistence.
4. Observe the reordered list after a successful update.
5. Trace one shared editor image session through commit and discard.
6. Follow swipe confirmation through the Snackbar action before deletion.
7. Explain retry, cancellation and the different lifetimes of Activity, ViewModel, collection and application work.
8. Read the creation callback and explain why reopening an emptied database does not reseed it.

Historical source reference, not a specification of the current implementation: [MobileSystems, revision 6e82a97](https://github.com/berndRog/MobileSystems/tree/6e82a973e40dfe863076ac227a70fca73396e8b4/A5_01_PeopleRoom3).

## Common single-back-stack standard

A5_01 is the single-back-stack reference for the same architectural principles used by A5_11 and A5_02. Navigation state, navigation operations, app wiring and presentation are separate:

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

| Component | Responsibility |
| --- | --- |
| NavigationState | One saved back stack, transient PopReason and reactive read-only queries |
| Navigator | Entry guards, push/pop, System Back and stack logging |
| AppNavigation | ViewModels, EntryProvider, adapter callbacks and shared Snackbar state/controller |
| AppNavDisplay | Direct back-stack display, permanent decorators, transitions and Back callback |

NavigationAnimations and PopReason are shared with the multiple-back-stack projects through Shared. BackStackOperations remains the identical local internal helper until the navigator migration. There is no separate AppNavEntryProvider file: AppNavigation contains the app-specific key-to-adapter mapping. It internally remembers NavigationState and Navigator; it exposes no public test-state parameters.

rememberNavigationState uses rememberNavBackStack(PeopleKey). Its public stack view is stable, unmodifiable and still reactive; mutable data and the PopReason setter remain module-internal. No copied list is used for activity checks. PersonKey retains the business personId and a serialized entryId generated for each navigation request. A new visit to the same person receives a new entry identity; restored equal keys identify the original visit.

Navigator checks the current stack end when a callback runs. Covered or removed entries and old visit IDs cannot push or close a newer visit. Accepted closing uses SAVE or CANCEL; rejected operations change neither the stack nor PopReason. System Back delegates to navigateBack with CANCEL. At the root it returns false without changing either value. This deliberately differs from the multiple-stack Navigator, which also handles returning to the start tab.

AppNavDisplay uses NavDisplay(backStack, entryDecorators, entryProvider). Navigation 3 performs rememberDecoratedNavEntries internally. One permanent composition location retains the SaveableStateHolder and ViewModelStore decorators; a separate NavigationEntries extension adds no benefit for one stack. An explicit onBack callback prevents NavDisplay from mutating the read-only public view. At the sole root its internal Back handler may be disabled and Android performs normal Activity Back; the callback's false result also permits Activity exit.

PeopleViewModel lives above destination entries. Each PersonViewModel is resolved inside its decorated entry with parametersOf(key.personId), preserving the existing Koin configuration and per-editor image session. Covered entries retain their stores and state; popped entries release them after their display lifetime, while a new visit receives a new editor ViewModel.

The feature still owns closing: toolbar Back requests Save when the form is usable, or Cancel after load failure. Editor System Back requests Cancel through the existing NavigationBackHandler, including image-session discard and busy guards. Successful Save emits its message and closing effect; failed Save or discard does not pop. Predictive-Back cancellation does not trigger a completed close.

Both adapter Scaffolds, FAB, IME handling, innerPadding, overlays and picker handlers remain unchanged. The shared Snackbar state/controller scope outlives destinations. Only the active entry composes a host, including overlapping transitions. Host changes restart the current timeout while retaining message, queue and action. Deletion remains confirmation before removal, not Undo. Room, read-model contracts and image-session processing are unchanged.

NavigationStateTest checks initial state, unmodifiable live views and restored visit equality. NavigatorTest checks accepted and rejected operations, old/covered callbacks, SAVE/CANCEL, root System Back and logging. NavigationRestorationTest uses StateRestorationTester with the production factory and verifies the whole stack and visit identities; this is saveable-state restoration, not a complete Process Death test. AppNavDisplayTest uses the real display/decorators to verify covered entry ViewModels, scroll/saveable state, store release and fresh visits. The existing AppNavigationTest retains its layout, queue/action, closing and gesture assertions; its technical provider harness now uses the production state, navigator and display. Compose tests run instrumented with existing dependencies.

The didactic path starts with Keys → NavigationState → Navigator → AppNavigation → AppNavDisplay, followed by saveable state and entry lifetime. Multiple back stacks then add TopLevelKeys, selected-key persistence, owner checks, independently retained decorators, entry-list composition and bottom navigation. A5_01 deliberately has no selection serializer, TopLevelKey, owner parameter, stack map or bottom bar. The single-stack design can later be applied to A5_10 without importing network or server-image logic.

Code follows three-space indentation, multiline declarations from two parameters, trailing commas, helpful named arguments, English explanatory comments and German didactic blocks. State, Navigator and Display remain local for this migration step; common animations and PopReason now come from Shared. No generic framework is introduced.

## Shared navigation components – AP 7b.1

NavigationAnimations and PopReason now exist only under Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/. Enter, SAVE, CANCEL and predictive transitions are unchanged; each application still supplies its existing animation duration.

BackStackOperations is also present as an internal Shared helper. Its unchanged local copy and tests remain until AP 7b.2 (single) or AP 7b.3 (multiple), because local navigators cannot call Shared-internal functions. The local tree above therefore contains two fewer files. State, Navigator and Display have not yet moved; AppTiming injection and concrete keys remain local.

Feature closing, navigation effects, ViewModel/decorator lifetime, Snackbar, Scaffold and persistence remain unchanged. Central helper tests use only technical serializable keys. Execution evidence and temporary copies: [AP 7b.1 validation](../TeachingMaterials/03_Navigation3/SharedNavigationValidation7b1.md).
