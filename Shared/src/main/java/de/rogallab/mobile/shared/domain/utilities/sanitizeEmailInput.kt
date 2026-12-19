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
 * Didaktik
 * Eine Eingabe lässt sich schon beim Tippen umformen.
 *
 * Manche Unicode-Zeichen bestehen aus einem Grundzeichen und einem Akzent.
 * Normalizer.Form.NFD zerlegt etwa é in e und Akzent. Danach greifen Regeln
 * für die Sprache, etwa ä -> ae. Die letzte Normalisierung und der Filter
 * entfernen die übrigen Akzente. filter behält nur erlaubte Zeichen.
 *
 * Ob die Adresse gültig ist, prüft die Funktion nicht. Das macht die
 * Validierung danach.
 *
 * Lernziele
 * - Sie können Eingaben beim Tippen bereinigen.
 * - Sie können erklären, wie NFD Zeichen mit Akzent zerlegt.
 */
