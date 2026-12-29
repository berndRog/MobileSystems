package de.rogallab.mobile.peopledata.di

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import de.rogallab.mobile.peopledata.data.local.IPersonDao
import de.rogallab.mobile.peopledata.data.local.Seed
import de.rogallab.mobile.peopledata.data.local.SeedDatabase
import de.rogallab.mobile.peopledata.data.local.database.AppDatabasePerson
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Registriert Datenbank, DAO und Beispieldaten als Singletons.
 * Der DAO und das Seeding nutzen dieselbe Room-Instanz.
 */
fun databaseModulePerson(
   databaseName: String,
   ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
): Module = module {

   val tag = "<-databaseModulePerson"

   Alog.i(tag,"single    -> AppDatabasePerson,  name=$databaseName")
   single<AppDatabasePerson> {
      Room.databaseBuilder<AppDatabasePerson>(
         context = androidContext(),
         name = databaseName,
      )
         .setDriver(BundledSQLiteDriver())
         .setQueryCoroutineContext(ioDispatcher)
         .build()
   }

   Alog.i(tag,"single    -> generated: IPersonDao")
   single<IPersonDao> {
      get<AppDatabasePerson>().createPersonDao()
   }

   Alog.i(tag, "single    -> Seed")
   single<Seed> {
      // Ohne imageStorageModule (A2_04) bleibt der Bildspeicher null.
      Seed(_imageFileStorage = getOrNull<IImageFileStorage>())
   }

   Alog.i(tag, "single    -> SeedDatabase")
   single<SeedDatabase> {
      SeedDatabase(
         _personDao = get<IPersonDao>(),
         _database = get<AppDatabasePerson>(),
         _seed = get<Seed>(),
      )
   }

}