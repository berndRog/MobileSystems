# A5_12_NewApiPaggingRetrofit

English | [Deutsch](readme512_ger.md)

## Purpose

This independent example extends [A5_11_NewsApiRetrofit](../A5_11_NewsApiRetrofit/readme511.md) with Jetpack Paging 3 and an explicitly configured Coil image cache. The base project remains unchanged. Search, article details, navigation, opening URLs, and saving/removing selected articles in Room retain their existing responsibilities.

Open this directory directly in Android Studio. Application ID: `de.rogallab.mobile.a512newapipaggingretrofit`. Packages remain `de.rogallab.mobile`. The app uses its own `news512paging.db`.

## Paging data flow

`Search → NewsViewModel → INewsRepository.searchPaged → Pager → NewsPagingSource → INewsWebservice`

Only the Search button or IME action submits a query. Editing the input alone makes no request. A new submission cancels the previous search stream using `flatMapLatest`; resubmitting the same query starts a new generation. `cachedIn(viewModelScope)` retains loaded pages while the ViewModel survives, including navigation to article details and back.

The Retrofit endpoint remains `GET https://newsapi.org/v2/everything` with `q`, `page`, `pageSize=50`, and `sortBy=publishedAt`. Paging starts at page 1 and loads subsequent pages as the list approaches its end. Both initialLoadSize and HTTP pageSize are 50: a larger Paging load hint must not change the page-number API's offsets. Placeholders are disabled.

The unfiltered response and `totalResults` determine the next page. Discarding invalid DTOs without a URL must not end pagination prematurely. An empty server page ends loading even when totalResults is stale. API quotas and plan limits still apply. New articles may shift page-number based results; the list uses index identity to tolerate repeated URLs.

`NewsUiState` holds input and whether a search was submitted. Articles travel separately as `Flow<PagingData<Article>>`; `NewsAdapter` collects them as `LazyPagingItems`. Refresh and append have separate loading/error states. A failed append retains loaded articles and provides Retry at the list end. Retry repeats failed page loads; another Search starts a fresh search. Known errors are localized through Shared's `userMessageOr`; technical messages are never displayed. Cancellation propagates.

The original single-page `search` method remains for explicit requests and the inherited network-contract/live tests. The UI uses only `searchPaged`. Paging dependencies are declared locally, leaving Shared, build-logic and the central version catalog unchanged.

## Three different kinds of storage

| Mechanism | Stored data | Lifetime |
| --- | --- | --- |
| Paging `cachedIn` | Loaded result pages | ViewModel lifetime |
| Coil MemoryCache | Decoded article images | Bounded memory; 20% of app memory |
| Coil DiskCache | Downloaded image files | Up to 100 MiB in app cacheDir/news_images |
| Room | Articles explicitly saved by the user | Persistent local database |

`MainApplication` implements `SingletonImageLoader.Factory`. Every existing AsyncImage shares one loader and both image caches; cards need no per-item loader. Coil uses its own image client, so the NewsAPI key is never forwarded to unrelated image hosts. Coil's standard cache policies remain active. This does not add a JSON/HTTP cache or an offline news feed. Android may clear cache files, and cache eviction is independent of deleting saved Room articles. See [Coil caching](https://coil-kt.github.io/coil/image_loaders/).

## API key and network

Set `NEWS_API_KEY` as a Gradle property or in project-local `local.properties`. Repository-root local.properties remains a fallback. Existing Gradle links and local configuration are preserved. Do not commit credentials.

Gradle generates BuildConfig.NEWS_API_KEY; Shared's ApiKeyInterceptor adds X-Api-Key to NewsAPI requests. Shared supplies Retrofit, Kotlinx Serialization, connection checks, logging with header redaction, and NetworkExceptionMapper. The public API selects ConnectionPolicy.INTERNET. HTTP status and cause remain available for diagnosis; UI text is resolved through IStringProvider.

Room, local article repositories, detail screens, and saved-article effects are inherited. Room is not a cache of remote search pages; no RemoteMediator is needed.

## Verification

Run from this directory:

```bash
./gradlew projects
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew compileDebugAndroidTestKotlin
```

Unit tests cover fixed page sizes, next/refresh keys, filtered/empty pages, cancellation and original causes, full scrolling across pages, repeated searches, caching across collection, localized errors, and unchanged navigation/local persistence. NewsImageCacheTest uses a local HTTP server to verify NETWORK → MEMORY_CACHE → DISK with one image request and no API-key header. No real NewsAPI request is needed for unit tests.

The inherited opt-in live test still checks the single-page Retrofit/authentication contract. It requires a device, internet access and API quota and is not part of the unit-test run:

```bash
./gradlew connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=de.rogallab.mobile.data.remote.NewsApiLiveIntegrationTest \
  -Pandroid.testInstrumentationRunnerArguments.runNewsApiLiveTests=true
```

## Learning objectives

- Compare A5_11's one-page result with PagingSource, Pager, PagingData and LoadState.
- Separate editable text, submitted queries, list generations, state and effects.
- Retry a failed append without losing previously loaded content.
- Distinguish page caching, image caching, and persistent user-selected articles.
- Reuse Shared localization and preserve technical causes without exposing diagnostic messages.
