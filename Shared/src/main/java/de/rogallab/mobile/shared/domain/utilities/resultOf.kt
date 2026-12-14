package de.rogallab.mobile.shared.domain.utilities

import kotlin.coroutines.cancellation.CancellationException

/**
 * Führt [block] suspendierend aus und verpackt den Rückgabewert
 * in Result.success.
 * @param mapException Ordnet Fehler aus [block] vor Result.failure zu.
 *    Wirft der Mapper selbst, wird diese Exception weitergegeben.
 * @param onFinally Läuft beim Verlassen des Aufrufs auch bei Fehler
 *    oder Abbruch. Eine hier geworfene Exception kann das ursprüngliche
 *    Ergebnis ersetzen.
 * @throws CancellationException Wenn [block] einen Coroutine-Abbruch meldet.
 */
suspend inline fun <T> resultOf(
   crossinline block: suspend () -> T,       // try { block }
   crossinline onFinally: () -> Unit = {},   // finally { onFinally }
   crossinline mapException: (Throwable) -> Throwable = { it },
): Result<T> =

   try {
      Result.success(block())
   }

   // Eine CancellationException wird als Abbruch weitergegeben.
   catch (cancelled: CancellationException) { throw cancelled }

   // Nur Exceptions aus block gelangen in diesen catch-Zweig.
   // Der Mapper läuft außerhalb des try-Blocks.
   catch (throwable: Throwable) {
      Result.failure(mapException(throwable))
   }

   // onFinally läuft sowohl bei Erfolg als auch bei einer Exception.
   finally {
      onFinally()
   }