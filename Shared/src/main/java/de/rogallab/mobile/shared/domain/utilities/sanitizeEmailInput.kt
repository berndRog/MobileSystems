package de.rogallab.mobile.shared.domain.utilities

import java.text.Normalizer

/**
 * Bereitet eine E-Mail-Eingabe für die weitere Validierung auf.
 * Schreibt deutsche Umlaute und ß um und behält ASCII-Buchstaben,
 * Ziffern sowie `@ . _ - +`.
 */
fun sanitizeEmailInput(
   input: String
): String {

   val nfd = Normalizer.normalize(input, Normalizer.Form.NFD)
   val out = StringBuilder()
   var i = 0

   while (i < nfd.length) {
      val c = nfd[i]
      val next = nfd.getOrNull(i + 1)

      // Tottaste vor dem Grundbuchstaben: ¨a / ¨o / ¨u
      if ((c == '\u00A8' || c == '\u0308') && next != null) {
         when (next) {
            'a' -> { out.append("ae"); i += 2; continue }
            'o' -> { out.append("oe"); i += 2; continue }
            'u' -> { out.append("ue"); i += 2; continue }
            'A' -> { out.append("Ae"); i += 2; continue }
            'O' -> { out.append("Oe"); i += 2; continue }
            'U' -> { out.append("Ue"); i += 2; continue }
         }
      }

      // Grundbuchstabe mit nachfolgendem Trema: ä / ö / ü
      if (next == '\u0308') {
         when (c) {
            'a' -> { out.append("ae"); i += 2; continue }
            'o' -> { out.append("oe"); i += 2; continue }
            'u' -> { out.append("ue"); i += 2; continue }
            'A' -> { out.append("Ae"); i += 2; continue }
            'O' -> { out.append("Oe"); i += 2; continue }
            'U' -> { out.append("Ue"); i += 2; continue }
         }
      }

      when (c) {
         'ä' -> out.append("ae")
         'ö' -> out.append("oe")
         'ü' -> out.append("ue")
         'Ä' -> out.append("Ae")
         'Ö' -> out.append("Oe")
         'Ü' -> out.append("Ue")
         'ß' -> out.append("ss")
         else -> out.append(c)
      }
      i++
   }

   val normalized = Normalizer.normalize(out.toString(), Normalizer.Form.NFD)
   return normalized.filter { ch ->
      ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9' ||
         ch == '@' || ch == '.' || ch == '_' || ch == '-' || ch == '+'
   }
}

/*
 * Didaktik / Lernziele:
 *
 * - Eingaben können bereits während der Eingabe transformiert werden.
 * - Unicode-Zeichen können aus einem Grundzeichen und zusätzlichen
 *   diakritischen Zeichen bestehen.
 * - Normalizer.Form.NFD zerlegt z. B. é in e + Akzent.
 * - Sprachspezifische Regeln wie ä -> ae werden nach der ersten NFD-Zerlegung
 *   auf Grundzeichen und kombinierende Zeichen angewendet. Die abschließende
 *   Normalisierung und Zeichenfilterung entfernen übrige Akzente.
 * - filter behält nur die ausdrücklich zugelassenen Zeichen.
 *
 * Die Funktion prüft nicht, ob eine syntaktisch gültige E-Mail-Adresse
 * vorliegt. Diese Aufgabe bleibt der anschließenden Validierung überlassen.
 */
