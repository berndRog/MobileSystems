# A5_12_NewsApiPagingRetrofit

English | [Deutsch](readme512_ger.md)

## Purpose

This independent example extends [A5_11_NewsApiRetrofit](../A5_11_NewsApiRetrofit/readme511.md) with Jetpack Paging 3 and an explicitly configured Coil image cache. Both news examples use a read-model boundary; this variant adds Paging. Search, article details, navigation, opening URLs, and saving/removing selected articles in Room retain their existing responsibilities.

Open this directory directly in Android Studio. Application ID: `de.rogallab.mobile.a512newapipaggingretrofit`. Packages remain `de.rogallab.mobile`. The app uses its own `news512paging.db`.

## Read model and local persistence

REST search follows Screen → ViewModel → INewsReadModel → NewsReadModel → Pager → NewsPagingSource → Retrofit webservice. NewsPagingSource accesses INewsWebservice directly. DTO mapping, query trimming and technical error classification belong to this read boundary; Article already supplies the display fields, so no additional ListItem or SnapshotStore is needed.

ArticleRepository and IArticleRepository remain responsible for the local Room collection, including save/remove. REST search accesses INewsWebservice directly through the read model, without a repository layer, additional ListItem type, or SnapshotStore.

| Module | REST read access |
| --- | --- |
| A5_10_PeopleRetrofit | Read model with an observable SnapshotStore |
| A5_11_NewsApiRetrofit | Read model with a suspending single request |
| A5_12_NewsApiPagingRetrofit | Read model with PagingData and Flow |

**Teaching principle:** Consistent architecture principles do not require identical implementations.

NewsPagingSource and NetworkExceptionMapper classify failures once at the data boundary and propagate cancellation. ViewModels resolve localized messages through Shared. PagingSource retains LoadResult.Error and existing retry/refresh behavior. ConnectionPolicy, authentication, UiState, intents, effects and Coil caching are preserved.

The webservice defaults to `language = Globals.language` (currently `"de"`) and `sortBy = "publishedAt"`. A5_12 preserves both parameters for initial load, append, refresh, and retry. Shared configures Authorization, Cookie, Set-Cookie, and X-Api-Key redaction independently of the logging level. Actual HTTP headers remain unchanged. The existing security tests verify logging and transmission separately.

The read port is `domain/INewsReadModel.kt`; its contract remains `searchPaged(searchText): Flow<PagingData<Article>>`. Transport models are separated by responsibility:

```text
data/local/dtos/ArticleRoomDto.kt
data/remote/dtos/ArticleRemoteDto.kt
data/remote/dtos/NewsResponseDto.kt
data/remote/dtos/SourceDto.kt
data/mapping/ArticleMapping.kt
```

Mappings use `toArticle()`, `toArticleRoomDto()` and `toArticleOrNull()`. Remote mapping trims URLs, rejects unusable URLs and normalizes blank optional strings to null. The response retains `status`, `code`, `message` and `totalResults`, and sources retain `id` and `name`; active API-contract tests cover these transport details. Renaming the Room DTO changes neither the Article table/columns nor database version or name.

Article save delegates directly to Room without an extra demonstration delay and leaves the detail screen open. Removal retains its existing demonstration delay. No new saving guard is introduced: rapidly repeated Save/Back actions still share the existing ViewModel/coroutine lifetime.

## Paging data flow

`Search → NewsViewModel → INewsReadModel.searchPaged → Pager → NewsPagingSource → INewsWebservice`

Only the Search button or IME action submits a query. Editing the input alone makes no request. A new submission cancels the previous search stream using `flatMapLatest`; resubmitting the same query starts a new generation. `cachedIn(viewModelScope)` retains loaded pages while the ViewModel survives, including navigation to article details and back.

The Retrofit endpoint remains `GET https://newsapi.org/v2/everything` with `q`, `page`, `pageSize=20`, and `sortBy=publishedAt`. Paging starts at page 1 and loads subsequent pages as the list approaches its end. Both initialLoadSize and HTTP pageSize use `Globals.pageSize` (20): a larger Paging load hint must not change the page-number API's offsets. `prefetchDistance` is 5. Placeholders are disabled. `Globals.maxResults` limits each search to 100 results.

The unfiltered response and `totalResults` determine the next page. Discarding invalid DTOs without a URL must not end pagination prematurely. An empty server page ends loading even when totalResults is stale. API quotas and plan limits still apply. New articles may shift page-number based results; the list uses index identity to tolerate repeated URLs.

`NewsUiState` holds input and whether a search was submitted. Articles travel separately as `Flow<PagingData<Article>>`; `NewsAdapter` collects them as `LazyPagingItems`. Refresh and append have separate loading/error states. A failed append retains loaded articles and provides Retry at the list end. Retry repeats failed page loads; another Search starts a fresh search. Known errors are localized through Shared's `userMessageOr`; technical messages are never displayed. Cancellation propagates.

Search uses only the Paging stream from `searchPaged`; the previous single-page `search` method has been removed. Network-contract and live tests exercise NewsPagingSource or the webservice. Paging dependencies are declared locally, leaving Shared, build-logic and the central version catalog unchanged.

