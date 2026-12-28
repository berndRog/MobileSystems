package de.rogallab.mobile.shared.ui.undo

import de.rogallab.mobile.shared.domain.IVisualRemoval

/**
 * Hält vorgemerkte Entfernungen und blendet ihre IDs aus der aktuellen
 * Quellliste aus. Repository-Aufrufe und UI-Effects führt der Aufrufer aus.
 * @param _idOf Liefert die stabile ID, mit der Einträge aus
 *    aufeinanderfolgenden Listen abgeglichen werden.
 */
class VisualRemovalDelegate<T>(
   private val _idOf: (T) -> String,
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

      val itemIds = items.mapTo(mutableSetOf(), _idOf)

      _hiddenIds.removeAll { id ->
         id !in _pendingItems && id !in itemIds
      }
   }

   // Merkt die Entfernung vor. Eine weitere Anforderung für dieselbe ID
   // wird abgelehnt, solange bereits ein Undo offen ist.
   override fun remove(item: T): Boolean {
      val id = _idOf(item)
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

      if (_items.none { item -> _idOf(item) == id }) {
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
         _idOf(item) in _hiddenIds
      }
}

/*
 * Didaktik
 * VisualRemovalDelegate verwaltet nur den Zustand einer vorläufigen
 * Entfernung. Er kennt kein Repository, keinen UiState, keine Snackbar und
 * kein Compose.
 *
 * Er führt drei Mengen. _items ist die zuletzt bekannte Liste aus der
 * Datenquelle. _hiddenIds nennt die Einträge, die gerade ausgeblendet sind.
 * _pendingItems hält die Einträge, die nach dem Undo-Fenster gelöscht werden
 * sollen.
 *
 * remove() ändert nur diesen Zustand. undo() nimmt ihn ganz zurück. Im
 * Repository ist nichts rückgängig zu machen.
 *
 * Nach einem erfolgreichen Löschen hebt commit() die Vormerkung auf. Solange
 * die Quellliste den Eintrag noch enthält, bleibt er ausgeblendet. Kam die
 * neue Liste über update() schon an, gibt commit() die ID sofort frei. Die
 * Reihenfolge von neuer Liste und Löschergebnis spielt so keine Rolle.
 *
 * Nach einem Fehler beim Löschen hebt restore() Vormerkung und Ausblendung
 * auf. Das ViewModel zeigt die Liste dann neu und meldet den Fehler.
 *
 * Der Delegate hat bewusst keinen StateFlow und keine Coroutines. Den State
 * des Screens hält allein das ViewModel.
 *
 * Lernziele
 * - Sie können vorläufigen UI-Zustand in einer eigenen Klasse kapseln.
 * - Sie können Undo umsetzen, bevor das Löschen gespeichert wird.
 * - Sie können zwei mögliche Reihenfolgen asynchroner Ereignisse
 *   berücksichtigen.
 */
