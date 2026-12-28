package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.add
import de.rogallab.mobile.shared.ui.navigation.remove
import de.rogallab.mobile.shared.ui.navigation.logNavigationOperation

/**
 * Ändert die Tab-Auswahl oder den Backstack der aktiven Destination.
 * Die Anwendung übergibt die fachlichen Ziele und führt
 * Speicher- oder Abbruchaktionen selbst aus.
 */
class MultiNavigator(
   private val _navigationState: MultiNavigationState,
) {
   /**
    * Wählt einen konfigurierten Tab. Auch die erneute Auswahl desselben Keys
    * erhält alle Backstacks und den PopReason.
    */
   fun selectTab(key: TopLevelKey) {
      // Beim Tabwechsel und bei erneuter Auswahl bleiben
      // alle Backstacks erhalten.
      _navigationState.selectedTopLevelState.value = key
      logNavigationOperation("select tab", key, _navigationState.backStack)
   }

   /**
    * Hängt [destination] an den Backstack des konfigurierten [owner] an.
    * @param from Key des auslösenden Visits.
    * @return `true` bei einem Push, `false` bei inaktivem Owner
    *    oder abweichendem obersten Key.
    */
   fun navigateTo(
      owner: TopLevelKey,
      from: NavKey,
      destination: NavKey,
   ): Boolean {
      // Callbacks verdeckter Entries, inaktiver Owner oder früherer
      // Visits werden abgelehnt.
      if (!_navigationState.isActive(owner = owner, key = from)) return false
      add(
         destination = destination,
         backStack = _navigationState.backStacks.getValue(owner),
      )
      return true
   }

   /**
    * Entfernt den obersten Entry des konfigurierten [owner],
    * wenn [from] aktiv ist und über dem Root Entry liegt.
    * Bei einem akzeptierten Pop übernimmt der Zustand [reason].
    * @return `true`, wenn der Entry entfernt wurde.
    */
   fun navigateBack(
      owner: TopLevelKey,
      from: NavKey,
      reason: PopReason = PopReason.CANCEL,
   ): Boolean {
      val stack = _navigationState.backStacks.getValue(owner)

      // Nur der aktive Visit darf sich schließen.
      // Sein Root Entry bleibt erhalten.
      if (!_navigationState.isActive(owner = owner, key = from) || stack.size <= 1) return false

      // Erst ein akzeptierter Pop übernimmt den neuen PopReason.
      _navigationState.popReason = reason
      remove(stack)
      return true
   }

   /**
    * Setzt den PopReason auf CANCEL. Entfernt zuerst einen Detail-Entry
    * im ausgewählten Backstack. An dessen Root Entry wechselt der Navigator
    * gegebenenfalls zum Start-Tab.
    * @return `false` am Root Entry des Start-Tabs, sonst `true`.
    */
   fun onSystemBack(): Boolean {
      // System Back setzt CANCEL auch am Root Entry des Start-Tabs.
      _navigationState.popReason = PopReason.CANCEL

      // Solange der ausgewählte Backstack einen Detail-Entry hat,
      // wird dieser entfernt.
      if (_navigationState.backStack.size > 1) {
         remove(_navigationState.backStacks.getValue(_navigationState.selectedTopLevel))
         return true
      }

      // Vom Root Entry eines anderen Tabs geht es zum Start-Tab.
      // Alle Backstacks bleiben erhalten.
      if (_navigationState.selectedTopLevel != _navigationState.startTopLevel) {
         val from = _navigationState.selectedTopLevel
         _navigationState.selectedTopLevelState.value = _navigationState.startTopLevel
         logNavigationOperation(
            "back to start from $from",
            _navigationState.backStack.lastOrNull(),
            _navigationState.backStack,
         )
         return true
      }

      // Am Root Entry des Start-Tabs entscheidet der Aufrufer
      // über das Ende der Activity.
      return false
   }

   fun logStacks(operation: String) {
      _navigationState.backStacks.forEach { (key, stack) ->
         logNavigationOperation("$operation $key", stack.lastOrNull(), stack)
      }
   }
}

/*
 * Didaktik
 * Ein Ziel kann in einen anderen Bereich führen, etwa von einer Person zu
 * einem Fahrzeug. Die Owner-Prüfung merkt sich, woher der Aufruf kam. So
 * bleibt der Backstack der Personen zuständig.
 *
 * Der Guard prüft den Visit erst, wenn der Callback ausgeführt wird. Ein
 * später Effect kann so den aktuellen Visit nicht beenden.
 *
 * Lernziele
 * - Sie können erklären, wozu ein Ziel seinen Owner kennt.
 * - Sie können einen Callback an seinen Visit binden.
 */
