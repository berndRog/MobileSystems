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
 * Didaktik und Lernziele
 *
 * - IEffectSource<E> beschreibt nur die nach außen sichtbare Schnittstelle.
 *   Die konkrete Implementierung mit Channel und Flow liegt im EffectDelegate.
 *
 * - Der generische Typparameter E hält die Effect-Verarbeitung typsicher, zum
 *   Beispiel für PersonEffect oder PeopleEffect.
 *
 * Lernziele:
 *
 * - Interface und Implementierung voneinander trennen.
 * - Generische Schnittstellen für unterschiedliche Feature-Typen verwenden.
 */
