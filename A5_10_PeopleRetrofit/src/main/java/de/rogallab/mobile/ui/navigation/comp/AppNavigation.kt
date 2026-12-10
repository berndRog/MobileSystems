package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.entryProvider
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.ui.navigation.PeopleKey
import de.rogallab.mobile.ui.navigation.PersonKey
import de.rogallab.mobile.ui.navigation.PopReason
import de.rogallab.mobile.ui.people.create_detail.BackReason
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.create_detail.comp.PersonAdapter
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import de.rogallab.mobile.ui.people.list.comp.PeopleAdapter
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * [navState] holds back stacks, selected tab and pop reason in a testable class.
 * The app uses the default; tests may pass their own state to drive the real navigation.
 */
@Composable
fun AppNavigation(
   navState: AppNavigationState = rememberAppNavigationState(),
) {
   // List ViewModel lives above the navigation, like in the multi-tab apps.
   val peopleViewModel = koinViewModel<PeopleViewModel>()

   // Common Snackbar state; the controller survives destination changes.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(snackbarHostState)

   // Log the initial (or restored) state of the back stack once.
   LaunchedEffect(Unit) { navState.logStacks("initial") }

   // Called once per tab (here: only PeopleKey); owner is the tab whose stack contains the entry.
   AppNavDisplay(navState) { owner ->
      entryProvider {
         entry<PeopleKey> { key ->
            PeopleAdapter(
               viewModel = peopleViewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navState.isActive(owner, key),
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
               // Capture the id for the Snackbar action; dismissal does not send this intent.
               onConfirmRemove = { message, actionLabel, personId ->
                  snackbarController.showAction(
                     message = message,
                     actionLabel = actionLabel,
                     onAction = { peopleViewModel.onIntent(PeopleIntent.ConfirmRemove(personId)) },
                  )
               },
               // null -> create, id -> detail/edit.
               onNavigateTo = { personId -> navState.navigateTo(owner, key, PersonKey(personId)) },
            )
         }
         entry<PersonKey> { key ->
            // Detail ViewModel belongs to this entry (ViewModelStore decorator).
            val viewModel = koinViewModel<PersonViewModel> { parametersOf(key.personId) }
            PersonAdapter(
               viewModel = viewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navState.isActive(owner, key),
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
               onNavigateBack = { reason -> navState.navigateBack(owner, key, reason.toPopReason()) },
            )
         }
      }
   }
}

// Feature result (save/cancel) -> presentation reason for the pop animation.
private fun BackReason.toPopReason(): PopReason = when (this) {
   BackReason.Save -> PopReason.SAVE
   BackReason.Cancel -> PopReason.CANCEL
}

/*
 * Didaktik und Lernziele
 *
 * A5_10 ist der einfachste Fall des gemeinsamen Navigationskerns: ein Top-Level-Key,
 * ein Backstack, keine BottomNavigation. AppNavigation beschreibt nur die App:
 * welches ViewModel, welche Snackbar und welcher Key welchen Adapter zeigt.
 * Die Technik steckt in AppNavDisplay (dekorierte Entries, NavDisplay, Zurück,
 * Transitionen) und AppNavigationState (Stack, Guards, PopReason).
 * Aufbau wie in A5_02, A5_11 und A5_12; dort kommen weitere Tabs hinzu.
 *
 * isActive prüft Besitzer und Stack-Ende erst beim Aufruf. Der vollständige Key
 * inklusive Besuchs-ID unterscheidet auch Besuche derselben Person; wertgleiche
 * wiederhergestellte Keys behalten ihre Entry-Zuordnung. Nur der aktive Entry
 * komponiert einen SnackbarHost. Zurück an der Wurzel beendet die App.
 *
 * Snackbar-State und Controller-Scope leben oberhalb von NavDisplay und überleben
 * Zielwechsel. Material 3 startet beim Hostwechsel den Timeout der aktuellen
 * Meldung neu; Meldung, Queue und Action bleiben im gemeinsamen State.
 * Die Action einer Löschbestätigung sendet ConfirmRemove; Ablauf und Dismiss
 * verändern keine Daten. BackReason wird in den PopReason der Animation übersetzt.
 */
