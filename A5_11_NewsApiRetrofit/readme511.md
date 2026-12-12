# A5_11_NewsApiRetrofit

English | [Deutsch](readme511_ger.md)

## Purpose

This project searches [News API](https://newsapi.org/docs/endpoints/everything) through Retrofit. **News API access is read-only:** the app sends a GET request for a search term and displays the returned articles. A user may save or remove selected articles locally in Room; those actions do not modify News API.

## Read model and local persistence

REST search follows Screen → ViewModel → INewsReadModel → NewsReadModel → Retrofit webservice. NewsReadModel accesses INewsWebservice directly. DTO mapping, query trimming and technical error classification belong to this read boundary; Article already supplies the display fields, so no additional ListItem or SnapshotStore is needed.

ArticleRepository and IArticleRepository remain responsible for the local Room collection, including save/remove. REST search accesses INewsWebservice directly through the read model, without a repository layer, additional ListItem type, or SnapshotStore.

| Module | REST read access |
| --- | --- |
| A5_10_PeopleRetrofit | Read model with an observable SnapshotStore |
| A5_11_NewsApiRetrofit | Read model with a suspending single request |
| A5_12_NewsApiPagingRetrofit | Read model with PagingData and Flow |

**Teaching principle:** Consistent architecture principles do not require identical implementations.

resultOf and NetworkExceptionMapper classify failures once at the data boundary and propagate cancellation. ViewModels resolve localized messages through Shared. A5_11 uses a single suspending, non-paged search request; paging is introduced in A5_12. ConnectionPolicy, authentication, UiState, intents, effects and Coil caching are preserved.

The webservice defaults to `language = "de"` and `sortBy = "publishedAt"`. A5_12 preserves both parameters for initial load, append, refresh, and retry. Shared configures Authorization, Cookie, Set-Cookie, and X-Api-Key redaction independently of the logging level. Actual HTTP headers remain unchanged. The existing security tests verify logging and transmission separately.

## Learning objectives

- Define a Retrofit GET endpoint with query parameters and add an API key through an OkHttp interceptor.
- Separate external response DTOs, the domain `Article`, and the locally persisted Room `ArticleRoomDto`.
- Distinguish a one-time HTTP result from a Room `Flow` of saved articles.
- Handle loading, errors, and navigation in the ViewModel while keeping REST reads in the read model and local writes in ArticleRepository.

## Data flow

`NewsViewModel` validates the search text and calls `INewsReadModel.search()`. `NewsReadModel` trims the term, calls `INewsWebservice.getEverything()`, and maps the response to domain articles. `INewsWebservice` declares `GET v2/everything` with `q`, `page`, `pageSize`, and `sortBy=publishedAt`; `Globals.baseUrl` is `https://newsapi.org/`. The response DTOs tolerate missing fields. Mapping discards records without a usable URL and normalizes optional text.

Each search loads **one page**: the ViewModel uses the read model's default `page = 1`, and `Globals.pageSize` is 50. The request includes News API's `page` and `pageSize` parameters, but the app has no paging UI or load-more behavior. `NewsResponseDto.totalResults` is available in the response model but is not used to fetch further pages. [News API documents these parameters](https://newsapi.org/docs/endpoints/everything).

The UI shows search results from a single HTTP response. `NewsViewModel` keeps the search term, loading flag, and articles in `NewsUiState`; navigation and errors are one-time effects. The read-only REST operation goes straight through `INewsReadModel`, without a separate use case.

## News API endpoints

News API offers two relevant read-only endpoints:

| Endpoint | Purpose | Used here? |
| --- | --- | --- |
| [`GET /v2/everything`](https://newsapi.org/docs/endpoints/everything) | Searches articles by `q`; results can be sorted with `sortBy`. | Yes. The app requests the first page, sorted by `publishedAt`. |
| [`GET /v2/top-headlines`](https://newsapi.org/docs/endpoints/top-headlines) | Returns current top headlines, filterable by country, category, or source, with an optional `q`. | No. This is an alternative endpoint for a different news view. |

Both endpoints return an article list, but the Retrofit interface in this project declares only `getEverything()`.

## Local saved articles

The article detail screen can save an article to Room. `ArticleRepository` uses `IArticleDao` for saving, removing, and observing the local collection. The article URL is the Room primary key, so saving the same URL does not create another row. The saved-articles screen observes Room changes through `Flow`; this is separate from the remote search response. `Article` is the common domain model, mapped explicitly from both the News API DTO and the Room DTO.

## API key and setup

Obtain a News API key and set `NEWS_API_KEY` in `A5_11_NewsApiRetrofit/local.properties` or pass it as a Gradle property. The project also accepts the repository-root `local.properties` as a fallback. Do not commit the key. Gradle copies it into `BuildConfig.NEWS_API_KEY`, and `ApiKeyInterceptor` adds the `X-Api-Key` header to requests. Without a configured key, the interceptor sends the request without that header, and News API rejects unauthenticated access. See [News API authentication](https://newsapi.org/docs/authentication).

For example, add this line to the project-local file:

```properties
NEWS_API_KEY=your_key_here
```

Open this directory as an Android Studio project or run from this directory:

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

The local unit tests use fake webservices and repositories to verify request mapping, saved-article behavior, and ViewModels without making live News API requests. ReadModelModuleTest resolves the production Koin graph with fake I/O boundaries. Running the app's search requires internet access and a valid API key.

## Shared network infrastructure

`MainApplication` installs Shared's `networkModule(Globals.baseUrl, isDebug = BuildConfig.DEBUG, additionalInterceptors = ...)`. A5_11 defines only its API-key interceptor, `INewsWebservice`, and the read model plus the local article repository. ConnectionChecker, ConnectionInterceptor, NetworkExceptionMapper, OkHttpClient, Json, logging, and Retrofit are singletons supplied by Shared.

The public `https://newsapi.org/` URL selects `ConnectionPolicy.INTERNET`. The active default network must have both INTERNET and VALIDATED capabilities; Wi-Fi and cellular are treated alike. INTERNET and ACCESS_NETWORK_STATE permissions are declared. Passing this check does not guarantee that the server is reachable.

Remote DTOs use Kotlinx Serialization (`@Serializable`) and Shared's Json configuration. Unknown properties are ignored; optional fields retain nullable defaults. JSON names already match Kotlin properties, so no `@SerialName` is needed. `publishedAt` remains an ISO-8601 string, preserving the existing mapping contract. Gson is no longer configured in A5_11.

HTTP failures are classified centrally, retaining status code and original cause. The presentation function `userMessageOr(fallback, stringProvider)` resolves Shared resources, including 400, 401, 403, 429 and 5xx. Serialization errors retain the feature fallback. A response with `status="error"` inside HTTP 200 is rejected rather than treated as an empty successful search. API-specific `code` and `message` remain DTO fields; raw server messages are not displayed or logged. Non-success HTTP bodies remain available through the original HttpException. See [News API errors](https://newsapi.org/docs/errors).

The API key is sent only in `X-Api-Key`, never in a query parameter. Shared uses BODY logging in debug builds and NONE in release builds. Authorization, Cookie, Set-Cookie and X-Api-Key values are masked by the configured logger, while the actual request headers remain unchanged. URLs and body contents are not sanitized by header redaction. Functional tests exercise conversion and authentication at every logging level. A separate masking test explicitly selects HEADERS and BODY on the actual configured logger, independently of the application's chosen default.

The local Room repository is not passed through the network mapper. Search and local operations retain their existing Result, Flow, state, navigation, and effect behavior. A repeated Search is the existing recovery path; no separate Retry intent is introduced. Cancellation is propagated, including directly thrown repository exceptions.

Tests use fake repositories plus a terminal test interceptor after logging. This exercises the actual Retrofit converter and HTTP-error path without a live server or real API key. Test-only client copies replace the transport; production uses a single shared client.

## Separate live integration test

`NewsApiLiveIntegrationTest` in `src/androidTest` verifies the real NewsAPI contract. It uses the production MainApplication/Koin configuration, Shared network components, Retrofit, Kotlinx Serialization, and NewsReadModel without fakes. Local client copies limit `pageSize` to 1; the negative case replaces only the API-key interceptor. Production singletons and key configuration remain unchanged.

The two cases check authenticated access and domain mapping, and HTTP 401 with an invalid key, its original cause, and localized message. Each case starts one search. Headlines and exact result counts are not fixed expectations. No usable articles causes the mapping check to fail rather than pass without exercising mapping.

Run explicitly from this project directory on the Pixel 6:

```bash
ANDROID_SERIAL=22241FDF600881 ./gradlew :connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=de.rogallab.mobile.data.remote.NewsApiLiveIntegrationTest \
  -Pandroid.testInstrumentationRunnerArguments.runNewsApiLiveTests=true
```

Without `runNewsApiLiveTests=true`, the class is skipped even during a general connected-test run. Without validated internet, both cases are skipped. A missing configured key or HTTP 401 for that key skips only the positive case with a reason; the negative case needs no valid key. Unexpected HTTP errors including 429, transport errors, and deserialization errors fail. A skip does not confirm successful API access.

This test depends on an external service, credentials, and quota, so it is separate from deterministic unit tests. Local network integration tests exercise conversion with controlled responses and no external requests. Credentials are sent only in the header; test output contains only HTTP status and failure type. Live client copies omit HTTP logging regardless of the application's configured level; production singleton settings remain unchanged.

## Effect handling

News, Article, and Articles ViewModels use Shared's existing EffectDispatcher. News configures only the error factory; no artificial ShowMessage effect is needed. launchShowError and launchEmit start delivery from intents; showError, showMessage, and emit stay in the running search or repository operation. Result callbacks, confirmations, navigation, and state handling remain intact. The dispatcher logs failures with a cause once; cancellation produces neither a message nor an error log. Feature decisions and delete confirmation text/action labels remain local.

## Navigation, Scaffold ownership and snackbars

`AppNavigation` creates `NavigationState` with `rememberNavigationState()` and remembers one `Navigator(navigationState)`. State queries use `navigationState`; navigation callbacks use `navigator`. The list ViewModels remain above the destinations, ArticleViewModels remain entry-scoped, and one shared SnackbarHostState/Controller owns the long-lived coroutine scope. No Navigator is passed to feature ViewModels, adapters or screens; they keep their existing values, callbacks, intents and effects.

```text
ui/navigation/
├─ NavigationState.kt: state, queries, rememberNavigationState()
├─ RememberNavKey.kt: typed selected key, Saved State serialization
├─ NavigationEntries.kt: NavigationState.toDecoratedEntries(), owner-bound decoration and composition
├─ Navigator.kt: guarded operations and navigation logging
├─ NavigationKeys.kt, TopLevelKey.kt: unchanged keys and visit identity
├─ BackStackOperations.kt: temporary local internal helper
└─ comp/
   ├─ AppNavigation.kt: state + navigator + ViewModels + shared snackbar state/controller
   ├─ AppNavDisplay.kt: display of entries, transitions, Back callback
   └─ AppBottomNavigation.kt: stateless tab selection

AppNavDisplay
├─ NewsAdapter: Scaffold → toolbar, active host, bottom navigation, search/list
├─ ArticlesAdapter: Scaffold → toolbar, active host, bottom navigation, saved list
└─ ArticleAdapter: Scaffold → toolbar, active host, optional save FAB, WebView
```

### State and operations

`NavigationState` exposes `selectedTopLevel`, `startTopLevel`, `backStack`, `popReason`, `stackFor(owner)` and `isActive(owner, key)`. Its public stack queries return stable, live, unmodifiable List views, preserving Snapshot reads rather than making frozen copies. Mutable stack storage, the MutableState<TopLevelKey> and the pop-reason setter are module-internal. This limits accidental mutation through the public UI API without adding interfaces or a separate global navigation object.

The factory retains the existing `rememberNavBackStack(...)` calls and obtains the selected destination from `rememberNavKey(topLevelKeys.first())`. Selection is now saved directly as a TopLevelKey in MutableState<TopLevelKey>, rather than an integer position. The order of topLevelKeys still defines bottom-bar order and the start destination; it no longer defines the identity of the saved selection. Navigator assigns keys directly on tab selection and return to the start tab. Visit keys and their serialization are unchanged.

`rememberNavKey` uses `rememberSerializable(stateSerializer = ...)` and `mutableStateOf(...)`. Its small TopLevelKeyStateSerializer delegates the wire format to Navigation 3's NavKeySerializer<NavKey>, which saves the concrete class name and serialized key data. Deserialization checks that the result is a configured TopLevelKey, without unchecked application casts. A readable but invalid selection (for example ArticleKey) falls back to the start destination. Malformed data or missing key classes still report deserialization errors; these are not silently hidden. No numeric-index migration is introduced.

`Navigator` owns `selectTab`, `navigateTo(owner, from, destination)`, `navigateBack(owner, from, reason)` and `onSystemBack()`, with their previous return values and rules. Each push/pop checks the selected owner and the complete originating key at invocation time. Covered entries, inactive owners and old visits are rejected; an equal restored visit remains valid. Operations use the owner's stack and the existing BackStackOperations/root protection. `logStacks("initial")`, tab switches, push/pop and return-to-start keep the existing Alog logger/tag.

An accepted feature close after saving may request `PopReason.SAVE`; Back/default close uses `CANCEL`. Rejected navigation does not change the reason. System Back retains its previous CANCEL behavior: pop the selected stack first, otherwise select the start tab without clearing any history; only the start stack's root returns false. `AppNavDisplay` receives `navigator::onSystemBack` as a callback and finishes the Activity only on false. News save remains open on both success and failure; no automatic SAVE-pop or new tab-reselect behavior is introduced.

### Display and the Android reference

This split follows the Android team's [Navigation 3 multiple-backstacks recipe](https://developer.android.com/guide/navigation/navigation-3/recipes/multiple-backstacks): navigation data belongs to NavigationState and operations to Navigator. Project-specific guards, visit identity, root protection, PopReason and logging remain stricter than the basic example. Key-based selection and rememberNavKey now follow the recipe as well. Unlike its general MutableState<NavKey>, this app exposes MutableState<TopLevelKey> with validation of restored selections. No reselect flow is introduced. Entry decoration and composition are now a Composable NavigationState extension in NavigationEntries.kt, keeping the state holder itself limited to data and queries.

`NavigationState.toDecoratedEntries(entryProviderFor)` creates every stack's entries using `rememberDecoratedNavEntries`, `rememberSaveableStateHolderNavEntryDecorator` and `rememberViewModelStoreNavEntryDecorator`, even when a tab is hidden. All stacks are decorated unconditionally, with independent remembered decorator instances at stable composition positions, before selecting the displayed entries. Public read-only live stack views retain reactivity. The extension neither mutates navigation state nor performs navigation operations.

When the start tab is selected, only its complete decorated stack is returned. Otherwise the complete start stack is prefixed to the selected stack, retaining start-detail entries and the previous scene for Predictive Back from another tab's root. `entryProviderFor(owner)` binds each provider to the actual history owner, independently of the selected tab; hidden/restored entries and late callbacks retain their origin. No additional routes-in-use helper is needed for this short two-branch expression.

`AppNavDisplay` now calls the extension and retains only NavDisplay, AppTiming/NavigationAnimations, PopReason, the System Back callback and Activity exit. Moving the unconditional decoration loop into the extension preserves its lifetime within AppNavDisplay's composition; it is not recreated only on tab selection. Predictive Back cancellation does not call the completed Back operation, so neither stack nor PopReason changes.

Both lists use the same stateless AppBottomNavigation; details have no bottom navigation. Each TopLevelKey provides one filled icon and a label via getters without backing fields, so these UI properties are not serialized. NavigationBarItem highlights selection through its selected parameter; selecting a tab does not replace its icon. An ArticleKey contains the article, allowSave and a serialized entryId. The URL is the domain/Room identity; the entryId distinguishes visits. The history owner comes from the owner-bound entry provider, not a serialized sourceTab field. Inside each entry's composition, `navigationState.isActive(owner, key)` reads current selection and stack end. Only the exact active visit renders the shared snackbar state, including overlapping transitions.

### Layout and message lifetime

Scaffolds remain in adapters. Material 3 uses standard system insets, innerPadding is applied/consumed once, and the article host shares its Scaffold with the actual FAB. List hosts share theirs with bottom navigation. NewsAdapter applies imePadding to its entire Scaffold so search/results, snackbar and bottom navigation remain in the keyboard-adjusted viewport. ArticleAdapter retains IME handling and the existing WebView construction/settings/URL updates. No outer Scaffold, manual offsets or layout changes are introduced.

The snackbar controller/scope remains above destinations. A new Material 3 SnackbarHost restarts the full timeout for the current message; a host switch may extend its duration. This accepted behavior keeps the shared message, queue and action continuation intact. Delete actions capture the original saved-list ViewModel and URL, so navigation cannot retarget the confirmation. There is no custom queue or countdown.

### Navigation coding conventions

Use three-space indentation. Function declarations with at least two parameters put each parameter on its own line and use a trailing comma; constructors follow the same layout where useful. Calls to project functions and constructors use named arguments when several values have different roles, especially owner/from/destination and booleans. Short calls can stay on one line. Familiar library/collection functions, simple logging and Java methods may retain positional arguments. English // comments explain guards, lifetime and non-obvious branches immediately before the relevant code; KDoc is reserved for useful interface documentation. German didactic blocks remain at the end of files. These conventions apply to navigation and its tests, without a project-wide formatting pass.

### Navigation verification

`NavigationEntriesTest` uses Robolectric Compose tests with the production decorators and NavDisplay. It verifies start/selected entry order, the full start-stack prefix, push/pop/tab reactivity, unchanged stack contents and explicit provider owners (including equal keys in different histories). The equal-key case inspects the decorated list, without claiming support for simultaneously rendering duplicate content keys as distinct scenes. Lifecycle tests remove entries from visible composition, then verify the same entry ViewModel/ViewModelStore, saved counter and LazyList scroll position across repeated tab switches. A covered entry restores state after pop; only popped ViewModels are cleared, and a new visit starts fresh. These checks cover observable decorator lifetime without adding production test interfaces.

`NavigationStateTest` checks initial/restored selection, start/root/owner queries, active visit equality, immutable live views and reactive Snapshot reads. `NavigatorTest` retains the previous operation coverage and adds rejected-callback/pop-reason, reselect-preservation and initial/push/pop logging regressions. Independent stacks, root safety, late effects, equal keys across owners and return through home remain covered. NavigationKeysTest continues to check visit identity and serialization.

The existing AppNavigationLayoutTest still composes production navigation, adapters and ViewModels with isolated ports and inline HTML, without NewsAPI requests. It covers list/tab state, entry scoping, list-only bottom bars, snackbar/FAB/bar/IME geometry, queued messages/actions, rapid transitions and Predictive Back. The refactor requires no weakening or replacement of these UI tests. RememberNavKeyTest checks both keys with the production serializer using SavedState and JSON, invalid-key fallback, and Compose StateRestorationTester save/dispose/restore cycles. The latter recreates the selection and both histories, retaining serialized visit identity and guards; it also restores either selected key independently of its initial value. This verifies Saveable-State integration, not real process death or Activity lifecycle callbacks. Android's Saved Instance State mechanism supports configuration/process recreation, but a full device process-death check remains separate. Live API tests remain separate and opt-in.

## Suggested learning path

1. Follow one search from `NewsIntent` through `NewsViewModel`, `INewsReadModel`, `NewsReadModel`, and `INewsWebservice`.
2. Compare a nullable `ArticleRemoteDto` with the validated domain `Article` and the Room `ArticleRoomDto`.
3. Save a result, then compare the single remote search response with the locally observed saved-article list.
4. Identify where authentication, HTTP errors, and coroutine cancellation are handled.

## Shared navigation components – AP 7b.1

NavigationAnimations and PopReason now exist only under Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/. Enter, SAVE, CANCEL and predictive transitions are unchanged; each application still supplies its existing animation duration.

BackStackOperations is also present as an internal Shared helper. Its unchanged local copy and tests remain until AP 7b.2 (single) or AP 7b.3 (multiple), because local navigators cannot call Shared-internal functions. The local tree above therefore contains two fewer files. State, Navigator and Display have not yet moved; AppTiming injection and concrete keys remain local.

Feature closing, navigation effects, ViewModel/decorator lifetime, Snackbar, Scaffold and persistence remain unchanged. Central helper tests use only technical serializable keys. Execution evidence and temporary copies: [AP 7b.1 validation](../TeachingMaterials/03_Navigation3/SharedNavigationValidation7b1.md).
