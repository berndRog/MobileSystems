package de.rogallab.mobile.ui.navigation.comp

import androidx.navigation3.runtime.NavEntry
import androidx.compose.material3.SnackbarHostState
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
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
 * Maps serializable keys to adapters and NavEntry-scoped Koin ViewModels.
 * Converts feature callbacks to host navigation/Snackbar actions without persisting data.
 */
fun appNavEntryProvider(
   backStack: List<NavKey>,
   snackbarHostState: SnackbarHostState,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onConfirmRemove: (String, String, () -> Unit) -> Unit,
   onNavigateBack: (NavKey, PopReason) -> Unit,
   onNavigateTo: (NavKey, NavKey) -> Unit,
): (NavKey) -> NavEntry<NavKey> = entryProvider<NavKey> {
   // Root destination: list of people.
   entry<PeopleKey> { peopleKey ->
      val peopleViewModel = koinViewModel<PeopleViewModel>()

      PeopleAdapter(
         viewModel = peopleViewModel,
         snackbarHostState = snackbarHostState,
         // Read SnapshotStateList here during composition, not when constructing the provider.
         isActiveDestination = backStack.lastOrNull() == peopleKey,

         onMessage = onMessage,
         onError = onError,

         // Capture the id for the Snackbar action; dismissal does not send this intent.
         onConfirmRemove = { message, actionLabel, personId ->
            onConfirmRemove(message, actionLabel) {
               peopleViewModel.onIntent(PeopleIntent.ConfirmRemove(personId))
            }
         },

         // null -> create, id -> detail/edit.
         onNavigateTo = { personId ->
            // Ignore navigation requests from a list entry that is no longer on top.
            if (backStack.lastOrNull() == peopleKey) {
               onNavigateTo(peopleKey, PersonKey(personId))
            }
         },
      )
   }

   // Shared destination for create and edit.
   entry<PersonKey> { personKey ->
      val personViewModel = koinViewModel<PersonViewModel> {
         parametersOf(personKey.personId)
      }

      PersonAdapter(
         viewModel = personViewModel,
         snackbarHostState = snackbarHostState,
         // Compare this concrete entry, including editor identity, rather than its key type.
         isActiveDestination = backStack.lastOrNull() == personKey,

         onMessage = onMessage,
         onError = onError,

         onNavigateBack = { reason ->
            // Only the current editor entry may close itself after an asynchronous action.
            if (backStack.lastOrNull() == personKey) {
               onNavigateBack(personKey, when (reason) {
                  BackReason.Save -> PopReason.SAVE
                  BackReason.Cancel -> PopReason.CANCEL
               })
            }
         },
      )
   }
}

/*
 * Didaktik und Lernziele
 *
 * Der EntryProvider verbindet NavKeys mit Adaptern und ihren ViewModels.
 * NavEntry-gebundene ViewModelStores isolieren die Zustände verschiedener Editoren.
 * Der gemeinsame SnackbarHostState wird an beide Adapter weitergereicht.
 * Das Backstack-Ende wird erst im komponierten Entry gelesen; dadurch bleibt
 * isActiveDestination reaktiv, auch wenn beide Ziele während einer Transition leben.
 * Der vollständige Key inklusive entryId unterscheidet auch Besuche derselben Person.
 * Callbacks übertragen den auslösenden Key; nur AppNavigation verändert den Stack.
 * Wertgleichheit bleibt auch bei wiederhergestellten Key-Instanzen erhalten;
 * identische Keys teilen entsprechend Navigation 3 denselben Entry-Content.
 * Host-Callbacks kapseln Backstack und Snackbar. Die Löschbestätigung sendet
 * erst nach Wahl der Snackbar-Action den Bestätigungs-Intent zum Listen-ViewModel.
 * BackReason wird hier in den Darstellungsgrund für die Pop-Animation übersetzt.
 */
