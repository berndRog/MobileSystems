package de.rogallab.mobile.ui.people.create_detail

import android.content.Context
import android.util.Patterns
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.sanitizeEmailInput

/**
 * Bündelt die Validierung der Personenfelder.
 *
 * Bei gültiger Eingabe liefert die jeweilige Prüffunktion null, sonst eine
 * lokalisierte Meldung. Die UI prüft einzelne Felder. Vor dem Speichern kann
 * das ViewModel dieselben Prüfregeln für das vollständige Formular anwenden.
 *
 * @param context Android-Context für den Zugriff auf lokalisierte Ressourcen.
 */
class PersonValidator(
   context: Context,
) {
   // Der Validator speichert den Application Context,
   // damit er keine kurzlebige Activity referenziert.
   private val _context = context.applicationContext

   // Die Ressourcen legen Mindest- und Höchstlänge der Namen fest.
   private val _charMin: Int by lazy {
      _context.resources.getInteger(R.integer.char_min)
   }

   private val _charMax: Int by lazy {
      _context.resources.getInteger(R.integer.char_max)
   }

   // Lokalisierte Meldungen zur Prüfung des Vornamens.
   private val _firstNameTooShort: String by lazy {
      _context.getString(R.string.error_firstname_too_short)
   }

   private val _firstNameTooLong: String by lazy {
      _context.getString(R.string.error_firstname_too_long)
   }

   // Lokalisierte Meldungen zur Prüfung des Nachnamens.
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

   // Die Felder werden in Formularreihenfolge geprüft.
   // Der erste Fehler beendet die Prüfung. null meldet ein gültiges Formular.
   fun validatePerson(
      person: PersonForm,
   ): String? =
      validateFirstName(person.firstName)
         ?: validateLastName(person.lastName)
         ?: validateEmail(person.email.orEmpty())
         ?: validatePhone(person.phone.orEmpty())

   // Prüft die Länge des Vornamens anhand der konfigurierten Grenzwerte.
   fun validateFirstName(
      firstName: String,
   ): String? {

      // Leerzeichen an den Rändern zählen bei der Prüfung nicht mit.
      val value = firstName.trim()

      return when {
         value.length < _charMin -> _firstNameTooShort
         value.length > _charMax -> _firstNameTooLong
         else -> null
      }
   }

   // Prüft die Länge des Nachnamens anhand der konfigurierten Grenzwerte.
   fun validateLastName(
      lastName: String,
   ): String? {

      // Leerzeichen an den Rändern zählen bei der Prüfung nicht mit.
      val value = lastName.trim()

      return when {
         value.length < _charMin -> _lastNameTooShort
         value.length > _charMax -> _lastNameTooLong
         else -> null
      }
   }

   // Die E-Mail-Adresse ist optional.
   // Die Prüfung funktioniert auch ohne vorangestellten
   // Eingabefilter in der UI.
   fun validateEmail(
      email: String,
   ): String? {

      // Für die Prüfung wird der Text an den Rändern bereinigt.
      val value = email.trim()

      // Ein leerer Wert ist für dieses optionale Feld gültig.
      if (value.isBlank())
         return null

      // Die Prüfung verwendet eine bereinigte Kopie.
      // Der Formularwert bleibt unverändert.
      val sanitizedEmail = sanitizeEmailInput(email)

      // Das Android-Muster prüft die gesamte bereinigte Adresse.
      return if (Patterns.EMAIL_ADDRESS.matcher(sanitizedEmail).matches())
         null
      else
         _emailInvalid
   }

   // Die Telefonnummer ist optional.
   // Die Prüfung arbeitet mit einer lokalen Kopie des Eingabewerts.
   fun validatePhone(
      phone: String,
   ): String? {

      // Für die Prüfung wird der Text an den Rändern bereinigt.
      val value = phone.trim()

      // Ein leerer Wert ist für dieses optionale Feld gültig.
      if (value.isBlank())
         return null

      // Die Telefonnummer darf nur Ziffern und die hier
      // aufgeführten Formatierungszeichen enthalten.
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

      // Ein Pluszeichen ist optional. Wenn es vorkommt,
      // steht es genau einmal am Anfang.
      val plusCount = value.count { character ->
         character == '+'
      }

      val hasValidPlus =
         plusCount == 0 ||
            (plusCount == 1 && value.startsWith('+'))

      // Für die Länge der Telefonnummer zählen nur Ziffern.
      // Leerzeichen und andere Formatierungszeichen bleiben unberücksichtigt.
      val digitCount = value.count(Char::isDigit)

      // Die Funktion liefert die erste passende Fehlermeldung oder null.
      return when {
         !hasAllowedCharacters -> _phoneInvalid
         !hasValidPlus -> _phoneInvalid
         digitCount !in PHONE_DIGITS_MIN..PHONE_DIGITS_MAX -> _phoneInvalid
         else -> null
      }
   }

   private companion object {

      // Die Grenzwerte beziehen sich auf die Anzahl der Ziffern.
      const val PHONE_DIGITS_MIN = 6
      const val PHONE_DIGITS_MAX = 15
   }
}

/*
 * Didaktik / Lernziele:
 *
 * - PersonValidator bündelt alle Validierungsregeln für eine Person an einer
 *   zentralen Stelle. Dadurch können dieselben Regeln sowohl in der UI als
 *   auch im ViewModel vor dem Speichern verwendet werden.
 *
 * - Der Validator erhält einen Context nur zum Zugriff auf Android-Ressourcen.
 *   Intern wird der applicationContext gespeichert, damit keine Activity oder
 *   andere kurzlebige UI-Komponente festgehalten wird.
 *
 * - Grenzwerte und Fehlermeldungen werden aus Ressourcen gelesen. Dadurch
 *   bleiben konfigurierbare Werte und lokalisierte Texte außerhalb des Codes.
 *
 * - Die Validatoren verwenden ein einheitliches Rückgabekonzept:
 *   null   -> Eingabe ist gültig
 *   String -> Eingabe ist ungültig; der String enthält die Fehlermeldung.
 *
 * - validatePerson() kombiniert die einzelnen Prüfungen mit dem Elvis-Operator
 *   ?: und liefert die erste gefundene Fehlermeldung zurück.
 *
 * - Sanitizing und Validierung bleiben bewusst getrennte Aufgaben.
 *   sanitizeEmailInput() und sanitizePhoneInput() verändern bzw. filtern
 *   Benutzereingaben bereits in der UI.
 *
 * - validateEmail() und validatePhone() prüfen dagegen den tatsächlich
 *   vorhandenen Wert erneut und verlassen sich nicht darauf, dass zuvor
 *   ein Sanitizer verwendet wurde. Dadurch bleiben die Validatoren auch für
 *   Werte aus Datenbanken, Tests, Importen oder anderen Eingabequellen nutzbar.
 *
 * - Optionale Werte wie E-Mail-Adresse und Telefonnummer dürfen leer sein.
 *   Ein leerer String wird deshalb als gültig behandelt.
 *
 * - Bei Telefonnummern werden Formatierungszeichen zugelassen, für die
 *   Längenprüfung zählen jedoch ausschließlich die enthaltenen Ziffern.
 *
 * - Die Klasse zeigt außerdem, wann eine eigene Validator-Komponente sinnvoll
 *   ist: wenn dieselbe Validierungslogik einschließlich lokalisierter
 *   Fehlermeldungen von mehreren Schichten wiederverwendet werden soll.
 */

