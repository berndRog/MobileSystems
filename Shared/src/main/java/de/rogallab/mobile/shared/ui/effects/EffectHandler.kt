package de.rogallab.mobile.shared.ui.effects

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.flow.Flow

/**
 * Sammelt [effects] in einer Coroutine der Composition und ruft
 * [onEffect] für jeden empfangenen Effect auf. Der Handler läuft
 * nacheinander für die empfangenen Werte. Beim Wechsel des Flow startet
 * die Sammlung mit dem zu diesem Zeitpunkt übergebenen Handler neu.
 */
@Composable
fun <E> EffectHandler(
   effects: Flow<E>,
   onEffect: suspend (E) -> Unit,
) {
   LaunchedEffect(effects) {
      effects.collect { effect ->
         Alog.i("<-EffectHandler", "effect: $effect")
         onEffect(effect)
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * - LaunchedEffect bindet die Sammlung an die Composition und den Effect-Flow.
 *   Gleichbleibende Flow-Identität führt bei einer Recomposition
 *   nicht zu einer neuen Sammlung.
 * - Die fachliche Bedeutung eines Effects legt der aufrufende Adapter fest.
 *   So kann dieselbe Technik Meldungen und Navigationswünsche verarbeiten.
 */
