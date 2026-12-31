# A5_13_UsedCarsRetrofit

English | [Deutsch](readme513_ger.md)

## Goal and prerequisites

The project combines two known projects. The user interface, the three editors and the navigation come from [A5_02_UsedCarsRoom3](../A5_02_UsedCarsRoom3/readme502.md). Data access over HTTP, image upload and reloading the lists come from [A5_10_PeopleRetrofit](../A5_10_PeopleRetrofit/readme510.md). Instead of Room, the `UsedCarsApi` stores people, cars and test drives.

Only three topics are new:

1. **Upload several images**, then save the car with all URLs.
2. **Finished lists from the server.** In A5_02 the SQL in the DAO joins the tables. Here the server does this. Each list needs exactly one request.
3. **The server checks a business rule.** If a car is already booked, it rejects the request. The app understands the rejection and names the next free time.

A5_02 and A5_10 are prerequisites.

## Learning goals

- You can upload several images one after another and then save a record with all URLs.
- You can explain why a JOIN belongs on the server and not in the app.
- You can translate a business rejection from the server into a domain exception.
- You can decide which rule the app checks and which the server checks.

## Differences from A5_02 and A5_10

| Topic | A5_02 with Room | A5_13 with REST |
| --- | --- | --- |
| Data source | DAOs and a database | Web services and the `UsedCarsApi` |
| Lists | Flow with a JOIN in the DAO | One request for finished rows from the server |
| Reloading | Room reports every change | When the list becomes active and after a delete |
| Saving a car | One write | Upload the images, then the car, coordinated by `CarUcSave` |
| 30 minutes between test drives | `TDriveUcSave` in the app | Only the server |
| Start in the future | Not checked | Only the server |
| Deleting with references | Room rejects it (`RESTRICT`) | The server rejects it with HTTP 409 |
| Sample data | When the database is created | When the app starts and the server is empty |

Compared with A5_10, cars and test drives are added. People work as they do there.

## Components

| Component | Task |
| --- | --- |
| `IPersonWebservice`, `ICarWebservice`, `ITDriveWebservice`, `IImageWebservice` | Endpoints of the API |
| DTOs in `data/remote/dtos` | JSON of the API |
| `PersonRepository`, `CarRepository`, `TDriveRepository` | Read and write single records, one request per call |
| `ImageRepository` | Uploads an image and returns its URL |
| `PersonReadModel`, `CarReadModel`, `TDriveReadModel` | Load lists and selection lists, one request per call |
| `PersonUcSave`, `CarUcSave` | Upload new images and then save the record |
| `SeedApi`, `Seed` | Create sample data on an empty server |
| ViewModels, adapters, screens, `AppNavigation` | As in A5_02, plus reloading and network errors as in A5_10 |

## Contract with the UsedCarsApi

All paths start with `/usedcarsapi/v1`.

| Request | Purpose | Success | Business error |
| --- | --- | --- | --- |
| `POST /images` | Upload an image, multipart field `file` | `201` with `imageUrl` | `400` for a wrong format |
| `GET /people`, `/people/{id}` | People | `200` | |
| `GET /people/count` | Count for the seeding | `200` | |
| `GET /people/{id}/cars` | Cars of a seller | `200` | |
| `POST /people`, `PUT /people/{id}` | Save a person | `201`, `200` | |
| `DELETE /people/{id}` | Delete a person | `204` | `409` `person.has_relations` |
| `GET /cars`, `/cars/{id}` | Cars | `200` | |
| `GET /cars/list-items` | Finished rows of the car list | `200` | |
| `POST /cars`, `PUT /cars/{id}` | Save a car | `201`, `200` | |
| `DELETE /cars/{id}` | Delete a car | `204` | `409` `car.has_test_drives` |
| `GET /tdrives/{id}` | One test drive | `200` | |
| `GET /tdrives/list-items` | Finished rows of the test drives | `200` | |
| `POST /tdrives`, `PUT /tdrives/{id}` | Save a test drive | `201`, `200` | `400` `tdrive.start_in_past`, `409` `tdrive.car_booked` with `freeFrom` |
| `DELETE /tdrives/{id}` | Delete a test drive | `204` | |

PUT replaces the whole record. The app therefore always sends all image URLs, including unchanged ones. The order of `imageUrls` is kept, and the first URL is the main image.

Errors arrive as `application/problem+json` with the field `code`. The start of a test drive is a UTC time with `Z`.

## Saving a car with several images

The image list in the form holds two kinds of entries: URLs from the server and paths of new local files. `CarUcSave` works like this:

1. Upload the local images one after another. URLs stay as they are.
2. Save the car with all URLs in the original order.
3. After success, delete the local files.

If an upload fails, no request for the car follows. The form and the local files are kept. A new attempt uploads all local images again. Images uploaded before then remain unused on the server.

## Lists from the server

The car list shows the car, its main image and its seller. The test drive list shows the names of driver and car. These values come from several tables.

The app could load all cars and all people and join them itself. It would then transfer complete collections just to show one list. The server has the data and knows the relations. Under `list-items` it returns exactly the rows of the list. The `CarReadModel` sends a single request for this.

