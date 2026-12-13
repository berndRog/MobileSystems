package de.rogallab.mobile.shared.ui.removal

import de.rogallab.mobile.shared.domain.IVisualRemoval

/**
 * Speichert den temporären Löschzustand für eine Listenfunktion.
 *
 * Das Delegate hält die aktuelle Quellliste, die nur in der UI ausgeblendeten IDs
 * und die Elemente mit noch ausstehender Persistenzentscheidung. Es greift
 * auf kein Repository zu und sendet keine UI-Effects.
 */
class VisualRemovalDelegate<T>(
   private val idOf: (T) -> String,
) : IVisualRemoval<T> {

   // Hält die zuletzt vom ViewModel empfangene persistente Quellliste.
   private var _items: List<T> = emptyList()

   // Nur aus der sichtbaren UI-Liste ausgeblendete IDs.
   private val _hiddenIds = mutableSetOf<String>()

   // Elemente, die durch Undo wiederhergestellt oder später vom ViewModel persistiert werden können.
   private val _pendingItems = mutableMapOf<String, T>()

   // Aktualisiert die persistente Quellliste und gibt ausgeblendete IDs frei, sobald die Quelle
   // bestätigt, dass ein übernommenes Element nicht mehr existiert.
   override fun update(items: List<T>) {
      _items = items

      val itemIds = items.mapTo(mutableSetOf(), idOf)

      _hiddenIds.removeAll { id ->
         id !in _pendingItems && id !in itemIds
      }
   }

   // Startet ein temporäres Entfernen. Wiederholte Löschanforderungen für dasselbe Element
   // werden ignoriert, damit nur eine Undo-Operation entsteht.
   override fun remove(item: T): Boolean {
      val id = idOf(item)
      if (id in _pendingItems) return false

      _pendingItems[id] = item
      _hiddenIds += id
      return true
   }

   // Bricht ein ausstehendes Entfernen ab und macht das Element sofort wieder sichtbar.
   override fun undo(id: String): Boolean {
      if (_pendingItems.remove(id) == null) return false

      _hiddenIds.remove(id)
      return true
   }

   // Liefert das ursprüngliche Element für die spätere Repository-Operation.
   override fun pending(id: String): T? =
      _pendingItems[id]

   // Beendet die Undo-Phase nach erfolgreicher Persistenz. Falls die neueste Quellliste
   // das Entfernen bereits bestätigt, kann die temporär ausgeblendete ID jetzt freigegeben werden.
   override fun commit(id: String) {
      _pendingItems.remove(id)

      if (_items.none { item -> idOf(item) == id }) {
         _hiddenIds.remove(id)
      }
   }

   // Stellt den sichtbaren Zustand nach fehlgeschlagener Persistenz wieder her.
   override fun restore(id: String) {
      _pendingItems.remove(id)
      _hiddenIds.remove(id)
   }

   // Leitet die sichtbare Liste aus den neuesten Quelldaten und dem temporären Filter ab.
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
 *   die bei Ablauf des Undo-Fensters noch persistiert gelöscht werden können.
 *
 * - remove(...) verändert deshalb nur den temporären Zustand. undo(...) kann
 *   diesen Zustand vollständig zurücknehmen, ohne eine Repository-Operation
 *   rückgängig machen zu müssen.
 *
 * - Nach erfolgreicher Persistenz beendet commit(...) den Pending-Zustand.
 *   Solange das Objekt im zuletzt bekannten Repository-Stand noch vorhanden ist,
 *   bleibt seine id verborgen. Hat update(...) die Löschung bereits vorher
 *   bestätigt, kann commit(...) den Hidden-Zustand unmittelbar freigeben.
 *
 * - Damit spielt es keine Rolle, ob die neue Repository-Liste kurz vor oder
 *   kurz nach dem erfolgreichen Rückgabewert von remove(...) eintrifft. Der
 *   Delegate hält beide möglichen Reihenfolgen konsistent.
 *
 * - Nach einem Persistenzfehler entfernt restore(...) dagegen sowohl Pending-
 *   als auch Hidden-Zustand. Das ViewModel kann die sichtbare Liste anschließend
 *   neu veröffentlichen und zusätzlich einen ShowError-Effect erzeugen.
 *
 * - Der Delegate besitzt bewusst keinen StateFlow und keine Coroutines. Der
 *   beobachtbare Screen-State bleibt vollständig im jeweiligen ViewModel.
 *
 * Lernziele:
 *
 * - Temporären UI-Zustand in einer wiederverwendbaren Komponente kapseln.
 * - Delegation durch Komposition statt ViewModel-Vererbung einsetzen.
 * - Persistenzverantwortung weiterhin im ViewModel bzw. Repository belassen.
 * - Unterschiedliche Reihenfolgen asynchroner Zustandsänderungen berücksichtigen.
 * - Undo implementieren, bevor eine destruktive Persistenzoperation erfolgt.
 */
