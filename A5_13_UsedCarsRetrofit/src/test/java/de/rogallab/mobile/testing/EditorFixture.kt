package de.rogallab.mobile.testing

import android.content.Context
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.domain.repositories.IImageRepository
import de.rogallab.mobile.domain.readmodels.ICarReadModel
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.usecases.PersonUcSave
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.people.create_detail.PersonValidator
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel

// The editor uses the real PersonUcSave with contract-conform fakes.
class EditorFixture {
   val repository = FakePersonRepository()
   val images = FakeImageRepository()
   val storage = FakeImageFileStorage()
   val strings = FakeStringProvider()
   private val _store = ViewModelStore()

   fun open(
      id: String? = null,
      repository: IPersonRepository = this.repository,
      images: IImageRepository = this.images,
      storage: IImageFileStorage = this.storage,
      strings: IStringProvider = this.strings,
      carReadModel: ICarReadModel = FakeCarReadModel(),
   ): PersonViewModel = PersonViewModel(
      personId = id,
      _repository = repository,
      _carReadModel = carReadModel,
      _savePerson = PersonUcSave(
         _personRepository = repository,
         _imageRepository = images,
         _imageFileStorage = storage,
      ),
      _storage = storage,
      _strings = strings,
      _validator = PersonValidator(ApplicationProvider.getApplicationContext<Context>()),
      effectDelegate = EffectDelegate(),
   ).also { _store.put("person", it) }

   fun close() = _store.clear()
}
