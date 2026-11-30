package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.data.mapping.toPersonListItem
import de.rogallab.mobile.data.repositories.PersonRepository
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlin.coroutines.cancellation.CancellationException

/**
 * Projects the repository's shared snapshot without a second stored inventory.
 * Each collection subscribes to observeAll(), whose initial refresh performs a GET.
 * Mapping adds no HTTP requests; successful writes update the repository snapshot.
 */
class PersonReadModel(
   private val _repository: PersonRepository,
   private val _dispatcherIo: CoroutineDispatcher,
) : IPersonReadModel {
   override fun observeListItems(): Flow<Result<List<PersonListItem>>> =
      _repository.observeAll()
         .map { result -> result.map { people -> people.map { it.toPersonListItem() } } }
         .flowOn(_dispatcherIo)
         .catch { throwable ->
            if (throwable is CancellationException) throw throwable
            emit(Result.failure(throwable))
         }
}

/*
 * Didaktik und Lernziele
 *
 * - IPersonReadModel liefert PersonListItem statt bearbeitbarer Domain-Entitäten.
 * - Der bestehende Repository-Snapshot bleibt der einzige Personenbestand.
 * - map() projiziert nur; GET und Snapshot-Aktualisierungen bleiben im Repository.
 * - flowOn() verschiebt die Projektion auf den injizierten Dispatcher.
 * - Cancellation wird weitergereicht; andere Fehler bleiben Result.failure.
 */
