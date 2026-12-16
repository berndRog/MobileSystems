# Quellenverzeichnis Retrofit

Stand: AP 11.9k. Die Prüfsummen stehen bei den Kopien in [CodeExamples](CodeExamples.md).

## Produktivcode

| Projekt | Datei | Lernziel |
|---|---|---|
| A5_10 | [data/remote/IPersonWebservice.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/remote/IPersonWebservice.kt) | REST-Endpunkte als suspend-Funktionen beschreiben. |
| A5_10 | [data/remote/IImageWebservice.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/remote/IImageWebservice.kt) | Eine Datei als Multipart hochladen. |
| A5_10 | [data/remote/dtos/PersonDto.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/remote/dtos/PersonDto.kt) | Das JSON der API von der Domain trennen. |
| A5_10 | [data/remote/dtos/ImageUrlDto.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/remote/dtos/ImageUrlDto.kt) | Die Antwort der API auf einen Upload lesen. |
| A5_10 | [data/remote/ImageRequestPart.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/remote/ImageRequestPart.kt) | Aus einem Dateipfad einen Teil des Requests erzeugen. |
| A5_10 | [domain/repositories/IPersonRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/repositories/IPersonRepository.kt) | Den Vertrag für Result und Cancellation lesen. |
| A5_10 | [data/repositories/PersonRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt) | HTTP-Fehler in ein Result umwandeln und HTTP 404 deuten. |
| A5_10 | [domain/repositories/IImageRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/repositories/IImageRepository.kt) | Den Upload ohne Retrofit-Typen beschreiben. |
| A5_10 | [data/repositories/ImageRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/repositories/ImageRepository.kt) | Den Upload vor der Domain verbergen. |
| A5_10 | [domain/usecases/PersonUcSave.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcSave.kt) | Zwei Requests in fester Reihenfolge koordinieren. |
| A5_10 | [domain/usecases/ImagePathExtensions.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/usecases/ImagePathExtensions.kt) | Eine Regel an einer Stelle ausdrücken. |
| A5_10 | [domain/readmodels/IPersonReadModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/readmodels/IPersonReadModel.kt) | Einen einmaligen Abruf beschreiben. |
| A5_10 | [data/readmodels/PersonReadModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt) | Ein GET direkt auf PersonListItem abbilden. |
| A5_10 | [data/mapping/mappings.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/mapping/mappings.kt) | Modelle der Schichten ineinander umwandeln. |
| A5_10 | [ui/people/list/PeopleIntent.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleIntent.kt) | Laden, Wiederholen und fachliche Aktionen unterscheiden. |
| A5_10 | [ui/people/list/PeopleUiState.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleUiState.kt) | Liste, Ladeanzeige und Ladefehler in einem Zustand halten. |
| A5_10 | [ui/people/list/PeopleViewModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt) | Über das Neuladen entscheiden und Fehler behandeln. |
| A5_10 | [ui/people/list/comp/PeopleAdapter.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt) | Beim Aktivieren laden und die alte Liste sichtbar halten. |
| A5_10 | [ui/people/create_detail/PersonViewModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt) | Den Use Case aufrufen und das Ergebnis verarbeiten. |
| A5_10 | [ui/people/create_detail/comp/PersonAdapter.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt) | Effects an AppNavigation weitergeben. Der Code ist derselbe wie in A5_01. |
| A5_10 | [ui/navigation/comp/AppNavigation.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt) | Navigation, ViewModels und Snackbar verbinden. Der Code ist derselbe wie in A5_01. |
| A5_10 | [di/appModules.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/di/appModules.kt) | Webservices, Repositories und Use Case mit Koin verbinden. |
| A5_10 | [data/remote/SeedApi.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/remote/SeedApi.kt) | Beispieldaten über denselben Use Case anlegen. |
| A5_10 | [MainApplication.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/MainApplication.kt) | Das Seeding im Scope der Application starten. |
| A5_10 | [ui/MainActivity.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/MainActivity.kt) | Mit join auf einen Job warten. |
| Shared | [shared/domain/utilities/resultOf.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/domain/utilities/resultOf.kt) | Exceptions in ein Result umwandeln und Cancellation weiterwerfen. |
| Shared | [shared/data/network/NetworkExceptionMapper.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/NetworkExceptionMapper.kt) | Technische Fehler und HTTP-Status unterscheiden. |
| Shared | [shared/ui/effects/EffectDispatcher.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcher.kt) | Meldungen und Effects aus dem ViewModel senden. |
| A5_10 | [Globals.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/Globals.kt) | Die Basis-URL für Emulator oder Handy wählen. |
| A5_10 | [data/remote/Seed.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/remote/Seed.kt) | Reproduzierbare Beispieldaten erzeugen. |

