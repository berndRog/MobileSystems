package de.rogallab.mobile.testing

import android.content.Context
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.people.create_detail.PersonValidator
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel

class PersonEditorFixture {
   val repository = FakePersonRepository()
   val carReadModel = FakeCarReadModel()
   val storage = FakeImageFileStorage()
   val strings = FakeStringProvider()
   private val store = ViewModelStore()

   fun open(
      id: String? = null,
      repository: IPersonRepository = this.repository,
      storage: IImageFileStorage = this.storage,
   ): PersonViewModel = PersonViewModel(
      personId = id,
      repository = repository,
      carReadModel = carReadModel,
      storage = storage,
      strings = strings,
      validator = PersonValidator(ApplicationProvider.getApplicationContext<Context>()),
      effectDelegate = EffectDelegate(),
      timing = AppTiming(delayRead = 0, delayWrite = 0),
   ).also { store.put("person", it) }

   fun close() = store.clear()
}
