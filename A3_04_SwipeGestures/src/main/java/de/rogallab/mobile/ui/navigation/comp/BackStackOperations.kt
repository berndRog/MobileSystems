package de.rogallab.mobile.ui.navigation.comp

import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.shared.domain.utilities.Alog

private const val TAG = "<-BackStack"

/**
 * Eine Destination oben auf den Backstack legen.
 *
 * Das letzte Listenelement ist die aktuelle Destination; die angehängte
 * [destination] wird sofort sichtbar.
 *
 * @param destination die anzuzeigende Destination.
 * @param backStack der zu verändernde Backstack.
 */
internal fun add(
   destination: NavKey,
   backStack: MutableList<NavKey>,
) {
   // Am Listenende einfügen, damit die Destination aktuell wird.
   backStack.add(destination)

   logNavigationOperation("add", destination, backStack)
}

/**
 * Die aktuelle Destination aus dem Backstack entfernen.
 *
 * Die Root-Destination als erster Entry wird nie entfernt. Bleibt nur der Root,
 * wird der Aufruf ignoriert und lediglich protokolliert.
 *
 * @param backStack der zu verändernde Backstack.
 */
internal fun remove(
   backStack: MutableList<NavKey>,
) {
   if (backStack.size > 1) {
      // Die letzte Destination entfernen, damit die vorherige
      // zur aktuellen Destination wird.
      val removedDestination = backStack.removeLastOrNull()
      logNavigationOperation("remove", removedDestination, backStack)
   } else {
      // Nichts zu entfernen: Die Root-Destination muss im Backstack bleiben.
      logNavigationOperation(
         "remove ignored - root remains", backStack.lastOrNull(), backStack)
   }
}

/**
 * Eine Navigationsoperation mit dem vollständigen Backstack protokollieren.
 *
 * Beispielausgabe:
 * `add: PersonKey(personId=null) | stack(2) = [PeopleKey -> PersonKey(personId=null)]`
 *
 * @param operation Kurzer Operationsname, etwa "add" oder "pop".
 * @param destination die hinzugefügte oder entfernte Destination oder null.
 * @param backStack der Backstack nach der Operation.
 */
internal fun logNavigationOperation(
   operation: String,
   destination: NavKey?,
   backStack: List<NavKey>,
) {
   val destinationText = destination?.toString() ?: "none"
   val stackText = backStack.joinToString(
      separator = " -> ",
      prefix = "[",
      postfix = "]",
   )

   Alog.d(TAG, "$operation: $destinationText | stack(${backStack.size}) = $stackText")
}

/*
 * Didaktik und Lernziele
 *
 * - Ein Navigation-3-Back-Stack ist nichts anderes als eine Liste von NavKey.
 *   Das letzte Element ist das aktuelle Ziel:
 *
 *      [PeopleKey]                          -> Liste sichtbar
 *      [PeopleKey, PersonKey(null)]         -> Create sichtbar
 *      [PeopleKey, PersonKey("4711")]       -> Detail/Edit sichtbar
 *
 *   Navigieren bedeutet daher: Element hinzufügen (add) oder das
 *   letzte Element entfernen (remove).
 *
 * - Die Operationen sind aus AppNavigation ausgelagert. AppNavigation kümmert
 *   sich um Scaffold, SnackbarHost und Animationen, diese Datei nur um die
 *   Manipulation des Back-Stacks. Beide Aufgaben sind damit getrennt.
 *
 * - Die Funktionen sind normale Top-Level-Funktionen, der Back-Stack wird
 *   explizit als Parameter übergeben:
 *
 *      add(PersonKey(personId), backStack)
 *      remove(backStack)
 *
 *   Alle Abhängigkeiten stehen sichtbar in der Signatur. Bewusst keine
 *   Extension-Funktionen mit den Namen add/remove: Die Member-Funktionen
 *   der Liste hätten Vorrang und würden Logging und Root-Schutz umgehen.
 *
 * - Die Root-Destination wird nie entfernt. Ein Pop auf einen Stack mit nur
 *   einem Eintrag wird ignoriert und protokolliert. Damit entsteht kein
 *   leerer Back-Stack, den NavDisplay nicht darstellen könnte.
 *
 * - Jede Operation protokolliert den kompletten Back-Stack. So lässt sich in
 *   Logcat nachvollziehen, wie sich der Stack bei Add, Pop, System-Back und
 *   verspäteten Navigationseffekten verändert.
 *
 * - Die Funktionen sind internal, weil sie nur innerhalb des Moduls gebraucht
 *   werden. Sie benötigen weder Compose noch Android-Klassen und lassen sich
 *   mit einem einfachen JVM-Unit-Test prüfen, z. B. "remove auf [PeopleKey]
 *   lässt den Stack unverändert". Alog muss dafür im Test verfügbar oder
 *   ersetzbar sein.
 *
 * Lernziele:
 *
 * - Den Navigation-3-Back-Stack als einfache Liste verstehen und direkt
 *   verändern.
 * - Stack-Operationen von UI-Code (Scaffold, Snackbar, Animationen) trennen.
 * - Abhängigkeiten explizit als Parameter übergeben.
 * - Die Root-Destination vor dem Entfernen schützen.
 * - Navigationsoperationen mit dem vollständigen Stack protokollieren, um
 *   das Verhalten nachvollziehen zu können.
 * - Logik ohne Compose-Abhängigkeit mit einem Unit-Test absichern.
 */