package de.rogallab.mobile.shared.domain.utilities

// Filtert Telefoneingaben während des Tippens.
// Erhält Ziffern und ausgewählte Formatierungszeichen.
// Ein Pluszeichen ist nur als erstes Zeichen zulässig.
fun sanitizePhoneInput(
   input: String,
): String =
   buildString {
      input.forEach { character ->
         when {
            // Ziffern akzeptieren.
            character.isDigit() -> append(character)

            // '+' nur als erstes Zeichen akzeptieren.
            character == '+' && isEmpty() -> append(character)

            // Übliche Formatierungszeichen für Telefonnummern akzeptieren.
            character == ' ' -> append(character)
            character == '-' -> append(character)
            character == '/' -> append(character)
            character == '.' -> append(character)
            character == '(' -> append(character)
            character == ')' -> append(character)
         }
      }
   }
      // Die Eingabe auf eine sinnvolle Maximallänge begrenzen.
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