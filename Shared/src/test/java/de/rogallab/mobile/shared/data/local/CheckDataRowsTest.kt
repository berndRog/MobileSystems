package de.rogallab.mobile.shared.data.local

import org.junit.Assert.assertThrows
import org.junit.Test

class CheckDataRowsTest {
   @Test
   fun checkInsertedAcceptsRowIdAndRejectsFailedInsert() {
      checkInserted(rowId = 42L)

      assertThrows(IllegalStateException::class.java) {
         checkInserted(rowId = -1L)
      }
   }

   @Test
   fun checkUpdatedAndCheckDeletedRequireExactlyOneRow() {
      checkUpdated(rowsAffected = 1)
      checkDeleted(rowsAffected = 1)

      for (rows in listOf(-1, 0, 2)) {
         assertThrows(IllegalStateException::class.java) {
            checkUpdated(rowsAffected = rows)
         }
         assertThrows(IllegalStateException::class.java) {
            checkDeleted(rowsAffected = rows)
         }
      }
   }
}
