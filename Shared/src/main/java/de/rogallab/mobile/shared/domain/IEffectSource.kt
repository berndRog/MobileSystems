package de.rogallab.mobile.shared.domain

import kotlinx.coroutines.flow.Flow

/**
 * Stellt einen Stream einmaliger UI-Effects bereit.
 */
interface IEffectSource<E> {

   // Nur lesbarer Stream für die UI-Schicht.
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
