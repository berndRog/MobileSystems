package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonListItem
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.data.remote.dtos.PersonDto
import de.rogallab.mobile.data.repositories.PersonSnapshotStore
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlin.coroutines.cancellation.CancellationException

/**
 * Provides observable person list projections.
 *
 * Each new collection first loads the complete server snapshot.
 * After a successful refresh, it observes the shared snapshot store
 * and maps its domain entities to PersonListItems.
 *
 * Repository operations publish successful local changes to the same
 * store. These changes therefore become visible without another GET.
 *
 * A failed refresh leaves the existing snapshot unchanged, emits a
 * Result failure, and ends the collection. Retry requires a new collection.
 *
 * Changes made by other REST clients require another server refresh.
 * No polling is performed.
 */
class PersonReadModel(
   private val _webservice: IPersonWebservice,
   private val _snapshotStore: PersonSnapshotStore,
   private val _networkExceptionMapper: NetworkExceptionMapper,
   private val _dispatcherIo: CoroutineDispatcher,
) : IPersonReadModel {

   /**
    * Creates a cold flow of person list results.
    *
    * Calling this function does not execute a request.
    * Each collector starts its own refresh and then observes the store.
    */
   override fun observeListItems(): Flow<Result<List<PersonListItem>>> =
      flow {
         // refresh() returns Result<Unit>.
         // On success, getOrThrow() returns Unit and execution continues.
         // On failure, it throws the stored exception.
         // The downstream catch operator handles that exception.
         refresh().getOrThrow()

         // Forward all values from the mapped snapshot flow.
         // The StateFlow supplies its current snapshot when subscribed,
         // followed by subsequent updates. Slow collectors may skip
         // intermediate snapshots because StateFlow is conflated.
         emitAll(
            _snapshotStore.stateFlow       // StateFlow<List<Person>>
               .map { people ->            // people: List<Person>

                  // The inner List.map transforms each domain entity
                  // into the projection required by the list UI.
                  val items: List<PersonListItem> =
                     people.map(Person::toPersonListItem)

                  // The outer Flow.map wraps each projected list
                  // in a successful result.
                  Result.success(items)    // Result<List<PersonListItem>>
               }
         )                                 // Flow<Result<List<PersonListItem>>>
      }
         // Run the upstream flow block, refresh, and projection mapping
         // on the injected dispatcher. The collector keeps its own context.
         .flowOn(_dispatcherIo)

         // Handle exceptions from upstream, including refresh failures
         // rethrown by getOrThrow() and exceptions during projection mapping.
         // Exceptions thrown by the downstream collector are not handled here.
         .catch { throwable ->

            // Cancellation controls the coroutine lifecycle.
            // Never convert it into an ordinary error result.
            if (throwable is CancellationException) throw throwable

            // Publish one failure result.
            // This does not restart the upstream flow; collection then ends.
            emit(Result.failure(throwable))
         }

   /**
    * Loads and replaces the complete shared snapshot.
    *
    * Returns success after updating the store, or a mapped request failure.
    * A failed request leaves the previous snapshot unchanged.
    *
    * The resultOf helper must rethrow CancellationException.
    */
   private suspend fun refresh(): Result<Unit> =
      resultOf(
         block = {
            // Load transport objects and convert them to domain entities.
            _webservice.getAll()           // List<PersonDto>
               .map(PersonDto::toPerson)   // List<Person>
         },

         // Convert request exceptions using the shared network error mapping.
         mapException = _networkExceptionMapper::map,
      )                                    // Result<List<Person>>
         .map { people ->                  // people: List<Person>

            // Result.map executes this block only on success.
            // replace() updates the shared store and returns Unit.
            // The resulting type is therefore Result<Unit>.
            // An existing failure passes through without changing the store.
            _snapshotStore.replace(people)
         }
}

