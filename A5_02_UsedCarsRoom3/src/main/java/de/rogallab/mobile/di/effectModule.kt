package de.rogallab.mobile.di

import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.cars.create_update.CarEffect
import de.rogallab.mobile.ui.cars.list.CarsEffect
import de.rogallab.mobile.ui.people.create_update.PersonEffect
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.tdrives.create_update.TDriveEffect
import de.rogallab.mobile.ui.tdrives.list.TDrivesEffect
import org.koin.core.qualifier.named
import org.koin.dsl.module

// Zur Laufzeit fehlen auf der JVM die Typargumente. Die Qualifier
// unterscheiden deshalb die sechs EffectDelegates.
val personEffectQualifier = named("personEffect")
val peopleEffectQualifier = named("peopleEffect")
val carEffectQualifier = named("carEffect")
val carsEffectQualifier = named("carsEffect")
val tDriveEffectQualifier = named("tDriveEffect")
val tDrivesEffectQualifier = named("tDrivesEffect")

fun effectModule() = module {

   // factory gibt jedem ViewModel einen eigenen Channel für seine Effects.
   factory<EffectDelegate<PersonEffect>>(personEffectQualifier) {
      EffectDelegate<PersonEffect>()
   }

   factory<EffectDelegate<PeopleEffect>>(peopleEffectQualifier) {
      EffectDelegate<PeopleEffect>()
   }

   factory<EffectDelegate<CarEffect>>(carEffectQualifier) {
      EffectDelegate<CarEffect>()
   }

   factory<EffectDelegate<CarsEffect>>(carsEffectQualifier) {
      EffectDelegate<CarsEffect>()
   }

   factory<EffectDelegate<TDriveEffect>>(tDriveEffectQualifier) {
      EffectDelegate<TDriveEffect>()
   }

   factory<EffectDelegate<TDrivesEffect>>(tDrivesEffectQualifier) {
      EffectDelegate<TDrivesEffect>()
   }
}

/*
 * Didaktik
 * Jedes ViewModel braucht einen eigenen EffectDelegate. Ein gemeinsamer
 * Delegate würde Effects an den falschen Adapter liefern. Deshalb verwendet
 * Koin hier factory und nicht single.
 *
 * Alle Delegates haben dieselbe Klasse und unterscheiden sich nur im
 * Typargument. Zur Laufzeit ist dieses Argument nicht mehr vorhanden. Der
 * Qualifier gibt jeder Definition deshalb einen eigenen Namen.
 *
 * Lernziele
 * - Sie können gleichartige generische Abhängigkeiten in Koin unterscheiden.
 * - Sie können begründen, wann factory statt single passt.
 */
