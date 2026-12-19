package de.rogallab.mobile.shared.domain

import kotlinx.coroutines.flow.Flow

/**
 * Stellt einmalige UI-Effects als Flow bereit.
 */
interface IEffectSource<E> {

   // Die UI kann den Flow sammeln und dabei keine Effects einspeisen.
   val effects: Flow<E>
}

/*
 * Didaktik
 * IEffectSource<E> beschreibt nur, was andere sehen: den Flow der Effects.
 * Channel und Flow baut der EffectDelegate. Der Typparameter E hält das
 * typsicher, etwa für PersonEffect oder PeopleEffect.
 *
 * Lernziele
 * - Sie können Interface und Implementierung trennen.
 * - Sie können ein generisches Interface für verschiedene Features nutzen.
 */
