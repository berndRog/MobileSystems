# A5_12_NewsApiPagingRetrofit

English | [Deutsch](readme512_ger.md)

## Purpose and prerequisites

This project extends [A5_11_NewsApiRetrofit](../A5_11_NewsApiRetrofit/readme511.md). There, a search loads at most 20 articles. Here, the list loads more pages while the user scrolls. The library [Paging 3](https://developer.android.com/topic/libraries/architecture/paging/v3-overview) takes care of this.

A cache for the article images is added as well.

Everything else is the same as in A5_11: saved articles in Room, article view and two tabs. 31 of 41 Kotlin files contain the same code.

Prerequisites are A5_11 as well as `flatMapLatest` and `LazyColumn`.

## Learning objectives

- You can write a `PagingSource` for an API with page numbers.
- You can distinguish the tasks of `Pager`, `PagingSource` and `PagingData`.
- You can show `refresh` and `append` differently in the user interface.
- You can retry a failed page without losing the hits.
- You can explain the purpose of `cachedIn`.
- You can distinguish page cache, image cache and database.

## What is different from A5_11?

| Topic | A5_11 | A5_12 |
| --- | --- | --- |
| Hits per search | At most 20 | At most 100, in pages of 20 |
| `INewsReadModel` | `search()`, `suspend` with `Result` | `searchPaged()`, `Flow<PagingData<Article>>` |
| Hits | In `NewsUiState` | Separate Flow `articles` in the ViewModel |
| Progress and errors | `isLoading`, `loadFailure` | `LoadState` from Paging |
| Ending the old search | `_searchJob?.cancel()` | `flatMapLatest` |
| Retry | Intent `RetryLoad`, searches again | `articles.retry()`, repeats only the failed page |
| Duplicate articles | The read model removes them | Remain in the list, the key is the position |
| Images | Coil defaults | Own `ImageLoader` with fixed limits |

## Components

This table lists only the classes that differ from A5_11.

| Component | Responsibility |
| --- | --- |
| `NewsPagingSource` | Loads one page and names the next one |
| `NewsReadModel` | Sets up the `Pager` |
| `NewsViewModel` | Starts a search and keeps the loaded pages |
| `NewsUiState` | Search text and `hasSearched` |
| `NewsAdapter` | Collects `PagingData` as `LazyPagingItems` |
| `NewsScreen` | Shows hits and load state |
| `MainApplication` | Starts Koin and sets up the image cache |

## The way of a search

`NewsScreen` → `NewsViewModel` → `NewsReadModel` → `Pager` → `NewsPagingSource` → `INewsWebservice`

1. `SearchTextChanged` only changes the text in the UiState.
2. `Search` sets `query` in the ViewModel. The keyboard closes.
3. `flatMapLatest` ends the old search and starts a new one.
4. Paging calls `load()` for page 1.
5. Five articles before the end of the list, Paging calls `load()` for the next page.

The same text can be searched again. `SearchQuery` contains a number for this purpose, which increases with every search.

## Loading pages

| Setting | Value | Reason |
| --- | --- | --- |
| `pageSize` | 20 | Size of one page of the API |
| `initialLoadSize` | 20 | The default would be three times as much. The page numbers would no longer fit. |
| `prefetchDistance` | 5 | The next page is usually there before the user needs it |
| `maxResults` | 100 | The free access does not return more |

The end is reached when the response is empty or all available hits are loaded. The response **before** the mapping counts. The mapping drops articles without a URL. Counting afterwards would end the list too early.

## What appears below the search field

`refresh` belongs to the first page, `append` to every further one.

| State | Shown |
| --- | --- |
| No search yet | Nothing |
| `refresh` is loading | Progress indicator, no old hits |
| `refresh` failed | Error text with "Try again" |
| Finished, no articles | "No articles found." |
| Finished, with articles | List |
| `append` is loading | List with a progress indicator at the end |
| `append` failed | List with error text and "Try again" at the end |

Paging itself keeps the old hits until the new ones arrive. The screen therefore has to hide them.

## Caches and database

| Storage | Content | Lifetime |
| --- | --- | --- |
| `cachedIn` | Loaded pages | As long as the ViewModel lives |
| Coil memory cache | Decoded images, up to 20 % of the app memory | As long as the app runs |
| Coil disk cache | Image files, up to 100 MiB | Until Coil or Android removes them |
| Room | Saved articles | Until the user deletes them |

`cachedIn` keeps hits and scroll position when the user opens an article or changes the tab. The app sends no new request for this.

Coil loads images with its own HTTP client. The API key therefore never reaches the image servers.

**Watch the cache:** Start the app as a debug build. For every image, Coil writes to Logcat whether it comes from memory, from disk or from the network.

## Getting started

**1. Get a key.** [newsapi.org](https://newsapi.org/) offers a free key for developers. The number of requests per day is limited.

**2. Enter the key.** In `A5_12_NewsApiPagingRetrofit/local.properties`:

```properties
NEWS_API_KEY=your_key_here
```

This file does not belong in the repository. The `local.properties` in the root folder is an alternative.

**3. Start the app.** The device or emulator needs an internet connection.

Gradle writes the key to `BuildConfig`. It is therefore part of every APK and can be extracted. This is acceptable for a teaching example. A real app calls the external API through its own server.

**Follow the requests:** The Logcat filter `package:mine tag:OkHttp` shows method, URL, status and size. To see JSON, temporarily set the level in Shared to `BODY`. The logger masks the key.

## Deliberately accepted limitations

- **At most 100 hits.** This is the limit of the free access.
- **Every page costs one request.** Scrolling also uses up the daily quota.
- **An article can appear twice.** If news arrives while the user scrolls, the pages shift. The list therefore uses the position as key and not the URL.
- **Paging is part of the domain.** `INewsReadModel` returns `PagingData`. An own type would have to rebuild pages, load state and retry.
- **Loaded pages are lost** if Android stops the process. Navigation is restored, the search is not.
- **Saved articles need internet access.** Room contains only the data from the search. Images from the cache are not guaranteed.

## Tests

| Area | Content |
| --- | --- |
| Course tests | `PagingSource`, search, saved articles, DAO, repository and image cache |
| `validation` packages | Error cases, cancellation, network messages, navigation, keyboard, Snackbar and state restoration |
| `NewsPagingScreenTest` | Loading, errors, no hits, appending and retry with a real `Pager` and a controlled webservice |
| `WebserviceContractTest` | Uses a MockWebServer to check which requests the app really sends |
| `NewsApiLiveIntegrationTest` | Calls the real News API, only on request |

All tests except the live test run without a key and without internet access.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

The live test needs a valid key:

```bash
./gradlew :connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=de.rogallab.mobile.data.remote.NewsApiLiveIntegrationTest \
  -Pandroid.testInstrumentationRunnerArguments.runNewsApiLiveTests=true
```

## Learning path

1. Compare `NewsReadModel` in A5_11 and A5_12. Which tasks has Paging taken over?
2. Read `NewsPagingSource.load()`. Where does the number of the next page come from, and when is it `null`?
3. Open Logcat with the filter `package:mine tag:OkHttp`. Scroll and watch `page=1`, `page=2`, …
4. Search, scroll far down and open an article. Go back. Why is there no new request?
5. Turn on airplane mode and turn off Wi-Fi. Continue scrolling. Compare the display with a new search without a network.
6. Why are hits and load state not part of `NewsUiState`?
7. Temporarily remove `cachedIn` and repeat step 4. What changes?
8. Read `NewsPagingScreenTest`. How does the test hold a page to check the loading state?
