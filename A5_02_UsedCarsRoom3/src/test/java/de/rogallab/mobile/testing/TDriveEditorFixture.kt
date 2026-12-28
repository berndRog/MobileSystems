package de.rogallab.mobile.testing

import android.content.Context
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.domain.readmodels.CarSelectItem
import de.rogallab.mobile.domain.readmodels.PersonSelectItem
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.domain.usecases.TDriveUcSave
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.tdrives.create_update.TDriveValidator
import de.rogallab.mobile.ui.tdrives.create_update.TDriveViewModel

class TDriveEditorFixture {
   val repository = FakeTDriveRepository()
   val people = FakePersonReadModel(listOf(PersonSelectItem("p1", "Lovelace, Ada")))
   val cars = FakeCarReadModel(cars = listOf(CarSelectItem("c1", "VW Golf")))
   val strings = FakeStringProvider()
   private val _store = ViewModelStore()

   fun open(
      id: String? = null,
      repository: ITDriveRepository = this.repository,
   ): TDriveViewModel = TDriveViewModel(
      tDriveId = id,
      _repository = repository,
      _tDriveUcSave = TDriveUcSave(_repository = repository),
      _personReadModel = people,
      _carReadModel = cars,
      _strings = strings,
      _validator = TDriveValidator(ApplicationProvider.getApplicationContext<Context>()),
      effectDelegate = EffectDelegate(),
      _timing = AppTiming(delayRead = 0, delayWrite = 0),
   ).also { _store.put("tDrive", it) }

   fun close() = _store.clear()
}
