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

## Navigation and screen layout

The Multiple-Backstack navigation technique is identical in A5_02, A5_11 and A5_12. Paging requires no navigation-specific dependency or extension.

```text
ui/navigation/
├── NavigationState.kt
├── Navigator.kt
├── NavigationKeys.kt
├── NavigationEntries.kt
├── RememberNavKey.kt
├── TopLevelKey.kt
├── BackStackOperations.kt
└── comp/
    ├── AppNavigation.kt
    ├── AppNavDisplay.kt
    └── AppBottomNavigation.kt
```

NavigationKeys and AppNavigation are application-specific. Eight local files and the two Shared types form the reusable navigation technique, including their comments and formatting. NavigationAnimations and PopReason now come from Shared; the variant components remain local until AP 7b.3.

| Component | Responsibility |
| --- | --- |
| AppNavigation | Owner-bound EntryProviders, hoisted list ViewModels, entry-scoped ArticleViewModels, shared Snackbar state/controller/scope and feature callbacks |
| NavigationState | Two independent backstacks, selected TopLevelKey, start destination, transient PopReason and reactive read-only queries |
| Navigator | Push/pop, tab selection, system Back, owner/visit guards and logging |
| RememberNavKey | Typed selection saved with rememberSerializable and NavKeySerializer |
| NavigationEntries | Permanent independent decorators for every stack and composition of the displayed entries |
| AppNavDisplay | NavDisplay, transitions, AppTiming and system-Back callback |
| AppBottomNavigation | Stateless list-only bottom bar, using one icon per key and NavigationBarItem.selected |

NewsKey is the start destination, followed by ArticlesKey. This static order determines the bottom bar and composition positions of backstacks/decorators and must remain stable. Selection is saved directly as a key rather than a numeric index. Icons and labels use getters without backing fields and are not serialized.

ArticleKey carries Article, allowSave and entryId. The URL identifies the article; entryId identifies a visit. Reopening the same article creates a new entry and ViewModelStore. Restored value-equal keys retain their visit identity. Ownership comes from the actual backstack's EntryProvider, including hidden and restored entries, rather than from the destination type or currently selected tab.

Navigation callbacks use Navigator. It checks the current owner and complete source key when called: covered, removed, inactive and old visits cannot push/pop. Roots cannot be removed; rejected callbacks preserve stacks and PopReason. Re-selecting a tab preserves its history. System Back first pops the selected stack with CANCEL, then returns from another tab's root to the start stack without clearing it; only the start root allows the activity to finish. News save remains open, while toolbar Back cancels the visit. SAVE/CANCEL remain presentation reasons.

NavigationEntries decorates both stacks before choosing the entries to display, with a separate SaveableStateHolder and ViewModelStore decorator per stack. With News selected, only its complete stack is displayed. Otherwise, the complete News stack prefixes the selected Articles stack. This supplies the previous scene for system/predictive Back, including retained News detail entries. Cancelling a predictive gesture does not change the stacks.

AppNavigation creates NewsViewModel and ArticlesViewModel above the entries. ArticleViewModels belong to their decorated visits: covered/inactive visits retain their stores; popping a visit releases its store. New visits get new detail ViewModels. NewsViewModel retains its existing cachedIn stream and loaded pages across normal detail/tab changes. Navigation neither submits searches nor creates a Pager or an additional parallel Paging collection. An entry shown again may collect the existing cached stream again. NewsAdapter retains the existing collectAsLazyPagingItems call and load-state/retry handling.

The adapters own the Scaffolds; there is no outer Scaffold. The common SnackbarHostState and controller scope live above NavDisplay. Reactive navigationState.isActive(owner, key) enables at most one SnackbarHost, including overlapping transitions. BottomNavigation appears only on the two lists; ArticleAdapter retains its optional save FAB.

Current messages, queued operations and actions survive host changes; delete actions capture their original ViewModel and article URL. Material 3 restarts the current message's full timeout when a new host enters composition. No additional queue or timer is introduced.

Each adapter passes Scaffold innerPadding directly to its Screen and consumes it once. NewsAdapter applies imePadding to the entire Scaffold: search, list, Snackbar and bottom navigation remain above the keyboard. ArticleAdapter uses the same IME treatment and positions its Snackbar through the same Scaffold as the FAB. ArticleScreen retains the WebView's state and lifecycle handling.

RememberNavBackStack saves both histories and their visit identities; RememberNavKey saves selection and falls back to the start key for a readable but invalid top-level selection. Tests distinguish serializer round-trips from StateRestorationTester saveable-state restore. These are not full process-death tests. Backstack restoration does not persist cachedIn pages: a new process or ViewModel may fetch pages again. Retained pages and scroll position are verified for normal destination and tab changes.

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

## Shared navigation components – AP 7b.1

NavigationAnimations and PopReason now exist only under Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/. Enter, SAVE, CANCEL and predictive transitions are unchanged; each application still supplies its existing animation duration.

BackStackOperations is also present as an internal Shared helper. Its unchanged local copy and tests remain until AP 7b.2 (single) or AP 7b.3 (multiple), because local navigators cannot call Shared-internal functions. The local tree above therefore contains two fewer files. State, Navigator and Display have not yet moved; AppTiming injection and concrete keys remain local.

Feature closing, navigation effects, ViewModel/decorator lifetime, Snackbar, Scaffold and persistence remain unchanged. Central helper tests use only technical serializable keys. Execution evidence and temporary copies: [AP 7b.1 validation](../TeachingMaterials/03_Navigation3/SharedNavigationValidation7b1.md).
