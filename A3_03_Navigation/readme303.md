# A3_03_Navigation

## Purpose and prerequisites

This module connects the person list and create/detail form using **Navigation 3**. In A3_02, effects originating from the ViewModel display messages or errors in a Snackbar. A3_03 extends this mechanism: **the ViewModel emits a navigation effect, and the navigation layer changes the back stack.** Screens no longer need to be selected manually in `MainActivity`.

Students should understand the Material 3 UI from A3_01 and the State–Intent–Effect flow, adapters, and Snackbar handling from A3_02.

## Learning objectives

After studying the module, students should be able to:

- Trace a user action through an intent and ViewModel effect to a navigation callback and back-stack change.
- Describe destinations using serializable `NavKey` types and pass a person ID to a shared create/detail destination.
- Explain the roles of `rememberNavBackStack`, `NavDisplay`, and `entryProvider`.
- Distinguish navigation effects from message/error effects and route each to the responsible UI component.
- Explain how entry decorators support saveable Compose state and ViewModels per navigation entry.
- Keep Snackbar output available across screen changes and distinguish Save and Cancel through their back-navigation reasons and animations.

## Concrete navigation flow

**UI action → Intent → ViewModel → navigation effect → adapter callback → `AppNavigation` → back stack**

| Trigger | Effect emitted by the ViewModel | Result in `AppNavigation` |
| --- | --- | --- |
| Create FAB | `PeopleEffect.NavigateTo(null)` | Add `PersonKey(null)`; open an empty form |
| Tap a person's `Card` | `PeopleEffect.NavigateTo(personId)` | Add `PersonKey(personId)`; load the existing person |
| Successful Save | `ShowMessage`, then `NavigateBack(BackReason.Save)` | Start Snackbar output and remove the form entry |
| Cancel | `NavigateBack(BackReason.Cancel)` | Remove the form entry without saving |

A failed save emits `ShowError` and keeps the form open. Navigation follows successful persistence. The form's toolbar arrow triggers Save when the form is available; during a load failure it triggers Cancel. System Back is handled directly by `NavDisplay.onBack`, which removes the current entry with the Cancel animation.

## Didactic approach

Keep the person example and effect infrastructure familiar, then introduce the back stack as the new concept. `PeopleKey` represents the list and remains the root. `PersonKey` carries an optional ID: `null` selects create mode; an existing ID selects detail mode. Koin supplies the corresponding ViewModel with that ID.

`AppNavigation` starts with `rememberNavBackStack(PeopleKey)`. Adding a key opens a destination; removing the last key returns to the previous destination. The removal helper preserves the root. Adapters translate concrete effects into callbacks, while `AppNavigation` owns the back-stack operations. ViewModels remain independent of Navigation 3 APIs.

Message effects follow a separate path to SnackbarController. AppNavigation owns shared SnackbarHostState and a controller scope above NavDisplay. Adapters own their Scaffolds; only the active entry composes a SnackbarHost. Save confirmations and queued messages survive destination changes. State collection remains lifecycle-aware; load failures remain in state. Missing people offer Back, repository failures offer Retry.

Save uses a horizontal return animation; Cancel fades the previous screen in while the form exits downward. A separate scale/fade transition supports predictive Back.

## Generalized effect handling

As in A3_02, each ViewModel uses an `EffectDispatcher` with its existing `EffectDelegate`. `launchShowError` and `launchEmit` start delivery outside a coroutine; `showError`, `showMessage`, and `emit` use the coroutine already running. The save confirmation is sent before back navigation. The completion handler only resets `isSaving`, including cancellation; it starts no coroutine.

The dispatcher resolves ordinary message resources and logs their failures. Persistent load failures remain in UiState. Navigation remains a project-specific, typed effect. Cancellation produces no user message.

## Suggested learning path

1. **Trace Create and Detail:** Follow both actions from `PeopleViewModel` through `PeopleAdapter` to `AppNavigation` and compare their `PersonKey` values.
2. **Inspect the stack:** Open a person, return, and compare the logged add/pop operations. Explain why `PeopleKey` remains.
3. **Compare outcomes:** Save successfully, cancel, and examine the failed-save path in `PersonBackEffectTest`. Relate effects, Snackbar output, and navigation.
4. **Explain ownership:** Sketch which component owns application state, effect handling, the back stack, and Snackbar output. Consult `NavigationEffectTest` for the emitted destination IDs.

A3_04 builds on this working navigation flow by adding swipe-to-detail and swipe-to-delete with Snackbar confirmation. Undo follows in A3_05.

Source basis: [MobileSystems, revision 6e82a97](https://github.com/berndRog/MobileSystems/tree/6e82a973e40dfe863076ac227a70fca73396e8b4/A3_03_Navigation).

## Common navigation and Scaffold standard

AppNavigation() internally creates one back stack, the pop reason and permanently decorated entries. Existing AppTiming supplies transition duration. AppNavEntryProvider reactively reads the same live List<NavKey> inside entry composition and reports (originating key, destination) or (originating key, PopReason). Only AppNavigation checks freshness and calls add/remove in BackStackOperations; operations preserve PeopleKey and log the resulting stack. NavigationAnimations only defines transitions.

NavigationKeys.kt replaces NavKeys.kt. PersonKey contains personId and a serialized entryId created for each navigation request. Separate visits to the same person retain independent ViewModels and saveable state. Guards use value equality including visit identity: restored equal keys remain valid, while late effects from old visits cannot close a new visit. rememberDecoratedNavEntries combines saveable-state and ViewModelStore decorators with the provider; NavDisplay receives entries.

```text
AppNavigation: back stack, decorators, transitions, shared Snackbar state/controller scope
└─ NavDisplay
   ├─ PeopleAdapter: Scaffold → TopAppBar, active SnackbarHost, FAB → PeopleScreen
   └─ PersonAdapter: Scaffold + IME → TopAppBar, active SnackbarHost → PersonScreen/overlay
```

PeopleAdapter passes Scaffold padding directly to PeopleScreen. PersonAdapter applies imePadding to the entire Scaffold; the form scrolls inside its content area. innerPadding is applied and consumed once. Loading Boxes align progress; the existing form Box supports the saving overlay and interaction blocker. Standard insets replace the outer Scaffold and manual Snackbar/FAB clearance calculations. At most one host owns the shared state during transitions. Host changes restart the full current-message timeout; that possible extension is accepted. Messages and queued operations remain in the central controller/state without a custom countdown.

A3_03 keeps its existing interaction rules: toolbar Back and the Save button request Save. Successful Save emits confirmation followed by NavigateBack(BackReason.Save), producing a SAVE pop. Failed Save keeps the editor open. Cancel clears input and produces a CANCEL pop. System Back returns without saving through the NavDisplay fallback; BackHandler consumes it during saving. This direct return needs no image-session closing logic from A4_01. Cancelling predictive Back changes neither stack nor pop reason. Android system Back at the sole root still finishes the Activity; operation-level root protection is separate.

Repository, data supply and persistence remain unchanged. Existing direct deletion is retained. No image picking, camera, gallery, image session, swipe, delete confirmation, undo or read model is added. Teaching stays focused on navigation, entry state, adapter ownership and Save/Cancel return navigation.

BackStackOperationsTest covers independent visits, key serialization, root protection and logging. AppNavigationTest uses isolated repository ports for create/edit, Save/Cancel/Back, failed Save and retry, busy guards, Snackbar queues, host uniqueness, insets, IME, restored equal keys, late closing effects and completed/cancelled predictive Back. Key serialization and provider tests do not replace full process-death restoration; that remains a separate device check.
