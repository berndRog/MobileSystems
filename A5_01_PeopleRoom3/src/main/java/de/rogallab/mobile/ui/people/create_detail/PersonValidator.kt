package de.rogallab.mobile.ui.people.create_detail

import android.content.Context
import android.util.Patterns
import de.rogallab.mobile.R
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

   // Normalisiertes Formular in Feldreihenfolge prüfen; der erste Fehler stoppt Save.
   // Der erste Validierungsfehler wird zurückgegeben; null bedeutet gültige Felder.
   fun validatePerson(
      form: PersonForm,
   ): String? =
      validateFirstName(form.firstName)
         ?: validateLastName(form.lastName)
         ?: validateEmail(form.email.orEmpty())
         ?: validatePhone(form.phone.orEmpty())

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
   // Validierung verlässt sich nicht auf einen vorherigen UI-Eingabefilter.
   fun validateEmail(
      email: String,
   ): String? {

      // Führenden und abschließenden Whitespace vor der Validierung entfernen.
      val value = email.trim()

      // Ein leerer Wert ist gültig, da die E-Mail-Adresse optional ist.
      if (value.isBlank())
         return null

      // Eine bereinigte lokale Kopie validieren; der Aufrufer verwaltet Formularänderungen.
      val sanitizedEmail = sanitizeEmailInput(email)

      // Die vollständige Adresse mit dem vordefinierten Android-E-Mail-Muster prüfen.
      return if (Patterns.EMAIL_ADDRESS.matcher(sanitizedEmail).matches())
         null
      else
         _emailInvalid
   }

   // Leere Telefonnummern sind erlaubt, da die Domain-Property nullable ist.
   // Validierung prüft einen lokalen Wert, ohne das Textfeld umzuschreiben.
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
 * Didaktik und Lernziele
 *
 * PersonValidator bündelt Feldregeln und lokalisierte Fehlermeldungen.
 * Die UI nutzt dieselben Regeln für Feldhinweise; Save prüft die gesamte
 * normalisierte Form und verwendet den ersten Fehler als Abbruchgrund.
 *
 * null bedeutet gültig, ein String enthält den Fehlertext. Der Elvis-Operator
 * verknüpft die Prüfungen in einer nachvollziehbaren Reihenfolge.
 *
 * Eingabe-Handler übernehmen Rohwerte. normalized() bereitet die Form erst beim
 * Speichern auf; interne Prüfwerte des Validators verändern den UiState nicht.
 * Optionale Kontaktfelder dürfen leer sein. Bei Telefonnummern zählen für die
 * Längenprüfung nur Ziffern, während erlaubte Formatierungszeichen sichtbar bleiben.
 *
 * Der Application-Context liefert Ressourcen, ohne eine Activity festzuhalten.
 * Grenzwerte und Meldungen werden hier bei der ersten Verwendung lazy gelesen.
 */
