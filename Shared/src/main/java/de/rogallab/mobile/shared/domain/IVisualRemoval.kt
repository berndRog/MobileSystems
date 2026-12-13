package de.rogallab.mobile.shared.domain

/**
 * Verwaltet Elemente, die vorübergehend aus einer sichtbaren Liste ausgeblendet sind, während eine
 * Undo-Operation noch möglich ist.
 *
 * Die Schnittstelle ist unabhängig von konkreter Entität, Repository oder UI-Toolkit.
 * Sie beschreibt nur den temporären Zustand zwischen sichtbarem Entfernen, Undo und der
 * abschließenden Persistenzergebnis.
 */
interface IVisualRemoval<T> {

   // Ersetzt die aktuelle persistente Quellliste.
   fun update(items: List<T>)

   // Blendet ein Element vorübergehend aus und merkt es für einen möglichen späteren Commit.
   // Liefert false, wenn dasselbe Element bereits aussteht.
   fun remove(item: T): Boolean

   // Bricht ein ausstehendes Entfernen ab und macht das Element wieder sichtbar.
   // Liefert false, wenn für die ID kein Entfernen aussteht.
   fun undo(id: String): Boolean

   // Liefert das Element, dessen abschließende Persistenzoperation noch aussteht.
   fun pending(id: String): T?

   // Markiert eine erfolgreiche Persistenzoperation als abgeschlossen. Der temporär
   // ausgeblendete Zustand endet, sobald die Quellliste das Entfernen bestätigt.
   fun commit(id: String)

   // Stellt ein Element nach einer fehlgeschlagenen Persistenzoperation wieder her.
   fun restore(id: String)

   // Liefert die persistente Quellliste ohne vorübergehend ausgeblendete Elemente.
   fun visibleItems(): List<T>
}

/*
 * Didaktik und Lernziele
 *
 * - IVisualRemoval beschreibt nur die Operationen für einen vorübergehenden
 *   visuellen Löschzustand. Die Schnittstelle kennt weder Person noch Room,
 *   Snackbar, Compose oder Coroutines.
 *
 * - Das ViewModel implementiert diese Schnittstelle bewusst nicht selbst.
 *   Stattdessen erhält es ein IVisualRemoval<T> als Abhängigkeit und ruft die
 *   benötigten Operationen explizit auf. Damit wird eine Aufgabe durch
 *   Komposition an ein spezialisiertes Objekt delegiert.
 *
 * - Diese Form unterscheidet sich von der Kotlin Interface Delegation mit
 *   "by", wie sie beim EffectDelegate verwendet wird. Das ViewModel wird also
 *   nicht selbst zu einem IVisualRemoval<T>.
 *
 * Lernziele:
 *
 * - Interface Delegation mit "by" von Delegation durch Komposition abgrenzen.
 * - Eine klar umrissene Verantwortung über ein kleines Interface kapseln.
 * - UI-, Persistenz- und temporären Bearbeitungszustand getrennt halten.
 */