## Multiple-backstack navigation in Shared

Only concrete keys and feature integration remain local:

```text
ui/navigation/
├── NavigationKeys.kt
└── comp/
    └── AppNavigation.kt
```

Shared owns BackStackOperations, NavigationAnimations and PopReason plus seven multiple-backstack components: MultiNavigationState, MultiNavigator, MultiNavDisplay, NavigationEntries, RememberNavKey, TopLevelKey and AppBottomNavigation. Single remains a separate variant; persistence details never enter navigation.

AppNavigation explicitly passes the static ordered topLevelKeys list to rememberMultiNavigationState and the AppTiming animation duration to MultiNavDisplay. The first key is the start destination. TopLevelKey is an open technical interface with one icon and labelRes; concrete Serializable keys, resource getters, ordering and visit identities stay in the application.

MultiNavigationState exposes immutable reactive stack views. Mutation and the PopReason setter remain Shared-internal. MultiNavigator checks the actual owner and complete originating visit when callbacks execute. Covered, removed, foreign or obsolete visits cannot change any history. Rejected feature pops also preserve PopReason. Tab changes and reselect retain all histories.

System Back first pops the selected stack. At another tab root it returns to the preserved start stack without clearing other histories. Only the start root returns false for existing Activity exit behavior. The multiple variant keeps its existing CANCEL semantics; it is not forced into Single behavior.

Selection is saved as a typed key, never an index. rememberSerializable delegates to Android NavKeySerializer through a configuration-bound serializer. Readable but unconfigured root or detail keys fall back to the start destination; corrupt data is not swallowed. NavigationRestorationTest exercises actual application keys across the Shared module boundary using the public factory and MultiNavigator. This proves saveable-state restoration, not complete process-death coverage.

NavigationEntries permanently decorates every history independently, with a SaveableStateHolder and ViewModelStore per stack, including inactive areas. The entire start stack prefixes another selected history. Owners, form state, scroll position and entry ViewModels survive transitions; popped stores are released and new visits receive new stores. MultiNavDisplay connects these entries to existing save/cancel/predictive transitions and the Back callback.

AppNavigation keeps list ViewModels above entries and resolves detail ViewModels inside their decorated entries. Shared SnackbarHostState and a long-lived SnackbarController stay locally above destinations. Adapters keep their scaffolds, top bars, FAB, IME and insets; only the active entry composes a SnackbarHost. Stateless BottomNavigation remains on lists only and receives its keys, selection and callbacks explicitly. Messages and confirmation actions retain their original feature context.

Technical tests are centralized in Shared. App keys, paths, feature effects, save/cancel, Snackbar, geometry and gesture assertions remain in application tests. [Current checks, limitations and measured balance](../TeachingMaterials/03_Navigation3/SharedNavigationValidation7b3.md).

News and Articles keep independent histories. ArticleKey with article, allowSave and entryId stays local. Saving an article can keep the detail destination open.

Pager, PagingSource, cachedIn, query generations, LoadState, refresh/retry and item keys remain unchanged. Real paging harnesses with request counters verify loaded pages, scroll position and both detail histories without navigation-induced restarts. Saved backstacks alone do not persist in-memory paging pages across process death.


## Different storage responsibilities

| Mechanism | Stored data | Lifetime |
| --- | --- | --- |
| Paging `cachedIn` | Loaded result pages | ViewModel lifetime |
| Coil MemoryCache | Decoded article images | Bounded memory; 20% of app memory |
| Coil DiskCache | Downloaded image files | Up to 100 MiB in app cacheDir/news_images |
| Room | Articles explicitly saved by the user | Persistent local database |

`MainApplication` implements `SingletonImageLoader.Factory`. Every existing AsyncImage shares one loader and both image caches; cards need no per-item loader. This explicit cache configuration is an additional technical feature, not a Paging requirement. The unused Koin ImageLoader binding is removed; AsyncImage continues to use the unchanged Coil singleton factory, including DebugLogger in debug builds. Coil uses its own image client, so the NewsAPI key is never forwarded to unrelated image hosts. Coil's standard cache policies remain active. This does not add a JSON/HTTP cache or an offline news feed. Android may clear cache files, and cache eviction is independent of deleting saved Room articles. See [Coil caching](https://coil-kt.github.io/coil/image_loaders/).

Coil uses its standard URL-based image keys and size-dependent decoded-image reuse. No custom per-card cache keys or policies are introduced. A compatible request can reuse a cached image while its entry remains available; eviction, a different URL or a different requested size can require another load. Saved Room article URLs do not guarantee offline images. WebView resources use the WebView's own loading infrastructure, not Coil.

NewsImageCacheTest checks DataSource and HTTP request counts with a controlled local PNG server and the production loader factory. It verifies NETWORK → MEMORY_CACHE → DISK across loader recreation with one request, a forced NETWORK load with both caches disabled (second request), and DISK reuse after stopping the server and excluding memory. A disk hit also works with network caching disabled; an uncached offline image returns ErrorResult. These checks do not infer cache hits from display speed or depend on an external image host. Robolectric supplies the test decoder; physical-device decoding is not covered by this test.

