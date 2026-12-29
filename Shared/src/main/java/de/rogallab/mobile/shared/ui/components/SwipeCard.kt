package de.rogallab.mobile.shared.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Ergänzt den Karteninhalt um zwei Wischaktionen. Nach einer abgeschlossenen
 * Geste setzt die Karte ihren Zustand zurück und ruft
 * die Öffnen- oder Löschaktion des Aufrufers auf.
 * @param content Karteninhalt als Slot. Der Aufrufer
 *    verarbeitet seine Fachlogik.
 */
@Composable
fun SwipeCard(
   onOpen: () -> Unit,
   onRemove: () -> Unit,
   openContentDescription: String,
   deleteContentDescription: String,
   modifier: Modifier = Modifier,
   content: @Composable () -> Unit,
) {
   // Der Swipe-State gehört zur Karte und bleibt
   // bei einer Recomposition erhalten.
   val swipeState = rememberSwipeToDismissBoxState()

   // In diesem Scope wird der Swipe-State vor dem Callback zurückgesetzt.
   val coroutineScope = rememberCoroutineScope()

   // Der gemerkte Dismiss-Handler soll auch nach einer Recomposition
   // die aktuell übergebenen Callbacks aufrufen.
   val onOpenState = rememberUpdatedState(onOpen)
   val onRemoveState = rememberUpdatedState(onRemove)

   // Der Handler bleibt stabil, solange Swipe-State und Scope dieselben sind.
   val onDismiss = remember<(SwipeToDismissBoxValue) -> Unit>(
      swipeState,
      coroutineScope,
   ) {
      { direction: SwipeToDismissBoxValue ->

         coroutineScope.launch {
            // Vor der fachlichen Aktion kehrt die Karte
            // in den Ruhezustand zurück.
            // Navigation oder Listenänderung können danach
            // die Composition ändern.
            swipeState.snapTo(SwipeToDismissBoxValue.Settled)

            // Die abgeschlossene Wischrichtung bestimmt,
            // welchen Callback die Karte ausführt.
            when (direction) {
               // Öffnen-Aktion
               SwipeToDismissBoxValue.StartToEnd -> onOpenState.value()
               // Löschaktion
               SwipeToDismissBoxValue.EndToStart -> onRemoveState.value()
               SwipeToDismissBoxValue.Settled -> Unit
            }
         }
      }
   }

   // SwipeToDismissBox ergänzt den übergebenen Inhalt um
   // horizontale Wischgesten.
   SwipeToDismissBox(
      state = swipeState,
      modifier = modifier,
      enableDismissFromStartToEnd = true,
      enableDismissFromEndToStart = true,

      // Hinter der verschobenen Karte erscheint der Hintergrund
      // der möglichen Aktion.
      backgroundContent = {

         // Die Farbe folgt der aktuellen Wischrichtung schon während der Geste.
         val backgroundColor by animateColorAsState(
            targetValue =
               when (swipeState.dismissDirection) {
                  SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.primaryContainer
                  SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.errorContainer
                  SwipeToDismissBoxValue.Settled -> MaterialTheme.colorScheme.surfaceVariant
               },
            label = "swipeBackgroundColor",
         )

         Box(
            modifier = Modifier
               .fillMaxSize()
               .background(backgroundColor),
         ) {

            // Das Icon erscheint auf der durch die Geste freigelegten Seite.
            when (swipeState.dismissDirection) {

               // StartToEnd zeigt die Öffnen-Aktion an.
               SwipeToDismissBoxValue.StartToEnd ->
                  Icon(
                     imageVector = Icons.Default.Edit,
                     contentDescription = openContentDescription,
                     modifier = Modifier
                        .fillMaxSize()
                        .wrapContentSize(Alignment.CenterStart)
                        .padding(horizontal = 20.dp)
                        .size(36.dp),
                     tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  )

               // EndToStart zeigt die Löschaktion an.
               SwipeToDismissBoxValue.EndToStart ->
                  Icon(
                     imageVector = Icons.Default.Delete,
                     contentDescription = deleteContentDescription,
                     modifier = Modifier
                        .fillMaxSize()
                        .wrapContentSize(Alignment.CenterEnd)
                        .padding(horizontal = 20.dp)
                        .size(36.dp),
                     tint = MaterialTheme.colorScheme.onErrorContainer,
                  )

               // In der Ruhelage ist kein Aktionsicon sichtbar.
               SwipeToDismissBoxValue.Settled ->
                  Unit
            }
         }
      },

      // Material ruft den Handler erst nach Abschluss der Wischgeste auf.
      onDismiss = onDismiss,
   ) {
      // Der Aufrufer liefert den Karteninhalt als Slot.
      // Die Gestenlogik bleibt dadurch vom fachlichen Kartentyp unabhängig.
      content()
   }
}
/*
 * Didaktik
 * SwipeCard enthält die Mechanik zum Wischen. Sie kennt keine Person und
 * kein Auto. Den Inhalt der Karte übergibt der Aufrufer im content-Lambda.
 *
 * Die beiden Richtungen haben im Kurs eine feste Bedeutung:
 *
 *    StartToEnd -> Entität im Editor öffnen
 *    EndToStart -> Löschen anfordern
 *
 * Das Stift-Symbol zeigt, dass der Editor die Entität bearbeitet. Die Aktion
 * heißt allgemein onOpen. Was sie öffnet, entscheidet der Aufrufer.
 *
 * Farbe und Symbol folgen dismissDirection. So reagiert die Karte schon zu
 * Beginn der Geste und nicht erst am Ende.
 *
 * remember() hält onDismiss stabil. rememberUpdatedState liefert trotzdem
 * immer die aktuellen Callbacks onOpen und onRemove.
 *
 * Vor onOpen() oder onRemove() setzt snapTo(Settled) die Karte zurück.
 * Erst danach dürfen Navigation oder eine geänderte Liste die Composition
 * verändern.
 *
 * Die Beschreibungen für Bedienungshilfen übergibt der Aufrufer. Shared
 * braucht so keine Ressourcen einer App.
 *
 * Lernziele
 * - Sie können eine Komponente mit einem content-Lambda wiederverwendbar
 *   machen.
 * - Sie können die Richtung einer Geste von ihrem Ergebnis unterscheiden.
 * - Sie können mit rememberUpdatedState aktuelle Callbacks nutzen.
 */
