package de.rogallab.mobile.di

import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.list.PeopleEffect
import org.koin.core.qualifier.named
import org.koin.dsl.module

// Zur Laufzeit fehlen auf der JVM die Typargumente. Die Qualifier
// unterscheiden deshalb die beiden EffectDelegates.
val personEffectQualifier = named("personEffect")
val peopleEffectQualifier = named("peopleEffect")

fun effectModule() = module {

   // factory gibt jedem ViewModel einen eigenen Channel für seine Effects.
   factory<EffectDelegate<PersonEffect>>(personEffectQualifier) {
      EffectDelegate<PersonEffect>()
   }

   factory<EffectDelegate<PeopleEffect>>(peopleEffectQualifier) {
      EffectDelegate<PeopleEffect>()
   }
}

/*
 * Didaktik
 * Jedes ViewModel braucht einen eigenen EffectDelegate. Ein gemeinsamer
 * Delegate würde Effects an den falschen Adapter liefern. Deshalb verwendet
 * Koin hier factory und nicht single.
 *
 * Beide Delegates haben dieselbe Klasse und unterscheiden sich nur im
 * Typargument. Zur Laufzeit ist dieses Argument nicht mehr vorhanden. Der
 * Qualifier gibt jeder Definition deshalb einen eigenen Namen.
 *
 * Lernziele
 * - Sie können gleichartige generische Abhängigkeiten in Koin unterscheiden.
 * - Sie können begründen, wann factory statt single passt.
 */
