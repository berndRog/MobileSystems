package de.rogallab.mobile.di

import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.data.repositories.PersonRepository
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.peopledata.data.local.IPersonDao
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.people.create_update.PersonValidator
import de.rogallab.mobile.ui.people.create_update.PersonEffect
import de.rogallab.mobile.ui.people.create_update.PersonViewModel
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

fun appModule(): Module = module {
   val tag = "<-appModule"

   Alog.i(tag, "single    -> AppTiming")
   single<AppTiming> { AppTiming() }

   Alog.i(tag, "single    -> PersonRepository: IPersonRepository")
   single<IPersonRepository> {
      PersonRepository(
         _personDao = get<IPersonDao>(),
      )
   }

   Alog.i(tag, "single    -> PersonValidator")
   single<PersonValidator> {
      PersonValidator(
         context = androidContext(),
      )
   }

   // personId legt fest, ob der Editor eine Person lädt oder neu anlegt.
   viewModel { parameters ->
      PersonViewModel(
         personId = parameters.getOrNull<String>(),
         _repository = get<IPersonRepository>(),
         _strings = get<IStringProvider>(),
         _validator = get<PersonValidator>(),
         effectDelegate = get<EffectDelegate<PersonEffect>>(personEffectQualifier),
         _timing = get<AppTiming>(),
      )
   }
   viewModel {
      PeopleViewModel(
         _repository = get<IPersonRepository>(),
         _strings = get<IStringProvider>(),
         effectDelegate = get<EffectDelegate<PeopleEffect>>(peopleEffectQualifier),
         _timing = get<AppTiming>(),
      )
   }
}

/*
 * Didaktik
 * Dieses Modul verbindet die Klassen der App.
 * PeopleData liefert Datenbank, DAO und Beispieldaten. Shared liefert den
 * Bildspeicher. Mit get fragt Koin nach dem passenden Typ.
 *
 * single erzeugt ein Objekt für die ganze App. viewModel bindet ein ViewModel
 * an seinen Besitzer, hier an die Activity. Nach einer Drehung des Geräts
 * erhält die neue Activity dasselbe ViewModel.
 *
 * Lernziele
 * - Sie können Klassen der App mit Klassen aus Shared über Koin verbinden.
 * - Sie können single und viewModel unterscheiden.
 */
