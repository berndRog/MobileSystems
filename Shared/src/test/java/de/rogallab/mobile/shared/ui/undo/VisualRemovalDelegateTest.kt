package de.rogallab.mobile.shared.ui.undo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VisualRemovalDelegateTest {

   private data class Item(
      val id: String,
      val name: String,
   )

   private val _ada = Item("p1", "Ada")
   private val _grace = Item("p2", "Grace")

   private fun createDelegate() =
      VisualRemovalDelegate<Item> { item -> item.id }

   @Test
   fun remove_hidesItemAndKeepsPendingItem() {
      val delegate = createDelegate()
      delegate.update(listOf(_ada, _grace))

      assertTrue(delegate.remove(_ada))

      assertEquals(listOf(_grace), delegate.visibleItems())
      assertEquals(_ada, delegate.pending("p1"))
   }

   @Test
   fun removeSameItemTwice_isIgnored() {
      val delegate = createDelegate()
      delegate.update(listOf(_ada, _grace))

      assertTrue(delegate.remove(_ada))
      assertFalse(delegate.remove(_ada))

      assertEquals(listOf(_grace), delegate.visibleItems())
   }

   @Test
   fun undo_restoresItemWithoutChangingSourceList() {
      val delegate = createDelegate()
      delegate.update(listOf(_ada, _grace))
      delegate.remove(_ada)

      assertTrue(delegate.undo("p1"))

      assertEquals(listOf(_ada, _grace), delegate.visibleItems())
      assertNull(delegate.pending("p1"))
   }

   @Test
   fun commit_keepsItemHiddenUntilSourceConfirmsRemoval() {
      val delegate = createDelegate()
      delegate.update(listOf(_ada, _grace))
      delegate.remove(_ada)

      delegate.commit("p1")
      assertEquals(listOf(_grace), delegate.visibleItems())
      assertNull(delegate.pending("p1"))

      delegate.update(listOf(_grace))
      assertEquals(listOf(_grace), delegate.visibleItems())
   }

   @Test
   fun commit_releasesHiddenStateWhenSourceConfirmedRemovalFirst() {
      val delegate = createDelegate()
      delegate.update(listOf(_ada, _grace))
      delegate.remove(_ada)

      // The test delivers the new source list before commit
      // confirms the deletion.
      delegate.update(listOf(_grace))
      delegate.commit("p1")

      // If the same ID appears again later, the entry must
      // be visible again.
      delegate.update(listOf(_ada, _grace))
      assertEquals(listOf(_ada, _grace), delegate.visibleItems())
   }

   @Test
   fun restore_makesItemVisibleAfterFailedPersistence() {
      val delegate = createDelegate()
      delegate.update(listOf(_ada, _grace))
      delegate.remove(_ada)

      delegate.restore("p1")

      assertEquals(listOf(_ada, _grace), delegate.visibleItems())
      assertNull(delegate.pending("p1"))
   }
}