/*
 * Didaktik und Lernziele
 *
 * 1. Laden und Beobachten unterscheiden
 *
 * observeListItems() liefert einen kalten Flow.
 * Erst das Sammeln mit collect startet die Ausführung.
 * Jede neue Collection lädt zunächst den vollständigen
 * Personenbestand vom REST-Webservice.
 *
 * Nach erfolgreichem Laden wird der gemeinsame
 * PersonSnapshotStore dauerhaft beobachtet.
 * Der Store enthält Domain-Entitäten vom Typ Person.
 *
 * 2. Den Datenfluss anhand der Typen nachvollziehen
 *
 * REST-Antwort:          List<PersonDto>
 * DTO-Mapping:           List<Person>
 * Ergebnis des Ladens:   Result<List<Person>>
 * Ergebnis von refresh:  Result<Unit>
 * Snapshot des Stores:   List<Person>
 * Listenprojektion:      List<PersonListItem>
 * Beobachtungsfluss:     Flow<Result<List<PersonListItem>>>
 *
 * 3. Result.map() und Flow.map() unterscheiden
 *
 * Result.map() in refresh() verarbeitet nur einen Erfolg.
 * Der Personenbestand wird dann im Store ersetzt.
 * Da replace() Unit zurückgibt, entsteht Result<Unit>.
 * Ein Fehler wird unverändert weitergereicht.
 *
 * Flow.map() verarbeitet jede vom Store gelieferte Liste.
 * Das darin enthaltene List.map() wandelt jede Person
 * in ein PersonListItem um.
 * Result.success() verpackt die fertige Listenprojektion.
 *
 * 4. Fehler behandeln, ohne den Bestand zu verlieren
 *
 * resultOf() kapselt die Fehlerbehandlung des REST-Aufrufs.
 * NetworkExceptionMapper vereinheitlicht die Netzwerkfehler.
 * resultOf() muss CancellationException weiterwerfen.
 *
 * Bei einem Ladefehler wird der Store nicht verändert.
 * getOrThrow() wirft den im Result enthaltenen Fehler,
 * damit catch() ihn als Result.failure ausgeben kann.
 *
 * Nach dieser Fehlerausgabe endet die Collection.
 * Retry muss eine neue Collection starten.
 * Der Beobachter muss eine bereits angezeigte Liste
 * bei einem Fehler selbst beibehalten.
 *
 * Der gespeicherte Bestand bleibt zwar erhalten, wird aber
 * bei einem fehlgeschlagenen initialen Laden in dieser
 * Collection nicht ausgegeben: emitAll() wird nicht erreicht.
 *
 * 5. emitAll() und StateFlow verstehen
 *
 * emitAll() leitet die Werte des beobachteten Flows weiter.
 * StateFlow liefert beim Abonnieren den aktuellen Zustand.
 * Anschließend liefert er weitere Zustandsänderungen.
 *
 * StateFlow ist ein Zustandsstrom, kein Ereignisprotokoll:
 * Langsame Beobachter können Zwischenstände überspringen.
 * Gleiche Zustände werden nicht erneut ausgegeben.
 *
 * 6. Ausführungskontext und Cancellation beachten
 *
 * flowOn() verlagert die vorgelagerten Operationen auf
 * den injizierten Dispatcher, einschließlich des Ladens
 * und der Umwandlung in Listenprojektionen.
 *
 * Der Kontext des Collectors bleibt davon unberührt.
 * CancellationException wird weitergeworfen, damit
 * Coroutine-Abbrüche korrekt funktionieren.
 *
 * 7. Einen gemeinsamen Bestand verwenden
 *
 * PersonRepository und PersonReadModel müssen dieselbe
 * Instanz des PersonSnapshotStore verwenden.
 *
 * Erfolgreiche Repository-Operationen aktualisieren
 * diesen Store. Aktive Beobachter erhalten daraus
 * aktualisierte Listenprojektionen.
 *
 * Ladezustand und UI-Fehlermeldungen gehören nicht
 * zum SnapshotStore.
 *
 * Änderungen anderer REST-Clients werden erst durch
 * erneutes Laden sichtbar. Es findet kein Polling statt.
 */