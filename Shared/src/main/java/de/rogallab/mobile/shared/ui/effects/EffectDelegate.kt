package de.rogallab.mobile.shared.ui.effects

import de.rogallab.mobile.shared.domain.IEffectSource
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Transportiert UI-Effects des Typs [E] über einen gepufferten Channel.
 * Jeder empfangene Effect geht an einen Collector.
 * Gleichzeitige Collector teilen sich die Effects, weshalb ein Feature
 * normalerweise nur einen UI-Collector verwendet.
 */
class EffectDelegate<E> : IEffectSource<E> {

   // Der Puffer kann Effects aufnehmen, während die UI noch nicht sammelt.
   private val _effects = Channel<E>(Channel.BUFFERED)

   // Die UI kann den Flow sammeln. Der Channel bleibt intern.
   override val effects: Flow<E> =
      _effects.receiveAsFlow()

   /**
    * Sendet [effect] an den Channel. Ist kein Platz im Puffer,
    * wartet der Aufruf suspendierend. Der Abschluss bestätigt die Übergabe,
    * keine Verarbeitung in der UI.
    */
   suspend fun emit(effect: E) {
      _effects.send(effect)
   }
}

/*
 * Didaktik
 * Der EffectDelegate verwaltet einmalige Effects für die UI. Intern nutzt er
 * einen Channel mit Puffer. receiveAsFlow() gibt ihn nach außen als Flow
 * weiter. Den Channel selbst sieht niemand.
 *
 * Das ViewModel muss Channel und Flow nicht selbst schreiben. Es übergibt
 * die Arbeit mit "by" an den Delegate:
 *
 *    class PersonViewModel(
 *       private val effectDelegate: EffectDelegate<PersonEffect>
 *    ) : ViewModel(),
 *       IEffectSource<PersonEffect> by effectDelegate
 *
 * "by" übernimmt die Eigenschaft effects aus dem Delegate. Das ViewModel
 * bleibt bei seinen fachlichen Aufgaben.
 *
 * Genau eine Stelle in der UI sammelt den Flow. Mehrere Sammler würden die
 * Effects untereinander aufteilen. Jeder bekäme nur einen Teil.
 *
 * Lernziele
 * - Sie können State und einmalige Effects unterscheiden.
 * - Sie können Channel und Flow für einmalige Effects einsetzen.
 * - Sie können eine Interface-Implementierung mit "by" übernehmen.
 */
