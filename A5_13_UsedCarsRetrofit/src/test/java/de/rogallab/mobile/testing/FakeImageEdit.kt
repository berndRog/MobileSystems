package de.rogallab.mobile.testing

import de.rogallab.mobile.shared.domain.images.IImageEdit

class FakeImageEdit : IImageEdit {
   var commitCount = 0
   var discardCount = 0
   private var images: List<String> = emptyList()

   override fun start(imagePaths: List<String>) {
      images = imagePaths
   }

   override suspend fun replace(imagePaths: List<String>): List<String> {
      images = imagePaths
      return images
   }

   override suspend fun add(imagePaths: List<String>): List<String> =
      replace(images + imagePaths)

   override suspend fun remove(imagePath: String): List<String> =
      replace(images.filterNot { it == imagePath })

   override suspend fun commit() {
      commitCount++
   }

   override suspend fun discard() {
      discardCount++
   }
}

/*
 * Test notes
 * - The fake makes calls to IImageEdit observable without real files or
 *   Android infrastructure.
 * - commitCount and discardCount show whether the code under test closes
 *   the image session on success or failure.
 */
