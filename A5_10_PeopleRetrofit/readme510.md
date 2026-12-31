# A5_10_PeopleRetrofit

English | [Deutsch](readme510_ger.md)

## Purpose and prerequisites

This project stores people and their images on a server. It uses Retrofit and the `PeopleApi`. User interface, navigation and MVI are the same as in [A5_01_PeopleRoom3](../A5_01_PeopleRoom3/readme501.md). Comparing both projects shows only the differences between Room and REST.

Shared provides ready-made infrastructure: Retrofit, OkHttp, Json, network error classes, image storage, pickers, effect transport, `resultOf` and navigation.

Prerequisites are A5_01, basic HTTP and JSON, and coroutines.

## Learning objectives

- You can describe REST endpoints as suspend functions with Retrofit.
- You can distinguish a one-shot read from a Flow from Room.
- You can upload an image as multipart.
- You can explain why the upload comes before saving the person.
- You can explain when a use case is useful.
- You can turn HTTP errors into a `Result` and a suitable message.

## Differences from A5_01

| Topic | A5_01 with Room | A5_10 with REST |
| --- | --- | --- |
| Data source | DAO | Web service |
| List | Flow, Room reports every change | One GET per read |
| Reload | Not needed | When the list becomes active and after a delete |
| Save | One write, no use case | Upload and person, coordinated by `PersonUcSave` |
| `imagePath` | Path of a local file | Local path before the save, server URL afterwards |
| Errors | Fixed text | Text that fits the network error |
| Delays | Artificial, to make loading visible | None |
| Sample data | When the database is created | At app start, if the server is empty |

## Components

| Component | Responsibility |
| --- | --- |
| `MainApplication` | Starts Koin and the seeding |
| `MainActivity` | Waits for the seeding, then shows the navigation |
| `IPersonWebservice` | Endpoints for people |
| `IImageWebservice` | Endpoint for the image upload |
| `PersonDto`, `ImageUrlDto` | JSON of the API |
| `PersonRepository` | Loads and writes single people, one request per call |
| `ImageRepository` | Uploads an image and returns the URL |
| `PersonReadModel` | Loads the list once per call |
| `PersonUcSave` | Uploads a new image, then saves the person |
| `SeedApi`, `Seed` | Create sample data on an empty server |
| `PersonViewModel` | Controls loading, input, image import, Save and Cancel |
| `PeopleViewModel` | Loads the list and deletes after confirmation |
| Adapters, screens, `AppNavigation` | As in A5_01 |

## Contract with the PeopleApi

All paths start with `/peopleapi/v1`.

| Request | Purpose | Success |
| --- | --- | --- |
| `GET /people` | All people, sorted by last name and first name | `200` |
| `GET /people/count` | Number of people | `200` |
| `GET /people/{id}` | One person | `200` |
| `POST /people` | Create a person | `201` |
| `PUT /people/{id}` | Replace a person completely | `200` |
| `DELETE /people/{id}` | Delete a person | `204` |
| `POST /images` | Upload an image, multipart field `file` | `201` with `imageUrl` |
| `GET /images/{fileName}` | Load an image | `200` |

Coil loads the image directly from the URL, so `IImageWebservice` does not contain `GET /images`.

PUT replaces the whole person. Even an unchanged image belongs in the request. If `imageUrl` is missing or `null`, the person has no image afterwards. `Json` from Shared omits `null` values, so the app needs no special code for "no image".

## Saving with an image

`PersonUcSave` keeps the order in one place:

1. Upload a new local image. The API returns a URL.
2. Save the person with this URL.
3. Delete the local file after success.

| Case | Requests |
| --- | --- |
| New person with an image | `POST /images`, then `POST /people` |
| New image for an existing person | `POST /images`, then `PUT /people/{id}` |
| Only the name changes | `PUT` with the previous URL |
| Remove the image | `PUT` without `imageUrl` |

If the upload fails, no person request follows and the server stays unchanged. If only saving the person fails, the uploaded image stays on the server without a reference. In both cases the form and the local file are kept, and the user can save again.

In A5_01 one repository call is enough. Here two requests belong together and their order matters. That is why there is a use case.

## List

The `PeopleAdapter` sends `Read` as soon as the list becomes active. This happens at the start and after returning from the editor. After a delete the ViewModel reloads the list itself.

A new read cancels the running one. During a reload the previous list stays visible and keeps its scroll position. The large progress indicator appears only while the list is empty. A load failure is part of the UiState. "Try again" starts a new read.

