package de.rogallab.mobile.ui.navigation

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

// Stellt bewusst langsame Transitions zur Veranschaulichung von Navigation 3 bereit.
//
// Vorwärtsnavigation verwendet einen horizontalen Push. Rückwärtsnavigation unterscheidet
// Save von Cancel, damit sichtbar wird, dass beide Operationen denselben Backstack
// poppen, aber unterschiedliche Benutzerabsichten ausdrücken.
class NavigationAnimations(private val animationDuration: Int) {

   // Schiebt die neue Destination von rechts herein und die aktuelle Destination
   // nach links hinaus.
   val enterTransitionSpec:
      AnimatedContentTransitionScope<*>.() -> ContentTransform = {
      slideInHorizontally(
         initialOffsetX = { fullWidth ->
            fullWidth
         },
         animationSpec = tween(animationDuration),
      ) togetherWith
         slideOutHorizontally(
            targetOffsetX = { fullWidth ->
               -fullWidth
            },
            animationSpec = tween(animationDuration),
         )
   }

   // Wählt die Rückwärts-Transition anhand der Operation, die den Pop ausgelöst hat.
   fun popTransitionSpec(
      popReason: PopReason,
   ): AnimatedContentTransitionScope<*>.() -> ContentTransform = {
      when (popReason) {
         PopReason.SAVE -> {
            // Save folgt der horizontalen Gegenrichtung zum Push.
            slideInHorizontally(
               initialOffsetX = { fullWidth ->
                  -fullWidth
               },
               animationSpec = tween(animationDuration),
            ) togetherWith
               slideOutHorizontally(
                  targetOffsetX = { fullWidth ->
                     fullWidth
                  },
                  animationSpec = tween(animationDuration),
               )
         }

         PopReason.CANCEL -> {
            // Cancel bewegt den verlassenen Editor nach unten, während die vorherige
            // Destination wieder eingeblendet wird.
            fadeIn(
               animationSpec = tween(animationDuration),
            ) togetherWith
               (
                  slideOutVertically(
                     targetOffsetY = { fullHeight ->
                        fullHeight
                     },
                     animationSpec = tween(animationDuration),
                  ) + fadeOut(
                     animationSpec = tween(animationDuration),
                  )
               )
         }
      }
   }

   // Predictive Back verwendet Skalierung und Deckkraft, damit der Gestenfortschritt auf einem
   // physischen Gerät gut erkennbar ist.
   val predictivePopTransitionSpec:
      AnimatedContentTransitionScope<*>.(Int) -> ContentTransform = { _ ->
      (
         scaleIn(
            initialScale = 0.9f,
            animationSpec = tween(animationDuration),
         ) + fadeIn(
            animationSpec = tween(animationDuration),
         )
      ) togetherWith
         (
            scaleOut(
               targetScale = 0.85f,
               animationSpec = tween(animationDuration),
            ) + fadeOut(
               animationSpec = tween(animationDuration),
            )
         )
   }
}

// Lernziele und didaktische Einordnung
// ------------------------------------
// - Die bewusst lange Animationsdauer macht Push und Pop gut sichtbar.
// - Speichern und Abbrechen entfernen denselben Navigationseintrag, verwenden
//   aber unterschiedliche Animationen zur Verdeutlichung der Benutzerabsicht.
// - Predictive Back zeigt den interaktiven Gestenfortschritt durch Skalierung
//   und Transparenz.
