# A5_11_NewsApiRetrofit

English | [Deutsch](readme511_ger.md)

## Purpose and prerequisites

This project searches news through the [News API](https://newsapi.org/docs/endpoints/everything). It stores selected articles on the device in Room. Search and collection are two tabs.

The project shows two data sources side by side: REST for the search, Room for the collection. It is smaller than [A5_10_PeopleRetrofit](../A5_10_PeopleRetrofit/readme510.md) and needs neither an editor nor use cases.

Shared provides ready-made infrastructure: Retrofit, OkHttp, Json, network error classes, effect transport, `resultOf` and navigation with tabs.

Prerequisites are A5_01 for Room, A5_10 for Retrofit, and coroutines and Flow.

## Learning objectives

- You can describe a REST endpoint with query parameters.
- You can add an API key through an interceptor.
- You can replace a running search with a new one.
- You can distinguish loading, error, no hits and list in the user interface.
- You can compare one-shot reads and reactive observation in one app.
- You can integrate two tabs with their own back stacks.

## Two data sources

| Topic | Search | Saved articles |
| --- | --- | --- |
| Source | News API | Room |
| Access | `INewsReadModel` | `IArticleRepository` |
| Result | `suspend`, one `Result` per search | `Flow`, Room reports every change |
| New data | Only with the next search | Immediately |
| Writing | Not possible | Save and delete |
| Errors | Text that fits the network error | Fixed text |

## Components

| Component | Responsibility |
| --- | --- |
| `MainApplication` | Starts Koin and sets base URL and API key |
| `INewsWebservice` | Endpoint for the search |
| `ArticleRemoteDto`, `ArticleRoomDto` | Article in JSON and in the table |
| `Article` | Article in the domain |
| `NewsReadModel` | Searches, checks the status and removes duplicate articles |
| `ArticleRepository` | Observes, saves and deletes articles in Room |
| `NewsViewModel` | Holds search text, hits, progress and error |
| `ArticlesViewModel` | Observes the collection and deletes after confirmation |
| `ArticleViewModel` | Saves the open article |
| Adapters and screens | Connect ViewModel, Android APIs and rendering |
| `AppNavigation` | Connects tabs, ViewModels and Snackbar |

There are no use cases. Searching, saving and deleting are one call each.

## Contract with the News API

`GET /v2/everything` with these parameters:

| Parameter | Value | Meaning |
| --- | --- | --- |
| `q` | Search text | Required |
| `page` | `1` | The app loads only the first page |
| `pageSize` | `20` | `Globals.pageSize` |
| `sortBy` | `publishedAt` | Latest first |
| `language` | `de` | German articles only |

The key is sent in the `X-Api-Key` header, never in the URL. `ApiKeyInterceptor` from Shared adds it to every request.

The response often has gaps. The mapping drops articles without a URL and turns empty texts into `null`. After that the app no longer has to check these cases.

## Search

1. `SearchTextChange` only changes the text in the UiState.
2. `Search` cancels a running search, clears the list and starts a request.
3. The keyboard closes so that the hits are visible.
4. A success fills the list. An error becomes `loadFailure` in the UiState.

Responses do not always arrive in the order of the requests. Without the cancellation, old hits could replace the new ones.

| State | Shown below the search field |
| --- | --- |
| `isLoading` | Progress indicator |
| `loadFailure` | Error text with "Try again" |
| `hasSearched` and no articles | "No articles found." |
| Articles available | List |
| No search yet | Nothing |

"Try again" searches with the text that is currently in the search field. An empty search text only leads to a short message. During the new search the error text stays. The button is disabled and shows a small spinner. A second click therefore starts no second request.

## Saved articles

The URL is the primary key. Saving an article again replaces the existing row. Room emits a new list after every write.

**Delete:** swipe → `RequestRemove` → Snackbar with action → `ConfirmRemove` → `_repository.remove(url)`. The question names the title of the article.

## Article view

A `WebView` shows the web page of the article. `AndroidView` integrates it into Compose. Both tabs open the same view. The save button appears only if the article comes from the search.

The `ArticleKey` contains the whole article and not just an id. The News API cannot return a single article again.

## Navigation with tabs

Each tab has its own back stack. An open article stays open when the tab changes, and so do the search and its hits.

System Back first goes back within the selected tab, then to the first tab, and only from there out of the app.

The technical part and its tests are in Shared. The [teaching materials on navigation](../TeachingMaterials/03_Navigation3/README.md) (in German) explain more.

## Getting started

**1. Get a key.** [newsapi.org](https://newsapi.org/) offers a free key for developers. The number of requests per day is limited.

**2. Enter the key.** In `A5_11_NewsApiRetrofit/local.properties`:

```properties
NEWS_API_KEY=your_key_here
```

This file does not belong in the repository. The `local.properties` in the root folder is an alternative.

**3. Start the app.** The device or emulator needs an internet connection.

Gradle writes the key to `BuildConfig`. It is therefore part of every APK and can be extracted. This is acceptable for a teaching example. A real app calls the external API through its own server.

**Follow the requests:** The Logcat filter `package:mine tag:OkHttp` shows method, URL, status and size. To see JSON, temporarily set the level in Shared to `BODY`. The logger masks the key. The file `Api.http` sends a search directly from the IDE. Enter your key there only temporarily.

## Deliberately accepted limitations

- **One page only.** The app loads at most 20 articles. [A5_12_NewsApiPagingRetrofit](../A5_12_NewsApiPagingRetrofit/readme512.md) shows further pages.
- **Saved articles need internet access.** Room contains only the data from the search, not the web page.
- **Articles with `http://` do not open.** Android requires encrypted connections. Most news sites use `https://`.
- **Errors of the web page** are shown by the WebView itself.

## Tests

| Area | Content |
| --- | --- |
| Course tests | Search, saved articles, read model, DAO and repository |
| `validation` packages | Error cases, cancellation, network messages, navigation, keyboard, Snackbar and state restoration |
| `WebserviceContractTest` | Uses a MockWebServer to check which requests the app really sends |
| `NewsApiIntegrationTest` | Checks the Koin bindings and a search with fixed responses (HTTP 200 and 401): header, query, mapping and error message |
| `KoinSetupTest` | Starts Koin with the modules of `MainApplication` and resolves every ViewModel; a missing definition fails the test |

All tests run without a key and without internet access.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

You check the real News API by hand, in the app or with `Api.http`.

## Learning path

1. Compare `INewsReadModel` and `IArticleRepository`. Why does only one of them return a Flow?
2. Trace a search from the text field to the list.
3. Search for two terms in quick succession. What prevents old hits from appearing?
4. Turn on airplane mode and search. Trace the error to the text in the user interface.
5. Compare `ArticleRemoteDto`, `Article` and `ArticleRoomDto`.
6. Save an article and change the tab. Why is the list already up to date?
7. Open an article in each tab. Describe both back stacks and the way of System Back.
8. Where is the API key stored, and where must it not be stored?
