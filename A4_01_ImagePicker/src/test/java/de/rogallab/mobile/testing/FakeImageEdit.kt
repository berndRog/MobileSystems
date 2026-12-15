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
 * The fake records commit and discard attempts so tests can verify which
 * operation the use case invokes and when.
 */
