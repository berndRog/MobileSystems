package de.rogallab.mobile.ui.common

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.*

object DateTimeText {
   const val pattern = "dd.MM.yyyy HH:mm"

   // Ausgabe und Eingabe verwenden dasselbe Format.
   private val _formatter = LocalDateTime.Format {
      day()
      char('.')
      monthNumber()
      char('.')
      year()
      char(' ')
      hour()
      char(':')
      minute()
   }

   fun format(value: LocalDateTime?): String =
      value?.let(_formatter::format).orEmpty()

   fun parse(value: String): LocalDateTime =
      LocalDateTime.parse(value.trim(), _formatter)

   fun parseOrNull(value: String): LocalDateTime? {
      val normalizedValue = value.trim()
      if (normalizedValue.isBlank()) return null

      // Während der Eingabe ist der Text oft unvollständig. null ist dann kein
      // Fehler, sondern das normale Ergebnis.
      return try {
         LocalDateTime.parse(normalizedValue, _formatter)
      }
      catch (exception: IllegalArgumentException) {
         null
      }
   }
}
