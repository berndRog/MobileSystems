package de.rogallab.mobile.shared.ui.effects

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Fordert Snackbars im übergebenen CoroutineScope an. SnackbarHostState
 * koordiniert wartende Meldungen. Sichtbar werden sie in einem SnackbarHost,
 * der diesen Zustand verwendet.
 */
class SnackbarController(
   private val _snackbarHostState: SnackbarHostState,
   private val _coroutineScope: CoroutineScope,
) {

   /**
    * Fordert eine kurze Meldung ohne zusätzliche Aktion an.
    */
   fun showMessage(message: String) {
      _coroutineScope.launch {
         _snackbarHostState.showSnackbar(
            message = message,
            duration = SnackbarDuration.Short,
         )
      }
   }

   /**
    * Fordert eine lange Fehlermeldung mit Schaltfläche zum Schließen an.
    */
   fun showError(error: String) {
      _coroutineScope.launch {
         _snackbarHostState.showSnackbar(
            message = error,
            withDismissAction = true,
            duration = SnackbarDuration.Long,
         )
      }
   }

   /**
    * Fordert eine Meldung mit Aktion an. Der Callback richtet
    * sich nach dem Ergebnis, das SnackbarHostState meldet.
    * Bei Cancellation der Anzeige können beide Callbacks ausbleiben.
    * @param onAction Wird bei ausgeführter Aktion aufgerufen.
    * @param onDismiss Wird bei SnackbarResult.Dismissed aufgerufen.
    */
   fun showAction(
      message: String,
      actionLabel: String,
      onAction: () -> Unit,
      onDismiss: () -> Unit = {},
   ) {
      _coroutineScope.launch {
         val result = _snackbarHostState.showSnackbar(
            message = message,
            actionLabel = actionLabel,
            duration = SnackbarDuration.Long,
         )

         when (result) {
            SnackbarResult.ActionPerformed -> onAction()
            SnackbarResult.Dismissed -> onDismiss()
         }
      }
   }
}

/**
 * Behält einen Controller für denselben [snackbarHostState] in der Composition.
 * Die Anzeige-Coroutines verwenden den an diese Composition gebundenen Scope.
 */
@Composable
fun rememberSnackbarController(
   snackbarHostState: SnackbarHostState,
): SnackbarController {
   val coroutineScope = rememberCoroutineScope()

   return remember(snackbarHostState, coroutineScope) {
      SnackbarController(
         _snackbarHostState = snackbarHostState,
         _coroutineScope = coroutineScope,
      )
   }
}

/*
 * Didaktik
 * SnackbarHostState.showSnackbar() ist eine suspend-Funktion. Der Controller
 * hat dafür einen eigenen CoroutineScope. Aufrufer nutzen normale
 * Funktionen.
 *
 * Der Name der Funktion sagt, welche Art von Snackbar erscheint:
 *
 *    showMessage() -> kurze Information
 *    showError()   -> lange Fehlermeldung mit Schließen-Button
 *    showAction()  -> Meldung mit Aktion, etwa Löschen oder Rückgängig
 *
 * Ein eigener Nachrichtentyp ist deshalb nicht nötig. Er würde dieselbe
 * Information noch einmal abbilden.
 *
 * Liegt der Controller oberhalb von NavDisplay, überlebt sein Scope den
 * Wechsel zwischen Screens. SnackbarHostState reiht gleichzeitige Snackbars
 * selbst ein. Eine eigene Warteschlange mit IDs braucht es nicht.
 *
 * Der Controller bekommt fertige Strings. Ressourcen löst schon das
 * ViewModel mit IStringProvider auf.
 *
 * showAction unterscheidet zwei Ergebnisse. ActionPerformed ruft onAction
 * auf, Dismissed ruft onDismiss auf. Eine Rückfrage vor dem Löschen und Undo
 * nach dem Löschen nutzen dieselbe Technik.
 *
 * Lernziele
 * - Sie können eine suspend-Funktion hinter einer normalen Funktion
 *   verbergen.
 * - Sie können Meldungen über mehrere Screens hinweg anzeigen.
 * - Sie können Rückfrage und Undo mit einer Action-Snackbar umsetzen.
 */
