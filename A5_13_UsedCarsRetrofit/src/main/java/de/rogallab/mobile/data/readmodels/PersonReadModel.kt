package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.data.mapping.toPersonListItem
import de.rogallab.mobile.data.mapping.toPersonSelectItem
import de.rogallab.mobile.data.repositories.PersonRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlin.coroutines.cancellation.CancellationException
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.readmodels.PersonSelectItem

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

   override fun observeSelectItems(): Flow<Result<List<PersonSelectItem>>> =
      _repository.observeAll()
         .map { result -> result.map { people -> people.map { it.toPersonSelectItem() } } }
         .flowOn(_dispatcherIo)
         .catch { throwable ->
            if (throwable is CancellationException) throw throwable
            emit(Result.failure(throwable))
         }
}

/*
 * Didaktik und Lernziele
 *
 * - Die Domain-Verträge entsprechen A5_02; Retrofit ersetzt die Datenbeschaffung.
 * - Repositories halten die einzigen Bestände und koordinieren initiale GETs und Retry.
 * - ReadModels projizieren ohne N+1-Abfragen oder eigene Bestandslisten.
 * - Namensänderungen erscheinen aus denselben Snapshots in allen Projektionen.
 * - Fehler bleiben Result.failure; Cancellation wird weitergereicht.
 */
