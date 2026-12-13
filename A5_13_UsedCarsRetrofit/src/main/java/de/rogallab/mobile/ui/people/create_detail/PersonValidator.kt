package de.rogallab.mobile.ui.people.create_detail

import android.content.Context
import android.util.Patterns
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.sanitizeEmailInput

/**
 * Stellt wiederverwendbare Validierungsfunktionen für Personen-Eingabefelder bereit.
 *
 * Jede Funktion liefert bei gültigem Wert null und bei ungültigem Wert eine lokalisierte
 * Fehlermeldung. Dieselben Validierungsfunktionen können daher
 * bei der Eingabe in der UI und vor dem Speichern im ViewModel verwendet werden.
 *
 * @param context Android-Context zum Zugriff auf lokalisierte Ressourcen.
 */
class PersonValidator(
   context: Context,
) {
   // Nur den Application-Context halten, damit keine Activity festgehalten wird.
   // oder einen anderen kurzlebigen UI-Context.
   private val _context = context.applicationContext

   // Minimale und maximale Zeichenanzahl für Personennamen
   private val _charMin: Int by lazy {
      _context.resources.getInteger(R.integer.char_min)
   }

   private val _charMax: Int by lazy {
      _context.resources.getInteger(R.integer.char_max)
   }

   // Lokalisierte Validierungsmeldungen für den Vornamen
   private val _firstNameTooShort: String by lazy {
      _context.getString(R.string.error_firstname_too_short)
   }

   private val _firstNameTooLong: String by lazy {
      _context.getString(R.string.error_firstname_too_long)
   }

   // Lokalisierte Validierungsmeldungen für den Nachnamen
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

   // Die vollständige Person in derselben Reihenfolge wie beim Speichern validieren.
   // Der erste Validierungsfehler wird zurückgegeben; null bedeutet gültige Felder.
   fun validatePerson(
      person: PersonForm,
   ): String? =
      validateFirstName(person.firstName)
         ?: validateLastName(person.lastName)
         ?: validateEmail(person.email.orEmpty())
         ?: validatePhone(person.phone.orEmpty())

   // Vornamen anhand der konfigurierten Mindest- und Höchstlänge validieren.
   fun validateFirstName(
      firstName: String,
   ): String? {

      // Führende und nachgestellte Leerzeichen bei der Validierung ignorieren.
      val value = firstName.trim()

      return when {
         value.length < _charMin -> _firstNameTooShort
         value.length > _charMax -> _firstNameTooLong
         else -> null
      }
   }

   // Nachnamen anhand der konfigurierten Mindest- und Höchstlänge validieren.
   fun validateLastName(
      lastName: String,
   ): String? {

      // Führende und nachgestellte Leerzeichen bei der Validierung ignorieren.
      val value = lastName.trim()

      return when {
         value.length < _charMin -> _lastNameTooShort
         value.length > _charMax -> _lastNameTooLong
         else -> null
      }
   }

   // Leere E-Mail-Adressen sind erlaubt, da die Domain-Property nullable ist.
   // Die Validierung bleibt unabhängig vom Eingabefilter der UI.
   fun validateEmail(
      email: String,
   ): String? {

      // Führenden und abschließenden Whitespace vor der Validierung entfernen.
      val value = email.trim()

      // Ein leerer Wert ist gültig, da die E-Mail-Adresse optional ist.
      if (value.isBlank())
         return null

      // Die bereinigte E-Mail-Adresse validieren: ä,ö,ü -> ae,oe,ue usw.
      val sanitizedEmail = sanitizeEmailInput(email)

      // Die vollständige Adresse mit dem vordefinierten Android-E-Mail-Muster prüfen.
      return if (Patterns.EMAIL_ADDRESS.matcher(sanitizedEmail).matches())
         null
      else
         _emailInvalid
   }

   // Leere Telefonnummern sind erlaubt, da die Domain-Property nullable ist.
   // Die Validierung bleibt unabhängig vom Eingabefilter der UI.
   fun validatePhone(
      phone: String,
   ): String? {

      // Führenden und abschließenden Whitespace vor der Validierung entfernen.
      val value = phone.trim()

      // Ein leerer Wert ist gültig, da die Telefonnummer optional ist.
      if (value.isBlank())
         return null

      // Prüfen, ob jedes Zeichen zum unterstützten
      // Menge zulässiger Telefonnummernzeichen.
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

      // Ein Pluszeichen ist optional; falls vorhanden, darf es nur einmal vorkommen
      // und muss das erste Zeichen sein.
      val plusCount = value.count { character ->
         character == '+'
      }

      val hasValidPlus =
         plusCount == 0 ||
            (plusCount == 1 && value.startsWith('+'))

      // Formatierungszeichen zählen nicht zur eigentlichen
      // Länge der Telefonnummer.
      val digitCount = value.count(Char::isDigit)

      // Passende Validierungsmeldung oder bei gültigem Wert null zurückgeben.
      return when {
         !hasAllowedCharacters -> _phoneInvalid
         !hasValidPlus -> _phoneInvalid
         digitCount !in PHONE_DIGITS_MIN..PHONE_DIGITS_MAX -> _phoneInvalid
         else -> null
      }
   }

   private companion object {

      // Legt einen pragmatischen Bereich für die Ziffernanzahl einer Telefonnummer fest.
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

