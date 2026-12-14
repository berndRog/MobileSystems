package de.rogallab.mobile.shared.ui.lists

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

/**
 * Scrollt zu einem vorhandenen Zielelement, wenn sein Key in den aktuellen
 * Layoutinformationen fehlt.
 * @param targetKey Einmaliger Auftrag, dessen Änderung die Prüfung startet.
 *    Null löst keinen Auftrag aus.
 * @param keyOf Liefert denselben stabilen Key, den die LazyList
 *    für das Element verwendet.
 * @param onHandled Bestätigt die Prüfung, auch wenn das Zielelement fehlt.
 *   Erfolgt ein Scrollen, wartet der Callback auf dessen Abschluss.
 *   Ein vorheriger Coroutine-Abbruch kann ihn verhindern.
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
         // Stabile Schlüssel stellen die Zuordnung
         // zum richtigen Element sicher.
         // Nach Entfernen oder Wiederherstellen kann derselbe Index
         // bereits ein anderes Element bezeichnen.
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
 *   nach Entfernen und Undo nicht aus, weil sich die Elemente in der Liste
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
 * - Einmalige UI-Aufträge im Zustand ablegen und nach Abschluss bestätigen.
 * - Generische UI-Hilfsfunktionen unabhängig von konkreten Entitäten entwerfen.
 */
