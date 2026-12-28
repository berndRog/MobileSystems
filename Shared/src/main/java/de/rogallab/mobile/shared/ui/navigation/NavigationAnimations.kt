package de.rogallab.mobile.shared.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import de.rogallab.mobile.shared.domain.utilities.Alog

/**
 * Liefert die Übergänge für Navigation 3 mit einer gemeinsamen Dauer in
 * Millisekunden. Die Auswahl zwischen Save und Cancel erfolgt über [PopReason].
 */
class NavigationAnimations(private val _animationDuration: Int) {

   // Vorwärtsnavigation:
   // - Der neue Screen schiebt sich von rechts ins Bild.
   // - Der bisherige Screen weicht nach links aus.
   val enterTransitionSpec: AnimatedContentTransitionScope<*>.() -> ContentTransform = {
      Alog.d("<-enterTransitionSpec", "slideHorizontally")
      slideInHorizontally(
         initialOffsetX = { fullWidth -> fullWidth },
         animationSpec = tween(_animationDuration),
      ) togetherWith slideOutHorizontally(
         targetOffsetX = { fullWidth -> -fullWidth },
         animationSpec = tween(_animationDuration),
      )
   }

   // Beim Pop unterscheiden sich die Animationen für Save und Cancel.
   /**
    * Liefert die Rückwärtsanimation für den beim Pop gesetzten [PopReason].
    */
   fun popTransitionSpec(
      popReason: PopReason,
   ): AnimatedContentTransitionScope<*>.() -> ContentTransform = {
      when (popReason) {
         PopReason.SAVE -> {
            Alog.d("<-popTransitionSpec", "slideHorizontally popReason=$popReason")
            slideInHorizontally(
               initialOffsetX = { fullWidth -> -fullWidth },
               animationSpec = tween(_animationDuration),
            ) togetherWith slideOutHorizontally(
               targetOffsetX = { fullWidth -> fullWidth },
               animationSpec = tween(_animationDuration),
            )
         }

         PopReason.CANCEL -> {
            Alog.d("<-popTransitionSpec", "fadeIn+slideOutVertically popReason=$popReason")
            fadeIn(
               animationSpec = tween(_animationDuration),
            ) togetherWith (
               slideOutVertically(
                  targetOffsetY = { fullHeight -> fullHeight },
                  animationSpec = tween(_animationDuration),
               ) + fadeOut(
                  animationSpec = tween(_animationDuration),
               )
            )
         }
      }
   }

   // Predictive Back macht die Geste durch Skalieren und Überblenden sichtbar.
   val predictivePopTransitionSpec: AnimatedContentTransitionScope<*>.(Int) -> ContentTransform = { _ ->
      Alog.d("<-predictivePopTransitionSpec", "scale+fade")
      (
         scaleIn(
            initialScale = 0.5f,
            animationSpec = tween(_animationDuration),
         ) + fadeIn(
            animationSpec = tween(_animationDuration),
         )
      ) togetherWith (
         scaleOut(
            targetScale = 0.5f,
            animationSpec = tween(_animationDuration),
         ) + fadeOut(
            animationSpec = tween(_animationDuration),
         )
      )
   }
}

/*
 * Didaktik
 * Die Bewegungsrichtung zeigt, ob ein Screen dazukommt oder verschwindet.
 * Das gilt auch, wenn sich die Toolbar nicht ändert.
 *
 * SAVE bewegt den Screen waagerecht zurück. CANCEL schiebt den aktuellen
 * Screen nach unten und blendet den vorherigen ein. Predictive Back zeigt
 * die Vorschau mit Skalieren und Überblenden.
 *
 * Lernziele
 * - Sie können transitionSpec, popTransitionSpec und
 *   predictivePopTransitionSpec ihren Situationen zuordnen.
 */
