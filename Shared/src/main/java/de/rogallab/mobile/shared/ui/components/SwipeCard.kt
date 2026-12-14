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
 * die Detail- oder Löschaktion des Aufrufers auf.
 * @param content Karteninhalt als Slot. Der Aufrufer
 *    verarbeitet seine Fachlogik.
 */
@Composable
fun SwipeCard(
   onDetail: () -> Unit,
   onDelete: () -> Unit,
   detailContentDescription: String,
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
   val onDetailState = rememberUpdatedState(onDetail)
   val onDeleteState = rememberUpdatedState(onDelete)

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
               // Detailaktion
               SwipeToDismissBoxValue.StartToEnd -> onDetailState.value()
               // Löschaktion
               SwipeToDismissBoxValue.EndToStart -> onDeleteState.value()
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

               // StartToEnd zeigt die Detailaktion an.
               SwipeToDismissBoxValue.StartToEnd ->
                  Icon(
                     imageVector = Icons.Default.Edit,
                     contentDescription = detailContentDescription,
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
 * Didaktik und Lernziele
 *
 * - SwipeCard kapselt die wiederverwendbare Swipe-Mechanik und kennt keine
 *   fachliche Entität wie Person oder Car. Der konkrete Karteninhalt wird über
 *   das nachgestellte content-Lambda übergeben.
 *
 * - Die beiden Wischrichtungen haben im Kurs eine feste Bedeutung:
 *
 *      StartToEnd -> Detailansicht einer Entität öffnen
 *      EndToStart -> Löschen einer Entität anfordern
 *
 * - Das Edit-Symbol bleibt als visuelles Zeichen für den bearbeitbaren
 *   Detail-Screen erhalten. Die fachliche Aktion heißt trotzdem onDetail.
 *
 * - Farbe und Symbol richten sich nach dismissDirection. Dadurch erscheint das
 *   visuelle Feedback bereits beim Beginn der Wischbewegung und nicht erst beim
 *   Erreichen eines späteren targetValue.
 *
 * - onDismiss wird mit remember(...) stabil gehalten. rememberUpdatedState
 *   liefert trotzdem immer die aktuellen onDetail- und onDelete-Callbacks.
 *   So verwendet auch ein zuvor angelegter Handler die Callbacks
 *   der aktuellen Composition.
 *
 * - Vor onDetail() oder onDelete() wird SwipeToDismissBoxState mit
 *   snapTo(Settled) zurückgesetzt. Erst danach dürfen Navigation oder eine
 *   Listenänderung die umgebende Composition verändern.
 *
 * - Die Content-Descriptions werden vom Aufrufer übergeben. Shared bleibt damit
 *   unabhängig von den String-Ressourcen eines konkreten Beispielmoduls.
 *
 * Lernziele:
 *
 * - Eine UI-Komponente über ein content-Lambda fachlich entkoppeln.
 * - Aktuelle Gestenrichtung und endgültige Swipe-Aktion unterscheiden.
 * - Stabilen Callback-Zustand bei Recomposition und Undo sicherstellen.
 */
