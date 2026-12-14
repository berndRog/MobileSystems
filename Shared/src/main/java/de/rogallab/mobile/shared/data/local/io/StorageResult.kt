package de.rogallab.mobile.shared.data.local.io

import kotlinx.coroutines.CancellationException

/**
 * Meldet Speicherfehler als Result. Eine CancellationException
 * wird weitergegeben.
 */
internal inline fun <T> storageResult(
   block: () -> T,
): Result<T> =
   try {
      Result.success(block())
   }
   catch (cancelled: CancellationException) { throw cancelled }
   catch (throwable: Throwable) {
      Result.failure(throwable)
   }