As in A5_10, a list reloads when it becomes active and after a delete. While reloading, the previous list stays visible. After a load error, the message stays visible during "Try again" as well. Only a successful request replaces it with the list.

In all three tabs the screen shows the loading indicator, the load failure and Retry, as in A5_02. The large indicator appears only while the list is empty. While a request is running, "Try again" is disabled and shows a small spinner. Swiping right opens the editor, tapping a card opens nothing. Swiping left asks in the Snackbar. Only its action sends `DELETE`.

## Rules checked by the server

The start times of two test drives of the same car lie more than 30 minutes apart. In A5_02 the use case `TDriveUcSave` checks this in the app. With REST, the app only knows its own state. Another device may have booked in the meantime. That is why only the server checks it here.

If the server rejects a booking, it answers with HTTP 409:

```json
{ "status": 409, "code": "tdrive.car_booked", "freeFrom": "2026-10-20T15:31:00Z" }
```

`TDriveRepository` recognises this case by its `code` and throws a `CarAlreadyBookedException`. The `TDriveViewModel` shows it as in A5_02: "The car is already booked at this time. It is available from …". Other 409 errors, such as a duplicate ID, remain ordinary errors.

The second rule: a planned test drive starts in the future. The server's clock decides, and it is the same for all devices. When a test drive is changed, the server checks this only if the start changes. A past drive can therefore still be completed. Completed test drives may lie in the past.

If a test drive breaks this rule, the server answers with HTTP 400 and the code `tdrive.start_in_past`. `TDriveRepository` then throws a `StartInPastException`. The `TDriveViewModel` shows "The start must be in the future.". So that the default already fits, a new test drive is prefilled with the next full hour (`nextFullHour`).

The server also decides about deletes. If a person has cars or test drives, or a car has test drives, it rejects the delete with 409. The app does not check this beforehand. It shows a suitable message.

## Editors and navigation

The three editors with their own modes, the tabs with their own back stacks and opening a car from a person match A5_02. They are explained in the [guide to A5_02](../A5_02_UsedCarsRoom3/readme502.md). The only new part is that uploads and requests run during `Saving`.

## Running the app

**1. Start the UsedCarsApi.** It is a separate project. In the folder `UsedCars`:

```bash
dotnet run --project UsedCarsApi --launch-profile http
curl http://127.0.0.1:5082/usedcarsapi/v1/people/count
```

The expected line is `Now listening on: http://0.0.0.0:5082`.

**2. Choose the connection.** `Globals.baseUrl` sets the address.

| Device | `baseUrl` | Preparation |
| --- | --- | --- |
| Emulator or phone on a USB cable | `http://127.0.0.1:5082/` | `adb reverse tcp:5082 tcp:5082` |
| Phone in the same Wi-Fi | `http://<IP of the computer>:5082/` | Allow port 5082 in the computer's firewall |

**3. Start the app.** If the server is empty, the app creates sample data: 26 people, 7 cars with images and 3 test drives. The test drives are relative to the current day: two planned ones tomorrow and the day after, a completed one yesterday. The first start takes a few seconds.

The web client in the folder `UsedCars` can create the same sample data. Both apps then show the same data.

For a fresh start, stop the API and delete `UsedCarsApi.db` with its `-wal` and `-shm` files and the folder `App_Data/images`.

## Accepted limitations

- **Images without references stay on the server**, for example after a failed save or after an image was removed.
- **An interrupted seeding is not continued.** Afterwards the server is no longer empty.
- **Changes made on other devices** appear only with the next request.
- **Two simultaneous bookings** of the same car can, in rare cases, both be accepted. The simple check is sufficient for this teaching project.
- **Message when the API is stopped:** With `adb reverse` the app shows "Network request failed" instead of "Server unreachable". The device reaches the forwarding but gets no answer. If you remove the forwarding with `adb reverse --remove tcp:5082` instead, the error appears only after restarting the app. OkHttp keeps using open connections.

## Tests

| Area | Content |
| --- | --- |
| Course tests | `CarUcSave`, read models with one request, `TDriveRepository` with 400 and 409, editors for person, car and test drive |
| `validation` packages | People as in A5_10, list screens with loading indicator and Retry, mapping, name length, network errors, seeding, navigation and state restoration |
| `WebserviceContractTest` | Checks with fixed replies which requests the app actually sends |
| `KoinSetupTest` | Starts Koin with the modules of `MainApplication` and resolves every ViewModel; a missing definition fails the test |

No test needs the running API. The Android tests start the app without seeding.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Learning path

1. Compare the `CarReadModel` with the one in A5_02. Where is the JOIN here?
2. Follow a new car with two local images and one server URL through `CarUcSave`. Which requests are sent, and in which order?
3. Stop the API and save a car with a new image. What is kept?
4. Book the same car at 15:00 and at 15:10. Read the server's answer in Logcat (`package:mine tag:OkHttp`).
5. Explain why `TDriveUcSave` from A5_02 is missing here.
6. Change a person in the web client. When does the Android app show the change?

Further explanations are in the [teaching materials on Retrofit](../TeachingMaterials/05_Retrofit/README.md) and in the [comparison of Room and Retrofit](../TeachingMaterials/11_ArchitectureComparison/RoomVsRetrofit.md).
