package de.rogallab.mobile.di

import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.data.repositories.PersonRepository
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.peopledata.data.local.IPersonDao
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.people.create_detail.PersonValidator
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.koin.core.qualifier.named
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import de.rogallab.mobile.data.readmodels.PersonReadModel
import de.rogallab.mobile.domain.readmodels.IPersonReadModel

fun appModule(dispatcherIo: CoroutineDispatcher = Dispatchers.IO): Module = module {
   val tag = "<-appModule"

   Alog.i(tag, "single    -> AppTiming")
   single { AppTiming() }
   single<CoroutineDispatcher>(named("dispatcherIo")) { dispatcherIo }

   // Beide verwenden dasselbe DAO. Das ReadModel beobachtet die Liste, das
   // Repository lädt und schreibt einzelne Personen.
   Alog.i(tag, "single    -> PersonReadModel: IPersonReadModel")
   single<IPersonReadModel> {
      PersonReadModel(
         _personDao = get<IPersonDao>(),
         _dispatcherIo = get(named("dispatcherIo")),
      )
   }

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

   // Jeder Visit übergibt seine personId und erhält ein eigenes ViewModel.
   viewModel { parameters ->
      PersonViewModel(
         personId = parameters.getOrNull<String>(),
         _repository = get(),
         _storage = get(),
         _strings = get(),
         _validator = get(),
         effectDelegate = get<EffectDelegate<PersonEffect>>(personEffectQualifier),
         _timing = get(),
      )
   }
   viewModel {
      PeopleViewModel(
         _readModel = get(),
         _repository = get(),
         _strings = get(),
         effectDelegate = get<EffectDelegate<PeopleEffect>>(peopleEffectQualifier),
         _timing = get(),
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
 * an seinen Besitzer. Die Liste behält deshalb ihr ViewModel. Der Editor
 * erhält bei jedem Visit ein neues.
 *
 * Lernziele
 * - Sie können Klassen der App mit Klassen aus Shared über Koin verbinden.
 * - Sie können single und viewModel unterscheiden.
 */
