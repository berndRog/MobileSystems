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
 * Didaktik
 * IVisualRemoval beschreibt nur die Operationen für eine vorläufige
 * Entfernung. Das Interface kennt keine Person, kein Room, keine Snackbar,
 * kein Compose und keine Coroutines.
 *
 * Das ViewModel implementiert das Interface nicht selbst. Es bekommt ein
 * IVisualRemoval<T> als Abhängigkeit und ruft dessen Funktionen auf. Das
 * ist Delegation durch Komposition.
 *
 * Beim EffectDelegate ist es anders. Dort übernimmt das ViewModel mit "by"
 * das Interface. Hier wird das ViewModel nicht selbst zu einem
 * IVisualRemoval<T>.
 *
 * Lernziele
 * - Sie können Delegation mit "by" von Delegation durch Komposition
 *   unterscheiden.
 * - Sie können eine klar begrenzte Aufgabe hinter einem kleinen Interface
 *   verbergen.
 */
