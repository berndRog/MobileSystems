package de.rogallab.mobile.ui.people

import android.content.Context
import android.util.Patterns
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.sanitizeEmailInput

// null bedeutet gültig. Ein String enthält die Fehlermeldung.
class PersonValidator(
   context: Context,
) {
   // Der Validator lebt länger als eine Activity. Deshalb hält er nur den
   // Application Context.
   private val _context = context.applicationContext

   // by lazy liest eine Ressource erst bei der ersten Verwendung.
   private val _charMin: Int by lazy {
      _context.resources.getInteger(R.integer.char_min)
   }

   private val _charMax: Int by lazy {
      _context.resources.getInteger(R.integer.char_max)
   }

   private val _firstNameTooShort: String by lazy {
      _context.getString(R.string.error_firstname_too_short)
   }

   private val _firstNameTooLong: String by lazy {
      _context.getString(R.string.error_firstname_too_long)
   }

   private val _lastNameTooShort: String by lazy {
      _context.getString(R.string.error_lastname_too_short)
   }

   private val _lastNameTooLong: String by lazy {
      _context.getString(R.string.error_lastname_too_long)
   }

   private val _emailInvalid: String by lazy {
      _context.getString(R.string.error_email)
   }

   private val _phoneInvalid: String by lazy {
      _context.getString(R.string.error_phone)
   }

   // Der Elvis-Operator liefert den ersten Fehler in der Reihenfolge der
   // Felder.
   fun validatePerson(
      person: Person,
   ): String? =
      validateFirstName(person.firstName)
         ?: validateLastName(person.lastName)
         ?: validateEmail(person.email.orEmpty())
         ?: validatePhone(person.phone.orEmpty())

   fun validateFirstName(
      firstName: String,
   ): String? {

      // Save entfernt Leerzeichen an den Rändern. Sie zählen hier nicht mit.
      val value = firstName.trim()

      return when {
         value.length < _charMin -> _firstNameTooShort
         value.length > _charMax -> _firstNameTooLong
         else -> null
      }
   }

   fun validateLastName(
      lastName: String,
   ): String? {

      // Save entfernt Leerzeichen an den Rändern. Sie zählen hier nicht mit.
      val value = lastName.trim()

      return when {
         value.length < _charMin -> _lastNameTooShort
         value.length > _charMax -> _lastNameTooLong
         else -> null
      }
   }

   fun validateEmail(
      email: String,
   ): String? {

      val value = email.trim()

      // Das Feld ist optional.
      if (value.isBlank())
         return null

      // Die Prüfung bereinigt eine Kopie. Der Wert im Formular bleibt gleich.
      val sanitizedEmail = sanitizeEmailInput(email)

      return if (Patterns.EMAIL_ADDRESS.matcher(sanitizedEmail).matches())
         null
      else
         _emailInvalid
   }

   fun validatePhone(
      phone: String,
   ): String? {

      val value = phone.trim()

      // Das Feld ist optional.
      if (value.isBlank())
         return null

      val hasAllowedCharacters = value.all { character ->
         character.isDigit() ||
            character == '+' ||
            character == ' ' ||
            character == '-' ||
            character == '/' ||
            character == '.' ||
            character == '(' ||
            character == ')'
      }

      // Ein Pluszeichen darf nur einmal und nur am Anfang stehen.
      val plusCount = value.count { character ->
         character == '+'
      }

      val hasValidPlus =
         plusCount == 0 ||
            (plusCount == 1 && value.startsWith('+'))

      // Trennzeichen zählen nicht zur Länge der Nummer.
      val digitCount = value.count(Char::isDigit)

      return when {
         !hasAllowedCharacters -> _phoneInvalid
         !hasValidPlus -> _phoneInvalid
         digitCount !in PHONE_DIGITS_MIN..PHONE_DIGITS_MAX -> _phoneInvalid
         else -> null
      }
   }

   private companion object {

      const val PHONE_DIGITS_MIN = 6
      const val PHONE_DIGITS_MAX = 15
   }
}

/*
 * Didaktik
 * Screen und ViewModel nutzen dieselben Regeln. Der Screen zeigt früh einen
 * Hinweis am Feld. Das ViewModel prüft vor Save alle Felder. So kann
 * kein ungültiger Wert in die Datenbank gelangen.
 *
 * null bedeutet gültig. Ein String enthält die Meldung. Dadurch lassen sich
 * die Prüfungen mit dem Elvis-Operator verketten. Die erste Meldung gewinnt.
 *
 * Grenzwerte und Texte stehen in den Ressourcen. Die App kann sie deshalb
 * übersetzen, ohne den Code zu ändern.
 *
 * Lernziele
 * - Sie können Regeln für Eingaben an einer Stelle bündeln.
 * - Sie können mehrere Prüfungen mit dem Elvis-Operator verketten.
 */
