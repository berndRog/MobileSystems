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
 * Didaktik
 * LaunchedEffect bindet das Sammeln an die Composition und an den Flow.
 * Bleibt der Flow derselbe, startet eine Recomposition kein neues Sammeln.
 *
 * Was ein Effect bedeutet, legt der Adapter fest. So verarbeitet dieselbe
 * Technik Meldungen und Navigationswünsche.
 *
 * Lernziele
 * - Sie können einen Flow mit LaunchedEffect in der UI sammeln.
 * - Sie können erklären, wann LaunchedEffect neu startet.
 */
