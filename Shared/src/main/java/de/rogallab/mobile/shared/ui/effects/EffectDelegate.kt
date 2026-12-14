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
 * Didaktik und Lernziele
 *
 * - Der EffectDelegate kapselt die technische Verwaltung einmaliger UI-Effects.
 *
 * - Intern wird ein gepufferter Channel verwendet. receiveAsFlow() stellt
 *   diesen Channel nach außen als Flow bereit, ohne den Channel selbst
 *   zugänglich zu machen.
 *
 * - Das ViewModel muss Channel und Flow dadurch nicht selbst implementieren.
 *   Es kann die Implementierung des Interfaces delegieren:
 *
 *      class PersonViewModel(
 *         private val effectDelegate: EffectDelegate<PersonEffect>
 *      ) : ViewModel(),
 *         IEffectSource<PersonEffect> by effectDelegate
 *
 * - Das Schlüsselwort "by" übernimmt die Implementierung von effects aus dem
 *   Delegate. Das ViewModel bleibt auf seine fachlichen Aufgaben konzentriert.
 *
 * - Für einen Feature-Effect sollte genau eine UI-Stelle den Flow konsumieren.
 *   Mehrere parallele Collector desselben Channel-Flow würden einzelne Effects
 *   untereinander aufteilen und sind deshalb hier nicht vorgesehen.
 *
 * Lernziele:
 *
 * - Channel und Flow für einmalige UI-Effects einsetzen.
 * - Implementierungsdelegation mit "by" verstehen.
 * - Wiederverwendbare technische Logik aus ViewModels auslagern.
 * - State und einmalige Effects voneinander unterscheiden.
 */
