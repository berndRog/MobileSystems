package de.rogallab.mobile.shared.ui.removal

import de.rogallab.mobile.shared.domain.IVisualRemoval

/**
 * Hält vorgemerkte Entfernungen und blendet ihre IDs aus der aktuellen
 * Quellliste aus. Repository-Aufrufe und UI-Effects führt der Aufrufer aus.
 * @param idOf Liefert die stabile ID, mit der Einträge aus aufeinanderfolgenden
 *    Listen abgeglichen werden.
 */
class VisualRemovalDelegate<T>(
   private val idOf: (T) -> String,
) : IVisualRemoval<T> {

   // Zuletzt vom ViewModel gelieferte Quellliste.
   private var _items: List<T> = emptyList()

   // IDs der Einträge, die nur in der Oberfläche ausgeblendet sind.
   private val _hiddenIds = mutableSetOf<String>()

   // Vorgemerkte Einträge für Undo oder die spätere Löschung.
   private val _pendingItems = mutableMapOf<String, T>()

   // Übernimmt die neue Quellliste. IDs endgültig gelöschter Einträge werden
   // freigegeben, sobald sie auch in der Quellliste fehlen.
   override fun update(items: List<T>) {
      _items = items

      val itemIds = items.mapTo(mutableSetOf(), idOf)

      _hiddenIds.removeAll { id ->
         id !in _pendingItems && id !in itemIds
      }
   }

   // Merkt die Entfernung vor. Eine weitere Anforderung für dieselbe ID
   // wird abgelehnt, solange bereits ein Undo offen ist.
   override fun remove(item: T): Boolean {
      val id = idOf(item)
      if (id in _pendingItems) return false

      _pendingItems[id] = item
      _hiddenIds += id
      return true
   }

   // Ist der Eintrag noch in der Quellliste, wird er nach Undo wieder sichtbar.
   override fun undo(id: String): Boolean {
      if (_pendingItems.remove(id) == null) return false

      _hiddenIds.remove(id)
      return true
   }

   // Liefert den vorgemerkten Eintrag für den späteren Repository-Aufruf.
   override fun pending(id: String): T? =
      _pendingItems[id]

   // Beendet die Undo-Phase nach erfolgreicher Löschung. Die ausgeblendete ID
   // kann sofort entfallen, falls der Eintrag auch in der Quellliste fehlt.
   override fun commit(id: String) {
      _pendingItems.remove(id)

      if (_items.none { item -> idOf(item) == id }) {
         _hiddenIds.remove(id)
      }
   }

   // Hebt die Ausblendung nach einem fehlgeschlagenen Repository-Aufruf auf.
   override fun restore(id: String) {
      _pendingItems.remove(id)
      _hiddenIds.remove(id)
   }

   // Die sichtbare Liste enthält nur Einträge aus der Quellliste
   // ohne ausgeblendete ID.
   override fun visibleItems(): List<T> =
      _items.filterNot { item ->
         idOf(item) in _hiddenIds
      }
}

/*
 * Didaktik und Lernziele
 *
 * - VisualRemovalDelegate kapselt ausschließlich den temporären Zustand einer
 *   visuellen Entfernung. Er kennt weder das Repository noch PeopleUiState,
 *   PeopleEffect, SnackbarController oder Compose.
 *
 * - _items enthält den zuletzt bekannten persistenten Ausgangszustand.
 *   _hiddenIds beschreibt davon abweichend nur, welche Einträge aktuell in der
 *   Oberfläche verborgen bleiben. _pendingItems hält zusätzlich die Objekte,
 *   die beim Ablauf des Undo-Fensters noch über das Repository zu löschen sind.
 *
 * - remove(...) verändert deshalb nur den temporären Zustand. undo(...) kann
 *   diesen Zustand vollständig zurücknehmen, ohne eine Repository-Operation
 *   rückgängig machen zu müssen.
 *
 * - Nach erfolgreicher Löschung hebt commit(...) die Vormerkung auf.
 *   Solange die Quellliste den Eintrag noch enthält, bleibt er ausgeblendet.
 *   Hat update(...) die Löschung schon bestätigt, kann commit(...) die ID
 *   sofort aus der Menge der ausgeblendeten Einträge entfernen.
 *
 * - Damit spielt es keine Rolle, ob die neue Repository-Liste kurz vor oder
 *   kurz nach der erfolgreichen Rückgabe des Löschaufrufs im Repository
 *   eintrifft. Der Delegate hält beide möglichen Reihenfolgen konsistent.
 *
 * - Nach einem Persistenzfehler hebt restore(...)
 *   Vormerkung und Ausblendung auf. Ist der Eintrag noch in der Quellliste,
 *   kann das ViewModel die sichtbare Liste anschließend neu veröffentlichen
 *   und zusätzlich einen ShowError-Effect erzeugen.
 *
 * - Der Delegate besitzt bewusst keinen StateFlow und keine Coroutines. Der
 *   beobachtbare Screen-State bleibt vollständig im jeweiligen ViewModel.
 *
 * Lernziele:
 *
 * - Temporären UI-Zustand in einer wiederverwendbaren Komponente kapseln.
 * - Delegation durch Komposition statt ViewModel-Vererbung einsetzen.
 * - Persistenzverantwortung weiterhin im ViewModel bzw. Repository belassen.
 * - Unterschiedliche Reihenfolgen asynchroner Zustandsänderungen
 *    berücksichtigen.
 * - Undo implementieren, bevor eine destruktive Persistenzoperation erfolgt.
 */