The app sees changes made by another device only with the next read.

The `PeopleScreen` shows the loading indicator, the load failure and Retry as in A5_01. While a read is running, "Try again" is disabled and shows a small spinner. The failure text stays visible.

**Open:** swiping right opens the editor. Tapping a card opens nothing. **Delete:** swiping left asks in the Snackbar. Only its action sends `DELETE`.

## Errors

| Result | Meaning |
| --- | --- |
| `Result.success(person)` | The server returned the person |
| `Result.success(null)` | The server does not know this id (HTTP 404) |
| `Result.failure(…)` | The request failed |

`resultOf` catches the exception. The `NetworkExceptionMapper` classifies it, for example as a timeout or as an HTTP error with its status code. `userMessageOr` selects the text for the user interface. A `CancellationException` is always rethrown.

## Editor and navigation

`EditorMode`, intents, effects, adapter, screen and `AppNavigation` match A5_01. The explanations are in the [guide to A5_01](../A5_01_PeopleRoom3/readme501.md). During `Saving` this project runs the upload and the save. For the user both are one operation.

## Getting started

**1. Start the PeopleApi.** It is a separate project. In the `PeopleApi` folder:

```bash
dotnet run --project PeopleApi/PeopleApi.csproj
curl http://127.0.0.1:5081/peopleapi/v1/people/count
```

**2. Choose the connection.** `Globals.baseUrl` sets the address.

| Device | `baseUrl` | Preparation |
| --- | --- | --- |
| Emulator | `http://127.0.0.1:5081/` | `adb reverse tcp:5081 tcp:5081` |
| Phone in the same Wi-Fi | `http://<IP of the computer>:5081/` | Allow port 5081 in the firewall of the computer |

Run `adb reverse` again after restarting the emulator. The manifest allows unencrypted HTTP for this teaching example.

**3. Start the app.** If the server is empty, the app creates 26 sample people. This takes a few seconds at the first start. A progress indicator is shown in the meantime.

To start over, stop the API. Then delete `PeopleApi.db` including its `-wal` and `-shm` files, and the folder `App_Data/images`.

**Follow the requests:** The Logcat filter `package:mine tag:OkHttp` shows method, URL, status and size. To see JSON, temporarily set the level in Shared to `BODY`. An upload then logs the image data as well.

## Deliberately accepted limitations

- **Images without a reference stay on the server.** This applies after replacing or removing an image, after deleting a person and after a failed save. A real application would have to clean them up.
- **Local files stay after Cancel.** Only a successful save deletes the uploaded file.
- **An interrupted request can have an unclear outcome.** If the connection breaks during a save, the server may already have stored the person. The list shows the actual state after the next read.
- **An interrupted seeding is not continued.** The server is no longer empty afterwards.
- **Large images and other formats:** The API accepts JPEG, PNG and WebP up to 20 MiB. It rejects everything else with HTTP 400.
- **Message while the API is stopped:** With `adb reverse` the app reports a failed network request instead of an unreachable server. The emulator can connect but receives no response.

## Tests

| Area | Content |
| --- | --- |
| Course tests | Form, `PersonUcSave`, editor, list, Compose, image import and navigation |
| `validation` packages | Mapping, delete question in German and English, name length limit, loading indicator and Retry in the `PeopleScreen`, order and failures while saving, cancellation, seeding, network messages, navigation and state restoration |
| `WebserviceContractTest` | Uses a MockWebServer to check which requests the app really sends |
| `KoinSetupTest` | Starts Koin with the modules of `MainApplication` and resolves every ViewModel; a missing definition fails the test |

No test needs the running API. Stop the API before the Android tests anyway. They start the app and with it the seeding.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Learning path

1. Compare `IPersonDao` from A5_01 with `IPersonWebservice`.
2. Compare `PersonReadModel` in both projects. What is missing here, and who takes over?
3. Trace a new image from the picker through `PersonUcSave` to the URL in the list.
4. Predict the requests for each case in "Saving with an image". Check your answer in Logcat.
5. Stop the API and save. Explain what is kept.
6. Explain why A5_01 needs no use case and A5_10 needs one.
7. Change a person with `People.http` of the PeopleApi. When does the app see the change?

Further explanations are in the [teaching materials on Retrofit](../TeachingMaterials/05_Retrofit/README.md) and in the [comparison of Room and Retrofit](../TeachingMaterials/11_ArchitectureComparison/RoomVsRetrofit.md).
