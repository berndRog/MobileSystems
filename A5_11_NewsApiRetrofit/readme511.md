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

resultOf and NetworkExceptionMapper classify failures once at the data boundary and propagate cancellation. ViewModels resolve localized messages through Shared. PagingSource retains LoadResult.Error and existing retry/refresh behavior. ConnectionPolicy, authentication, UiState, intents, effects and Coil caching are preserved.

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

AppNavigation owns the selected tab, two independently decorated saveable back stacks, and one SnackbarHostState/Controller. The controller's coroutine scope lives above NavDisplay, so current and queued messages and pending actions survive destination and tab changes. There is no outer Scaffold or central layout arithmetic.

```text
AppNavigation: tabs + back stacks + decorators + shared snackbar state/controller
└─ NavDisplay
   ├─ NewsAdapter: Scaffold → toolbar, active host, bottom navigation, search/list
   ├─ ArticlesAdapter: Scaffold → toolbar, active host, bottom navigation, saved list
   └─ ArticleAdapter: Scaffold → toolbar, active host, optional save FAB, WebView
```

Both lists use the same stateless AppBottomNavigation. It receives selection and a callback; only navigation changes tabs and stacks. Article details have no bottom navigation and return to their source tab through Back. Each stack keeps its own SaveableState and ViewModelStore decorators even while invisible. Screens render content and emit user actions; the adapters own layout slots.

Each ArticleKey carries its source tab and a saveable visit ID. The article URL remains the domain/Room identity; two visits to the same article have different navigation identities. The entry provider reads the selected tab and source stack's last key inside composition. Only the exact active visit composes a SnackbarHost, including during push/pop and overlapping tab transitions. A restored equal key retains the same visit identity. Predictive Back keeps the current owner until a committed pop; cancellation keeps that owner.

AppNavigation() creates both back stacks and the selected TopLevel internally and injects AppTiming for animations. Each stack has its own permanently composed decorators and owner-bound AppNavEntryProvider. The provider receives only a live List<NavKey> and State<TopLevel>; it never mutates a stack. onNavigateTo(owner, from, destination) and onNavigateBack(owner, from, reason) carry values, not mutable lists. AppNavigation validates the selected owner and complete originating visit key before calling BackStackOperations.add/remove with root protection and Alog logging. The serialized ArticleKey.sourceTab and entryId remain intact; the bound owner identifies the history independently of article type or allowSave. No AppNavigator, public state injection or global navigation object is needed. A late effect from an outgoing tab is ignored. SAVE/CANCEL and predictive Back follow A5_10; News save remains open on success and failure and does not pop.

Scaffolds use Material 3's standard system insets, apply innerPadding once and consume it. The article's host and FAB share one Scaffold, so Material 3 positions the snackbar above the actual FAB. List hosts share their Scaffold with the bottom navigation. NewsAdapter applies imePadding to the entire Scaffold: search/results, snackbar and bottom navigation use the remaining viewport, and the navigation bar remains reachable above the keyboard. ArticleAdapter also adapts its Scaffold to IME input inside the WebView. No manual FAB/IME/snackbar offsets are used. WebView construction, settings and URL-update behavior are preserved.

A new Material 3 SnackbarHost restarts the full timeout for the current message. Switching hosts may therefore extend its duration; this is accepted, as in the People examples. The shared state retains the queue and action continuation. Delete actions capture the original saved-list ViewModel and URL, so navigation does not retarget a confirmation. There is no custom queue or countdown.

AppNavigationLayoutTest composes production navigation, adapters and ViewModels with isolated data ports and inline HTML, without NewsAPI requests or external webpages. It covers list/detail/tab layout, retained search state, FAB/bottom-navigation/IME geometry, queued messages, actions after navigation, repeated article visits in both stacks, restored key equality, rapid transitions, predictive-back cancellation/completion and timeout restart. NavigationKeysTest verifies distinct visit IDs and serialization. The live API tests remain separate and opt-in.

## Suggested learning path

1. Follow one search from `NewsIntent` through `NewsViewModel`, `INewsReadModel`, `NewsReadModel`, and `INewsWebservice`.
2. Compare a nullable `ArticleRemoteDto` with the validated domain `Article` and the Room `ArticleRoomDto`.
3. Save a result, then compare the single remote search response with the locally observed saved-article list.
4. Identify where authentication, HTTP errors, and coroutine cancellation are handled.
