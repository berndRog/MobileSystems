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
 * Didaktik
 * Eine Eingabe lässt sich schon beim Tippen filtern. buildString baut den
 * neuen String Zeichen für Zeichen auf. when fasst die Regeln für einzelne
 * Zeichen übersichtlich zusammen.
 *
 * Regeln können vom Kontext abhängen. '+' ist etwa nur am Anfang erlaubt.
 * Leerzeichen, '-', '/', '.', '(' und ')' bleiben erhalten. Ein festes
 * Format wird nicht erzwungen. take(30) begrenzt die Länge.
 *
 * Ob die Nummer gültig ist, prüft die Funktion nicht. Das macht die
 * Validierung danach.
 *
 * Lernziele
 * - Sie können mit buildString und when Zeichen gezielt filtern.
 * - Sie können eine Regel formulieren, die von der Position abhängt.
 */