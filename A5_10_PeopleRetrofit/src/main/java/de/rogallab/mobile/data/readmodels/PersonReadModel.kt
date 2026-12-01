package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonListItem
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.data.remote.dtos.PersonDto
import de.rogallab.mobile.data.repositories.PersonSnapshotStore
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
 * Loads the initial server snapshot and observes subsequent
 * local changes published by repository operations.
 *
 * No polling or separate inventory is required.
 */
class PersonReadModel(
   private val _webservice: IPersonWebservice,
   private val _snapshotStore: PersonSnapshotStore,
   private val _networkExceptionMapper: NetworkExceptionMapper,
   private val _dispatcherIo: CoroutineDispatcher,
) : IPersonReadModel {

   override fun observeListItems(): Flow<Result<List<PersonListItem>>> =
      flow {
         // Load a fresh server snapshot for each collection.
         refresh()

         // Observe the shared snapshot.
         emitAll(_snapshotStore.stateFlow)
      }
         .map { result ->
            result.map { people ->
               people.map { person -> person.toPersonListItem() }
            }
         }
         .flowOn(_dispatcherIo)
         .catch { throwable ->
            if (throwable is CancellationException) throw throwable
            emit(Result.failure(throwable))
         }

   // Refresh the complete shared snapshot.
   private suspend fun refresh() {
      resultOf(
         block = {
            _webservice.getAll()
               .map(PersonDto::toPerson)
         },
         mapException = _networkExceptionMapper::map,
      )
         .onSuccess { people ->
            _snapshotStore.replace(people)
         }
         .onFailure { throwable ->
            _snapshotStore.fail(throwable)
         }
   }
}

/*
 * Didaktik und Lernziele
 *
 * Das PersonReadModel lädt bei jeder neuen Collection
 * den vollständigen Personenbestand vom REST-Webservice.
 *
 * resultOf() kapselt die technische Fehlerbehandlung.
 * NetworkExceptionMapper bildet Netzwerkfehler auf
 * einheitliche NetworkExceptions ab.
 *
 * onSuccess() ersetzt den vollständigen Personenbestand
 * im gemeinsamen PersonSnapshotStore.
 *
 * onFailure() veröffentlicht den Fehler im StateFlow.
 *
 * emitAll() leitet den aktuellen Zustand und alle
 * nachfolgenden Zustandsänderungen an den Collector weiter.
 *
 * map() transformiert die Domain Entities in PersonListItems.
 *
 * flowOn() verlagert die vorgelagerten Operationen
 * auf den injizierten CoroutineDispatcher.
 *
 * catch() behandelt unerwartete Exceptions der Flow-Pipeline.
 * Coroutine-Cancellation bleibt Kontrollfluss.
 *
 * PersonRepository und PersonReadModel verwenden denselben
 * PersonSnapshotStore als gemeinsame reaktive Datenquelle.
 *
 * Änderungen anderer REST-Clients werden nicht automatisch
 * erkannt. Es findet kein Polling statt.
 */