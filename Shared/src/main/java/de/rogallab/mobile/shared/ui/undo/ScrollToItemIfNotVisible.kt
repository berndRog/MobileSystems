package de.rogallab.mobile.shared.ui.undo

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
 * Didaktik
 * ScrollToItemIfNotVisible ist eine kleine Hilfsfunktion für LazyColumn und
 * LazyRow. Sie kennt keine Person und kein ViewModel.
 *
 * targetKey ist ein einmaliger Auftrag. Nach Undo soll der Eintrag wieder
 * sichtbar sein. Die Funktion sucht dazu seinen Index in der aktuellen
 * Liste.
 *
 * Ob der Eintrag sichtbar ist, prüft sie über seinen Key. Ein Index reicht
 * nicht. Nach Entfernen und Undo verschieben sich die Einträge, während
 * LazyListState noch das alte Layout kennt. Nur wenn der Eintrag außerhalb
 * liegt, scrollt animateScrollToItem() zu ihm.
 *
 * onHandled() meldet den Auftrag als erledigt. Das ViewModel setzt targetKey
 * dann auf null. So scrollt die Liste nicht ein zweites Mal.
 *
 * Lernziele
 * - Sie können eine LazyColumn mit LazyListState gezielt scrollen.
 * - Sie können mit stabilen Keys prüfen, ob ein Eintrag sichtbar ist.
 * - Sie können einen einmaligen Auftrag im State ablegen und bestätigen.
 */
