package de.rogallab.mobile.shared.domain

/**
 * Verwaltet vorläufige Entfernungen unabhängig von Repository und UI.
 * Der Aufrufer entscheidet, wann er die Löschung persistiert
 * oder rückgängig macht. Die sichtbare Liste wird aus der letzten Quellliste
 * und den ausgeblendeten IDs abgeleitet.
 */
interface IVisualRemoval<T> {

   /**
    * Übernimmt die neueste Quellliste. Vorgemerkte Entfernungen
    * bleiben ausgeblendet.
    */
   fun update(items: List<T>)

   /**
    * Blendet [item] aus und merkt es für die spätere Löschung vor.
    * @return `false`, wenn bereits eine Entfernung für dieselbe
    *    ID vorgemerkt ist.
    */
   fun remove(item: T): Boolean

   /**
    * Hebt die vorgemerkte Entfernung für [id] auf.
    * @return `false`, wenn keine Vormerkung vorlag.
    */
   fun undo(id: String): Boolean

   /**
    * Liefert den vorgemerkten Eintrag für [id] oder `null`.
    */
   fun pending(id: String): T?

   /**
    * Bestätigt die erfolgreiche Löschung. Die ID bleibt ausgeblendet,
    * solange sie in der zuletzt übernommenen Quellliste noch vorkommt.
    */
   fun commit(id: String)

   /**
    * Beendet die vorläufige Entfernung nach einem fehlgeschlagenen
    * Schreibvorgang. Ist die ID noch in der Quellliste vorhanden,
    * wird der Eintrag wieder sichtbar.
    */
   fun restore(id: String)

   // Liefert die aktuelle Quellliste ohne die vorübergehend
   // ausgeblendeten Elemente.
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