## Tests

| Art | Datei | Inhalt |
|---|---|---|
| Kurs | [PersonUcSaveCourseTest.kt](../../A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/domain/usecases/PersonUcSaveCourseTest.kt) | Reihenfolge von Upload und Speichern |
| Kurs | [PersonFormMappingTest.kt](../../A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/ui/people/PersonFormMappingTest.kt) | Umwandlung zwischen Formular und Person |
| Kurs | [PersonEditorCourseTest.kt](../../A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonEditorCourseTest.kt) | Laden, Eingabe, Save und Cancel |
| Kurs | [PeopleListCourseTest.kt](../../A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/ui/people/list/PeopleListCourseTest.kt) | Laden der Liste und Wiederholen nach einem Fehler |
| Kurs | [PersonScreenCourseTest.kt](../../A5_10_PeopleRetrofit/src/androidTest/java/de/rogallab/mobile/ui/people/create_detail/PersonScreenCourseTest.kt) | Ladefehler und Retry in der Oberfläche |
| Kurs | [GalleryImageIntegrationTest.kt](../../A5_10_PeopleRetrofit/src/androidTest/java/de/rogallab/mobile/ui/people/create_detail/GalleryImageIntegrationTest.kt) | Import eines Galeriebildes |
| Kurs | [NavigationCourseTest.kt](../../A5_10_PeopleRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationCourseTest.kt) | Editor öffnen und abbrechen |
| Validierung | [PersonUcSaveValidationTest.kt](../../A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/validation/domain/usecases/PersonUcSaveValidationTest.kt) | Löschen der lokalen Datei, Wiederholung und Cancellation |
| Validierung | [WebserviceContractTest.kt](../../A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/validation/data/remote/WebserviceContractTest.kt) | Tatsächlich gesendete Requests mit MockWebServer |
| Validierung | [SeedApiTest.kt](../../A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/validation/data/remote/SeedApiTest.kt) | Leerer, gefüllter und nicht erreichbarer Server |
| Validierung | [PersonRepositoryTest.kt](../../A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/validation/data/repositories/PersonRepositoryTest.kt) | HTTP-Fehler und Cancellation |
| Validierung | [ImageRepositoryTest.kt](../../A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/validation/data/repositories/ImageRepositoryTest.kt) | Fehlende Datei und Netzwerkfehler |
| Validierung | [PersonReadModelTest.kt](../../A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/validation/data/readmodels/PersonReadModelTest.kt) | Ein GET pro Aufruf und Reihenfolge des Servers |
| Validierung | [PersonMappingsTest.kt](../../A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/validation/data/mapping/PersonMappingsTest.kt) | Server-URL und fehlendes Bild |
| Validierung | [NetworkErrorPresentationTest.kt](../../A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/validation/ui/NetworkErrorPresentationTest.kt) | Texte für Netzwerkfehler |
| Validierung | [PersonEditorValidationTest.kt](../../A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/validation/ui/people/PersonEditorValidationTest.kt) | Doppeltes Save, Cancel und Bildimport |
| Validierung | [PeopleReadValidationTest.kt](../../A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/validation/ui/people/list/PeopleReadValidationTest.kt) | Konkurrierende Abrufe und Neuladen nach dem Löschen |
| Validierung | [PeopleViewModelSwipeTest.kt](../../A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/validation/ui/people/list/PeopleViewModelSwipeTest.kt) | Rückfrage und Löschen |
| Validierung | [AppNavigationTest.kt](../../A5_10_PeopleRetrofit/src/androidTest/java/de/rogallab/mobile/validation/ui/navigation/AppNavigationTest.kt) | Save, System Back, Ladefehler und Snackbar |
| Validierung | [NavigationRestorationTest.kt](../../A5_10_PeopleRetrofit/src/androidTest/java/de/rogallab/mobile/validation/ui/navigation/NavigationRestorationTest.kt) | Wiederherstellung des Backstacks |

## Weitere Quellen

- Regeln des Projekts: [AGENTS.md](../../AGENTS.md)
- Vertrag der API: [Architekturdokument, Abschnitt 11](../00_Architecture/SimplifiedCourseArchitecture_AP11_3_4_ger.md)
- Gemeinsame Navigation: [Navigation 3](../03_Navigation3/README.md)
