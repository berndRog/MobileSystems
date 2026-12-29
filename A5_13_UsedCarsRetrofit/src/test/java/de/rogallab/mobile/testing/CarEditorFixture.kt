package de.rogallab.mobile.testing

import android.content.Context
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.domain.readmodels.PersonSelectItem
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.cars.create_update.CarValidator
import de.rogallab.mobile.ui.cars.create_update.CarViewModel

class CarEditorFixture {
   val repository = FakeCarRepository()
   val people = FakePersonReadModel(listOf(PersonSelectItem("p1", "Lovelace, Ada")))
   val storage = FakeImageFileStorage()
   val images = FakeImageRepository()
   val strings = FakeStringProvider()
   private val _store = ViewModelStore()

   fun open(
      id: String? = null,
      repository: ICarRepository = this.repository,
      storage: IImageFileStorage = this.storage,
   ): CarViewModel = CarViewModel(
      carId = id,
      _repository = repository,
      _personReadModel = people,
      _storage = storage,
      _strings = strings,
      _validator = CarValidator(ApplicationProvider.getApplicationContext<Context>()),
      effectDelegate = EffectDelegate(),
      _carUcSave = de.rogallab.mobile.domain.usecases.CarUcSave(repository, images, storage),
   ).also { _store.put("car", it) }

   fun close() = _store.clear()
}
