package de.rogallab.mobile.shared.ui.lists

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

/**
 * Macht nach einer Zustandsänderung ein Zielelement in LazyColumn oder LazyRow sichtbar.
 *
 * Das Element wird nur hereingescrollt, wenn es aktuell außerhalb des sichtbaren
 * Bereichs liegt. Der Ziel-Key wird nach der Prüfung bestätigt, damit derselbe Auslöser
 * nicht wiederholt verarbeitet wird.
 */
@Composable
fun <T, K> ScrollToItemIfNotVisible(
   listState: LazyListState,
   targetKey: K?,
   items: List<T>,
   keyOf: (T) -> K,
   onHandled: () -> Unit,
) {
   LaunchedEffect(targetKey) {
      val key = targetKey ?: return@LaunchedEffect

      val index = items.indexOfFirst { item ->
         keyOf(item) == key
      }

      if (index >= 0) {
         // Stabile Element-Keys statt Indizes vergleichen. Nach Entfernen/Wiederherstellen
         // derselbe Index kann vorübergehend auf ein anderes sichtbares Element verweisen.
         val isVisible = listState.layoutInfo.visibleItemsInfo.any { itemInfo ->
            itemInfo.key == key
         }

         if (!isVisible) {
            listState.animateScrollToItem(index)
         }
      }

      onHandled()
   }
}

/*
 * Didaktik und Lernziele
 *
 * - ScrollToItemIfNotVisible ist eine kleine, generische UI-Hilfsfunktion für
 *   LazyColumn und LazyRow. Sie kennt weder Person noch PeopleViewModel.
 *
 * - targetKey modelliert einen einmaligen Auftrag: Nach Undo soll der zuvor
 *   entfernte Eintrag wieder sichtbar sein. Die Funktion sucht dazu den Index
 *   des Elements in der aktuellen Liste.
 *
 * - Die Sichtbarkeitsprüfung verwendet den stabilen Item-Key. Ein Index reicht
 *   nach Remove/Undo nicht aus, weil sich die Personen an derselben Position
 *   verschieben können, während LazyListState noch Layoutinformationen enthält.
 *
 * - Nur wenn der konkrete Key außerhalb des sichtbaren Bereichs liegt, wird
 *   mit animateScrollToItem(...) zu seinem aktuellen Index gescrollt.
 *
 * - onHandled() bestätigt die Verarbeitung des Auftrags. Das ViewModel kann
 *   anschließend den targetKey wieder auf null setzen und verhindert damit,
 *   dass derselbe Scroll-Auftrag mehrfach ausgeführt wird.
 *
 * Lernziele:
 *
 * - LazyListState zur gezielten Steuerung einer LazyColumn verwenden.
 * - Stabile Keys auch für die Zuordnung sichtbarer LazyList-Elemente verwenden.
 * - Einmalige UI-Aufträge über State und anschließendes Acknowledge modellieren.
 * - Generische UI-Hilfsfunktionen unabhängig von konkreten Entities entwerfen.
 */
