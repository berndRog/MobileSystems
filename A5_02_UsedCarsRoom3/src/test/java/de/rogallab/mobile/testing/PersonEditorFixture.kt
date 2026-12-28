package de.rogallab.mobile.testing

import android.content.Context
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.people.create_update.PersonValidator
import de.rogallab.mobile.ui.people.create_update.PersonViewModel

class PersonEditorFixture {
   val repository = FakePersonRepository()
   val carReadModel = FakeCarReadModel()
   val storage = FakeImageFileStorage()
   val strings = FakeStringProvider()
   private val _store = ViewModelStore()

   fun open(
      id: String? = null,
      repository: IPersonRepository = this.repository,
      storage: IImageFileStorage = this.storage,
   ): PersonViewModel = PersonViewModel(
      personId = id,
      _repository = repository,
      _carReadModel = carReadModel,
      _storage = storage,
      _strings = strings,
      _validator = PersonValidator(ApplicationProvider.getApplicationContext<Context>()),
      effectDelegate = EffectDelegate(),
      _timing = AppTiming(delayRead = 0, delayWrite = 0),
   ).also { _store.put("person", it) }

   fun close() = _store.clear()
}
