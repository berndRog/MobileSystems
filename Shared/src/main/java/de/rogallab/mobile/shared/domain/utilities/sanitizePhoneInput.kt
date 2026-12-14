package de.rogallab.mobile.shared.domain.utilities

/**
 * Filtert eine Telefonnummer auf Unicode-Ziffern und zugelassene
 * Formatierungszeichen. Das Ergebnis umfasst höchstens 30 Zeichen.
 * Ein Pluszeichen ist nur als erstes Zeichen zulässig.
 * Die Gültigkeit einer Rufnummer prüft der Aufrufer separat.
 */
fun sanitizePhoneInput(
   input: String,
): String =
   buildString {
      input.forEach { character ->
         when {
            // Unicode-Ziffern sind ebenfalls zulässig.
            character.isDigit() -> append(character)

            // Das Pluszeichen darf nur die erste Stelle
            // des Ergebnisses belegen.
            character == '+' && isEmpty() -> append(character)

            // Diese Zeichen bleiben zur Gliederung der Nummer erhalten.
            character == ' ' -> append(character)
            character == '-' -> append(character)
            character == '/' -> append(character)
            character == '.' -> append(character)
            character == '(' -> append(character)
            character == ')' -> append(character)
         }
      }
   }
      // Die bereinigte Eingabe umfasst höchstens 30 Zeichen.
      .take(30)

/*
 * Didaktik / Lernziele:
 *
 * - Eingaben können bereits während der Eingabe gefiltert werden.
 * - buildString ermöglicht den schrittweisen Aufbau eines neuen Strings.
 * - Mit when können unterschiedliche Regeln für einzelne Zeichen
 *   übersichtlich formuliert werden.
 * - Kontextabhängige Regeln sind möglich:
 *   '+' ist beispielsweise nur am Anfang zulässig.
 * - Formatierungszeichen wie Leerzeichen, '-', '/', '.', '(' und ')'
 *   bleiben erhalten, ohne ein bestimmtes Telefonnummernformat zu erzwingen.
 * - take(30) begrenzt die maximale Länge der Eingabe.
 *
 * Die Funktion prüft nicht, ob eine gültige Telefonnummer vorliegt.
 * Diese Aufgabe bleibt der anschließenden Validierung überlassen.
 */