## API key and network

Set `NEWS_API_KEY` as a Gradle property or in project-local `local.properties`. Repository-root local.properties remains a fallback. Existing Gradle links and local configuration are preserved. Do not commit credentials.

Gradle generates BuildConfig.NEWS_API_KEY; Shared's ApiKeyInterceptor adds X-Api-Key to NewsAPI requests. Shared supplies Retrofit, Kotlinx Serialization, connection checks, logging with header redaction, and NetworkExceptionMapper. The public API selects ConnectionPolicy.INTERNET. HTTP status and cause remain available for diagnosis; UI text is resolved through IStringProvider.

Room, local article repositories, detail screens, and saved-article effects are inherited. Room is not a cache of remote search pages; no RemoteMediator is needed.

## Verification

Run from the repository directory:

```bash
./gradlew -p A5_12_NewsApiPagingRetrofit assembleDebug
./gradlew -p A5_12_NewsApiPagingRetrofit testDebugUnitTest
./gradlew -p A5_12_NewsApiPagingRetrofit connectedDebugAndroidTest
```

Unit tests cover fixed page sizes, the configured result limit, next/refresh keys, filtered/empty pages, cancellation and original causes, repeated searches, caching across collection, localized errors, serialized visit identity and local persistence. The extended NewsImageCacheTest covers memory/disk/network/offline behavior and verifies that image requests contain no API-key header. No real NewsAPI request is needed.

`src/test/.../AppNavigationTest` runs seven Compose integration tests with Robolectric (API 35): real AppNavigation/adapters/ViewModels and Pager/PagingSource, isolated data ports, retained pages/scroll position without extra requests, origin tabs, independent visits, late effects, Snackbar queue and delete action identity. Compose effects and Main use an explicit shared UnconfinedTestDispatcher; transitions use virtual time. The Paging UI test classes instrument androidx.paging.compose in their Robolectric sandbox to isolate its static Android UI dispatcher from other test lifecycles. The bottom-navigation test uses the same scheduler setup. No production code, assertions or timeouts are changed for this isolation. Run locally without an emulator:

```bash
./gradlew -p A5_12_NewsApiPagingRetrofit :testDebugUnitTest --tests 'de.rogallab.mobile.ui.navigation.AppNavigationTest'
```

`NewsPagingScreenTest` additionally runs the production ViewModel, Pager/PagingSource and NewsScreen on Robolectric. A controlled append failure retains the first page; the UI Retry repeats only page 2 without a new search, verified by request/search counters. Duplicate URLs, appending, a reordered refresh, retained positional scroll state and current click targets are checked together. Positional keys preserve position rather than article identity across reordered results; ArticleCard has no item-local editable state. URL-only keys would collide for duplicates and are not introduced.

The additional private stack harness uses NavigationState, Navigator and AppNavDisplay with the same production adapters and Paging components. It switches between two open article visits, checks their independent ViewModels/stores, pops them, reopens the same article and verifies retained pages/scroll position without extra requests. AppNavigation exposes no test parameters.

NavigationStateTest, NavigatorTest, RememberNavKeyTest and NavigationEntriesTest cover read-only reactive views, navigation guards, logging, key/stack restore, owner-bound entries and decorator/ViewModel lifetime. Key and bottom-navigation tests cover the single-icon contract. The previous combined state tests are replaced by state and operation tests.

These JVM tests complement the device tests; they do not prove native IME/insets, WebView rendering or predictive-back gestures.

AppNavigationLayoutTest exercises production navigation and adapters with isolated data ports: list-only bottom bars, origin tabs, retained entry ViewModels, repeated article visits, Snackbar/FAB/bar/IME geometry, system insets, one host during transitions, message order, delete actions after navigation, timeout restart and predictive Back cancellation/completion. Paging tests additionally check append, scroll/page retention without new requests, successful retry and resubmitting the same query. No live NewsAPI is required. Process death, physical-device WebView rendering, accessibility/font-size variants and real-network image behavior remain separate checks.

The opt-in live test checks the Retrofit/authentication and mapping contract through a NewsPagingSource load. It requires a device, internet access and API quota and is not part of the unit-test run:

```bash
./gradlew -p A5_12_NewsApiPagingRetrofit connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=de.rogallab.mobile.data.remote.NewsApiLiveIntegrationTest \
  -Pandroid.testInstrumentationRunnerArguments.runNewsApiLiveTests=true
```

## Learning objectives

- Compare A5_11's one-page result with PagingSource, Pager, PagingData and LoadState.
- Separate editable text, submitted queries, list generations, state and effects.
- Retry a failed append without losing previously loaded content.
- Distinguish page caching, image caching, and persistent user-selected articles.
- Reuse Shared localization and preserve technical causes without exposing diagnostic messages.

Navigation acceptance AP 7b.4: 13 technical Shared files and two local integration files per reference application. Technical tests are centralized; actual app-key restoration, feature paths and layout/gesture checks stay local. Current results and remaining findings: [AP 7b.4](../TeachingMaterials/03_Navigation3/SharedNavigationValidation7b4.md).
