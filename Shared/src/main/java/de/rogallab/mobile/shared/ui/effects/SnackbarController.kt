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
   private val snackbarHostState: SnackbarHostState,
   private val coroutineScope: CoroutineScope,
) {

   /**
    * Fordert eine kurze Meldung ohne zusätzliche Aktion an.
    */
   fun showMessage(message: String) {
      coroutineScope.launch {
         snackbarHostState.showSnackbar(
            message = message,
            duration = SnackbarDuration.Short,
         )
      }
   }

   /**
    * Fordert eine lange Fehlermeldung mit Schaltfläche zum Schließen an.
    */
   fun showError(error: String) {
      coroutineScope.launch {
         snackbarHostState.showSnackbar(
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
      coroutineScope.launch {
         val result = snackbarHostState.showSnackbar(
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
         snackbarHostState = snackbarHostState,
         coroutineScope = coroutineScope,
      )
   }
}

/*
 * Didaktik und Lernziele
 *
 * - SnackbarHostState.showSnackbar() ist suspendierend.
 *   Der Controller kapselt den benötigten CoroutineScope, sodass Aufrufer
 *   normale Funktionen verwenden.
 *
 * - Die drei öffentlichen Methoden beschreiben bereits die Art der Snackbar:
 *
 *      showMessage() -> kurze Informationsmeldung
 *      showError()   -> lange Fehlermeldung mit Dismiss-Schaltfläche
 *      showAction()  -> Meldung mit Aktion, z. B. Delete oder Undo
 *
 *   Ein zusätzliches Nachrichtenobjekt mit eigenem Typ ist deshalb nicht
 *   erforderlich. Die Information wäre sonst doppelt modelliert.
 *
 * - Erzeugt die Anwendung den Controller oberhalb von NavDisplay, überdauert
 *   sein Scope den Wechsel zwischen PeopleScreen und PersonScreen.
 *
 * - SnackbarHostState übernimmt die Verwaltung gleichzeitig angeforderter
 *   Snackbars. Eine eigene Message-Queue, IDs und MessageConsumed-Intents sind
 *   nicht erforderlich.
 *
 * - Der Controller arbeitet ausschließlich mit fertigen Strings. Ressourcen
 *   werden bereits im ViewModel über IStringProvider aufgelöst.
 *
 * - showAction unterscheidet die beiden Ergebnisse einer Action-Snackbar:
 *
 *      ActionPerformed -> onAction()
 *      Dismissed       -> onDismiss()
 *
 *   In A3_04 bestätigt ActionPerformed eine angeforderte Löschung; Dismissed
 *   lässt den Datensatz unverändert. In A3_05 wird dieselbe Infrastruktur für
 *   Undo bzw. das endgültige Repository-Commit verwendet.
 *
 * Lernziele:
 *
 * - Suspendierende UI-Aufrufe hinter normalen Funktionen kapseln.
 * - SnackbarHostState als vorhandene Material-3-Infrastruktur wiederverwenden.
 * - Screenübergreifende Meldungen ohne Coordinator-ViewModel anzeigen.
 * - Unterschiedliche Snackbar-Varianten durch klar benannte
 *    Funktionen abbilden.
 * - Bestätigung und Undo über dieselbe Action-Snackbar-Infrastruktur abbilden.
 */
