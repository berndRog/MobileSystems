package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.data.ITDriveDao
import de.rogallab.mobile.data.mapping.toTDriveListItem
import de.rogallab.mobile.domain.readmodels.ITDriveReadModel
import de.rogallab.mobile.domain.readmodels.TDriveListItem
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlin.coroutines.cancellation.CancellationException

// Liefert die Leseprojektionen für die Probefahrtenliste.
// Die Abfrageergebnisse werden direkt auf das Anzeigemodell abgebildet.
class TDriveReadModel(
   private val _tDriveDao: ITDriveDao,
   private val _dispatcherIo: CoroutineDispatcher,
) : ITDriveReadModel {

   // Room führt die Abfrage bei Änderungen an TDrive,
   // Person oder Car erneut aus.
   override fun observeListItems(): Flow<Result<List<TDriveListItem>>> =
      _tDriveDao.observeAllWithDriverAndCar()
         .map { rows -> Result.success(rows.map(TDriveListRow::toTDriveListItem)) }
         .flowOn(_dispatcherIo)
         .catch { throwable ->
            if (throwable is CancellationException) throw throwable
            emit(Result.failure(throwable))
         }
}
