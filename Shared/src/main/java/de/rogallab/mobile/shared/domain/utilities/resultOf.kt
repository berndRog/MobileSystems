package de.rogallab.mobile.shared.domain.utilities

import kotlin.coroutines.cancellation.CancellationException

suspend inline fun <T> resultOf(
   crossinline block: suspend () -> T,       // try { block }
   crossinline onFinally: () -> Unit = {},   // finally { onFinally }
   crossinline mapException: (Throwable) -> Throwable = { it },
): Result<T> =

   try {
      Result.success(block())
   }

   // Coroutine-Cancellation muss weitergegeben werden.
   catch (e: CancellationException) {
      throw e
   }

   // Unerwartete Exceptions in Result.failure umwandeln.
   catch (throwable: Throwable) {
      Result.failure(mapException(throwable))
   }

   // Wird immer ausgeführt, auch bei return und Exception.
   finally {
      onFinally()
   }