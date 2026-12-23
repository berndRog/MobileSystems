package de.rogallab.mobile.di

import de.rogallab.mobile.peopledata.data.local.Seed
import de.rogallab.mobile.peopledata.data.local.SeedDatabase
import de.rogallab.mobile.data.repositories.PersonRepository
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.peopledata.data.local.IPersonDao
import de.rogallab.mobile.peopledata.data.local.database.AppDatabasePerson
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.ui.people.create_detail.mvi.PersonViewModel
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

// Das Modul verbindet die Klassen der App. Datenbank und DAO liefert
// PeopleData.
fun appModule(): Module = module {

   val tag = "<-appModules"

   Alog.i(tag, "single    -> Seed")
   single<Seed> {
      Seed()
   }

   Alog.i(tag, "single    -> SeedDatabase")
   single<SeedDatabase> {
      SeedDatabase(
         personDao = get<IPersonDao>(),
         database = get<AppDatabasePerson>(),
         seed = get<Seed>(),
      )
   }

   Alog.i(tag, "single    -> PersonRepository: IPersonRepository")
   single<IPersonRepository> {
      PersonRepository(
         _personDao = get<IPersonDao>()
      )
   }

   Alog.i(tag, "viewModel -> PersonViewModel")
   viewModel {
      PersonViewModel(
         _repository = get<IPersonRepository>(),
      )
   }

   Alog.i(tag, "viewModel -> PeopleViewModel")
   viewModel {
      PeopleViewModel(
         _repository = get<IPersonRepository>(),
      )
   }
}

/*
 * Didaktik
 * Koin erzeugt die Objekte der App und reicht sie weiter. Mit get fragt Koin
 * nach dem passenden Typ. Das DAO kommt aus dem Datenbankmodul von PeopleData.
 *
 * single erzeugt ein Objekt für die ganze App. viewModel bindet ein ViewModel
 * an seinen Besitzer, hier an die Activity. Nach einer Drehung des Geräts
 * erhält die neue Activity dasselbe ViewModel.
 *
 * Lernziele
 * - Sie können Klassen mit Koin über den Konstruktor verbinden.
 * - Sie können single und viewModel unterscheiden.
 */
