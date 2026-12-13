# AP 8b – Sprachliche Konsolidierung

Stand: 13.12.2026. Branch `develop/navigation3`, Ausgangscommit `088ff8ed` (zu Beginn identisch mit `origin/develop/navigation3`), Arbeitsbaum zu Beginn clean. Noch kein Commit oder Push.

## Ergebnis

Alle 17 Lehrprojekte und Shared wurden untersucht. In **616 Kotlin-Dateien wurden 2841 Kommentar-Tokens** übersetzt beziehungsweise sprachlich präzisiert. Zusätzlich wurden **13 XML-Kommentare in 10 Dateien** übersetzt. Ein Kommentar-Token kann mehrere Zeilen umfassen; die Zahlen zählen geänderte Tokens, keine Wörter oder einzelnen Übersetzungsdurchgänge.

Die **763.221 Nicht-Kommentar-Tokens aller 1.096 Kotlin-Dateien** sind gegen den Ausgangscommit exakt gleich. Erhalten sind auch Whitespace, Zeilenumbrüche innerhalb von Kommentaren, Kommentararten, auskommentierter Code und geschützte Tool-Direktiven. Die Architektur und das ausführbare Verhalten wurden nicht verändert.

| Projekt | Kotlin-Dateien untersucht | Kotlin-Dateien geändert | Kommentar-Tokens geändert | XML-Dateien geändert | XML-Kommentare geändert |
|---|---:|---:|---:|---:|---:|
| A2_01_Count | 12 | 9 | 26 | 2 | 3 |
| A2_02_Layout | 11 | 5 | 13 | 0 | 0 |
| A2_03_TextField | 17 | 8 | 16 | 0 | 0 |
| A2_04_LazyColumn | 28 | 12 | 53 | 0 | 0 |
| A3_01_Material | 32 | 15 | 105 | 0 | 0 |
| A3_02_EffectHandling | 37 | 17 | 119 | 0 | 0 |
| A3_03_Navigation | 48 | 22 | 148 | 0 | 0 |
| A3_04_SwipeGestures | 48 | 22 | 139 | 0 | 0 |
| A3_05_SwipeDeleteUndo | 46 | 27 | 152 | 0 | 0 |
| A4_01_ImagePicker | 58 | 37 | 186 | 0 | 0 |
| A4_02_CameraXPermissions | 26 | 19 | 94 | 1 | 3 |
| A5_01_PeopleRoom3 | 69 | 58 | 267 | 0 | 0 |
| A5_02_UsedCarsRoom3 | 158 | 89 | 316 | 2 | 2 |
| A5_10_PeopleRetrofit | 76 | 54 | 242 | 0 | 0 |
| A5_11_NewsApiRetrofit | 62 | 28 | 74 | 0 | 0 |
| A5_12_NewsApiPagingRetrofit | 67 | 33 | 98 | 0 | 0 |
| A5_13_UsedCarsRetrofit | 171 | 80 | 314 | 2 | 2 |
| Shared | 130 | 81 | 479 | 3 | 3 |

Gesamt: 626 Quell-/Ressourcendateien mit ausschließlich Kommentaränderungen. Die zusätzlichen Markdown- und Nachweisdateien sind Dokumentation, kein produktiver Quellcode.

## Sprachregeln und Grenzen

AGENTS.md schreibt nun deutsche Inline-, Block- und KDoc-Kommentare sowie deutsche Didaktik-/Lernzielblöcke vor. Etablierte Begriffe wie ViewModel, UiState, StateFlow, Intent, Effect, Repository, ReadModel, DTO, Coroutine, Scope, Dispatcher, Callback, Lifecycle, Recomposition, Backstack, NavKey, Entry, Root Entry, Decorator, ViewModelStore, Predictive Back, State Restoration, One-Shot Read, Paging und Dependency Injection bleiben englisch.

Technische Bezeichner, Logging-Ausgaben, Testmethodennamen, String-Literale und Assertions sind unverändert. Englische Texte innerhalb auskommentierter Codebeispiele und unveränderte Direktiven wie `//region` sind keine verbliebenen Übersetzungsaufgaben. Build-Konfigurationen, Skripte und Bibliotheksversionen wurden nicht bearbeitet.

READMEs und TeachingMaterials werden langfristig zweisprachig gepflegt: `.md` für Englisch, `_ger.md` für Deutsch, gegenwärtig deutsche Priorität. Bestehende Dokumentnamen bleiben in dieser sprachlichen Quellcodekonsolidierung erhalten; die umfassende Dateinamen-/Linkmigration bleibt der gesonderten Konsolidierung vorbehalten. Dieser neue deutsche Bericht trägt bereits `_ger.md`. Eine spätere englisch kommentierte Exportversion wird getrennt erzeugt; es entsteht keine zweite produktive Quellcodebasis.

**A5_13 ist noch nicht architektonisch konsolidiert.** Es wurde nur sprachlich bearbeitet und ist keine Referenz für die endgültige REST- oder Navigationsarchitektur. Seine vorhandene Snapshot-Verwaltung wurde weder verändert noch als Zielarchitektur übernommen.

## Lexer- und Parser-Nachweis

Verwendet wurde der tatsächliche `org.jetbrains.kotlin.lexer.KotlinLexer` aus `kotlin-compiler-embeddable:2.4.21`, entsprechend der vorhandenen Kotlin-Version. `KtTokens.COMMENTS` unterscheidet Kommentare von Code. Keine Regex-basierte Kommentarentfernung aus Kotlin-Quelltext.

Zwei voneinander ergänzende Prüfungen:

1. Ein Inventarlauf erfasste je Datei Typ und exakten Text aller Nicht-Kommentar-Tokens einschließlich WHITESPACE. Ein längenpräfixierter SHA-256-Digest ist im [Quellenmanifest](LanguageConsolidationSources.json) vor/nach gespeichert.
2. Der unten vollständig gesicherte Prüfer las den ursprünglichen Inhalt direkt über `git show 088ff8ed:<Pfad>`, lexte Original und aktuellen Inhalt und verglich die Tokenlisten **direkt mit equals**, nicht nur ihre Hashes. Kommentaranzahl, Kommentararten und interne CR-/LF-Sequenzen blieben gleich. Geschützte Direktiven wurden zusätzlich auf Textgleichheit geprüft.

Tatsächliche Ausgabe, Exit-Code 0:

```text
PASS: files=1096, exactNonCommentTokens=763221, comments=4687, changedComments=2841
```

Die Übersetzung wurde nur in Lexer-gelieferten UTF-16-Kommentarspannen eingesetzt. Sämtlicher Text außerhalb dieser Spannen blieb unangetastet. XML-Kommentare wurden mit einem XML-DOM-Parser identifiziert; der DOM ohne Kommentare sowie der exakte Text außerhalb der Kommentarspannen blieben gleich. Auch XML-interne Kommentarzeilenumbrüche wurden erhalten.

### Reproduzierbarer Kotlin-Prüfer

Die folgende Hilfsklasse wurde außerhalb des Repositorys kompiliert und ausgeführt; sie verändert keine Projektdateien. Für die Wiederholung wird sie als `/tmp/TokenInvariant.java` gespeichert. Der Classpath enthält die vorhandenen Compiler-Embeddable- und Kotlin-Stdlib-JARs der Version 2.4.21; JDK 21 wurde verwendet. Die Pfadliste kann aus den `.kt`-Einträgen im Quellenmanifest erzeugt werden.

```java
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.jetbrains.kotlin.lexer.KotlinLexer;
import org.jetbrains.kotlin.lexer.KtTokens;

public class TokenInvariant {
   record Token(String type, String text) {}
   record Scan(List<Token> tokens, List<Token> comments) {}

   static Scan scan(String source) {
      KotlinLexer lexer = new KotlinLexer();
      lexer.start(source);
      List<Token> tokens = new ArrayList<>();
      List<Token> comments = new ArrayList<>();
      while (lexer.getTokenType() != null) {
         var type = lexer.getTokenType();
         String value = source.substring(lexer.getTokenStart(), lexer.getTokenEnd());
         Token token = new Token(type.toString(), value);
         if (KtTokens.COMMENTS.contains(type)) {
            comments.add(token);
         } else {
            // Auch Whitespace und sämtliche String-Inhalte exakt vergleichen.
            tokens.add(token);
         }
         lexer.advance();
      }
      return new Scan(tokens, comments);
   }

   static String breaks(String text) {
      StringBuilder result = new StringBuilder();
      for (char c : text.toCharArray()) {
         if (c == '\r' || c == '\n') result.append(c);
      }
      return result.toString();
   }

   public static void main(String[] args) throws Exception {
      Path root = Path.of(args[0]);
      int files = 0, tokens = 0, comments = 0, changed = 0;
      for (String file : Files.readAllLines(Path.of(args[2]))) {
         if (file.isBlank()) continue;
         Process git = new ProcessBuilder("git", "show", args[1] + ":" + file)
            .directory(root.toFile()).start();
         String original = new String(git.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
         if (git.waitFor() != 0) throw new IllegalStateException("git show: " + file);
         String current = Files.readString(root.resolve(file), StandardCharsets.UTF_8);
         Scan before = scan(original), after = scan(current);
         if (!before.tokens().equals(after.tokens())) {
            throw new IllegalStateException("Non-comment tokens changed: " + file);
         }
         if (before.comments().size() != after.comments().size()) {
            throw new IllegalStateException("Comment count changed: " + file);
         }
         for (int i = 0; i < before.comments().size(); i++) {
            Token a = before.comments().get(i), b = after.comments().get(i);
            if (!a.type().equals(b.type()) || !breaks(a.text()).equals(breaks(b.text()))) {
               throw new IllegalStateException("Comment structure changed: " + file);
            }
            String text = a.text();
            if (text.matches("(?s).*(?i:region|endregion|noinspection|@formatter:|language=|ktlint|detekt|SPDX-|Copyright|Licensed under).*")
               && !text.equals(b.text())) {
               throw new IllegalStateException("Protected directive changed: " + file);
            }
            if (!a.text().equals(b.text())) changed++;
         }
         files++;
         tokens += before.tokens().size();
         comments += before.comments().size();
      }
      System.out.println("PASS: files=" + files + ", exactNonCommentTokens=" + tokens +
         ", comments=" + comments + ", changedComments=" + changed);
   }
}
```

Aufruf nach Setzen von `KOTLIN_LEXER_CLASSPATH` auf diese beiden vorhandenen JARs:

```bash
javac -cp "$KOTLIN_LEXER_CLASSPATH" /tmp/TokenInvariant.java
java -cp "/tmp:$KOTLIN_LEXER_CLASSPATH" TokenInvariant "$PWD" 088ff8ed /tmp/ap8b-sources.txt
```

## Aktualisierte Lehrmaterialien

65 vollständige Kotlin-Codekopien wurden gegen ihre tatsächlichen Quellen erneuert und jede zugehörige SHA-256-Angabe geprüft:

- 38 in [SharedNavigationCodeExamples](../03_Navigation3/SharedNavigationCodeExamples.md).
- 17 in [Retrofit CodeExamples](../05_Retrofit/CodeExamples.md).
- 10 in [RoomVsRetrofit](../11_ArchitectureComparison/RoomVsRetrofit.md).

Quellenverzeichnis Retrofit, SourceIndex, zentrale README sowie Navigations-/Retrofit-Einstiege und Navigationsdesign verweisen auf den neuen Sprachstand. Der historische Bericht AP 7b.4 kennzeichnet seine damalige englische Kommentarkonvention als historisch; seine Testergebnisse wurden nicht überschrieben. A5_13 ist zusätzlich in seiner deutschen README als noch nicht konsolidierte Architektur gekennzeichnet.

Diagramme, fachliche Erläuterungen und Lernziele bleiben inhaltlich gültig: Die Kommentarübersetzung verändert weder Komponenten noch Datenflüsse. Ihre technische Neuentwicklung war nicht Gegenstand dieses Arbeitspakets. Die vollständige deutsche didaktische Aufbereitung und zweisprachige Konsolidierung folgen in AP 9a bis AP 9e.1.

## Projektübergreifende Prüfungen

Unverändert verwendet:

```bash
./scripts/assembleDebug.sh
./scripts/testDebugUnitTest.sh
```

Die vorhandenen Skripte berücksichtigen alle 17 Anwendungen; der Unit-Runner prüft zusätzlich Shared über einen Anwendungs-Build. Skripte und Berichtshelfer wurden nicht geändert. JDK 21 wurde über JAVA_HOME gewählt. Die zweite Ausführung prüfte den endgültigen Quellstand nach der letzten sprachlichen Nachprüfung.

| Lauf | Vorhandenes Skript | Beginn (lokal) | Gemessene Gesamtdauer | Exit-Code |
|---|---|---|---:|---:|
| Erstlauf | assembleDebug.sh | 2026-12-13T12:46:35+0100 | 61.536 s | 0 |
| Erstlauf | testDebugUnitTest.sh | 2026-12-13T12:47:36+0100 | 102.94 s | 0 |
| Abschlusslauf | assembleDebug.sh | 2026-12-13T12:50:32+0100 | 29.646 s | 0 |
| Abschlusslauf | testDebugUnitTest.sh | 2026-12-13T12:51:02+0100 | 29.254 s | 0 |

**Erstlauf: 1.335 Tests tatsächlich ausgeführt, 1.335 erfolgreich, 0 Fehler, 0 Skips.** A2_02 hat keine Unit-Testquellen (NO-SOURCE). Im Abschlusslauf wurden dieselben 1.335 Ergebnisse als UP-TO-DATE bestätigt; sie sind keine weiteren 1.335 Testausführungen. Keine FROM-CACHE-Testaufgabe. Alle 17 App-Builds waren in beiden Läufen erfolgreich.

Die Modulzeiten unten sind die von Gradle ausgegebenen gerundeten Dauern; die präzise gemessenen Skript-Gesamtdauern stehen oben. Ein assembleDebug-Task ohne Cache-Zusatz ist kein Nachweis einer vollständigen Neukompilierung aller abhängigen Tasks.

| Modul | Abschluss-Build: Gradle-Dauer / Taskstatus | Tests | OK | Fehler | Skips | Unit-Erstlauf → Abschlusslauf | Unit-Abschluss: Gradle-Dauer | Exit |
|---|---|---:|---:|---:|---:|---|---:|---:|
| Shared | mit den App-Builds kompiliert | 203 | 203 | 0 | 0 | ausgeführt → UP-TO-DATE | 1s | 0 |
| A2_01_Count | 2s / Task ohne Cache-Zusatz | 1 | 1 | 0 | 0 | ausgeführt → UP-TO-DATE | 548ms | 0 |
| A2_02_Layout | 1s / Task ohne Cache-Zusatz | 0 | 0 | 0 | 0 | no-tests → no-tests | 1s | 0 |
| A2_03_TextField | 1s / Task ohne Cache-Zusatz | 6 | 6 | 0 | 0 | ausgeführt → UP-TO-DATE | 1s | 0 |
| A2_04_LazyColumn | 1s / Task ohne Cache-Zusatz | 4 | 4 | 0 | 0 | ausgeführt → UP-TO-DATE | 1s | 0 |
| A3_01_Material | 1s / Task ohne Cache-Zusatz | 20 | 20 | 0 | 0 | ausgeführt → UP-TO-DATE | 1s | 0 |
| A3_02_EffectHandling | 1s / Task ohne Cache-Zusatz | 29 | 29 | 0 | 0 | ausgeführt → UP-TO-DATE | 1s | 0 |
| A3_03_Navigation | 1s / Task ohne Cache-Zusatz | 37 | 37 | 0 | 0 | ausgeführt → UP-TO-DATE | 1s | 0 |
| A3_04_SwipeGestures | 1s / Task ohne Cache-Zusatz | 36 | 36 | 0 | 0 | ausgeführt → UP-TO-DATE | 1s | 0 |
| A3_05_SwipeDeleteUndo | 1s / Task ohne Cache-Zusatz | 30 | 30 | 0 | 0 | ausgeführt → UP-TO-DATE | 1s | 0 |
| A4_01_ImagePicker | 1s / Task ohne Cache-Zusatz | 82 | 82 | 0 | 0 | ausgeführt → UP-TO-DATE | 1s | 0 |
| A4_02_CameraXPermissions | 1s / Task ohne Cache-Zusatz | 12 | 12 | 0 | 0 | ausgeführt → UP-TO-DATE | 1s | 0 |
| A5_01_PeopleRoom3 | 1s / Task ohne Cache-Zusatz | 112 | 112 | 0 | 0 | ausgeführt → UP-TO-DATE | 1s | 0 |
| A5_02_UsedCarsRoom3 | 1s / UP-TO-DATE | 237 | 237 | 0 | 0 | ausgeführt → UP-TO-DATE | 1s | 0 |
| A5_10_PeopleRetrofit | 1s / Task ohne Cache-Zusatz | 132 | 132 | 0 | 0 | ausgeführt → UP-TO-DATE | 1s | 0 |
| A5_11_NewsApiRetrofit | 1s / UP-TO-DATE | 57 | 57 | 0 | 0 | ausgeführt → UP-TO-DATE | 1s | 0 |
| A5_12_NewsApiPagingRetrofit | 1s / UP-TO-DATE | 80 | 80 | 0 | 0 | ausgeführt → UP-TO-DATE | 1s | 0 |
| A5_13_UsedCarsRetrofit | 1s / UP-TO-DATE | 257 | 257 | 0 | 0 | ausgeführt → UP-TO-DATE | 1s | 0 |

Dauerhafte maschinenlesbare Ergebnissicherung einschließlich beider Konsolenzusammenfassungen, Taskstatus, Testzahlen, Startzeiten, Exit-Codes und Log-Prüfsummen: [LanguageConsolidationChecks.json](LanguageConsolidationChecks.json).

Android-Gesamttests wurden wie beauftragt **nicht** ausgeführt. Sie bleiben Teil der späteren technischen Gesamtabnahme. Es gab in den Build-/Unit-Läufen keine offenen Fehler, keine Assertion-Abschwächung und keine Timeout-Erhöhung.

## Git-Abschluss und offene Punkte

AGENTS.md enthält ausschließlich die freigegebene allgemeine Sprachregel und die langfristige Dokumentations-/Exportregel; Navigations- und Persistenzregeln bleiben bestehen. Keine Architekturänderungen, neuen Features oder funktionalen A5_13-Modernisierungen.

Die vollständige Dateiübersicht mit Vorher-/Nachher-Datei-SHA-256 und Token-Fingerprints steht im [Quellenmanifest](LanguageConsolidationSources.json). Die geänderten Kommentarzahlen sind unten zusätzlich verlinkt.

Offen bleiben die ausdrücklich zurückgestellte technische A5_13-Konsolidierung, die didaktische Vollaufbereitung und zweisprachige Dateinamenmigration sowie die späteren Android-Gesamttests. Diese offenen Arbeiten verhindern nicht die sprachliche Abnahme.

Git-Abschlusskontrolle ausgeführt: `git status`, `git diff --stat`, `git diff --check`, `git diff --name-only`, `git ls-files --others --exclude-standard` und `git log -1 --oneline`. Alle Befehle mit Exit-Code 0; `diff --check` ohne Befund. 637 versionierte Dateien geändert: 616 Kotlin-, 10 XML- und 11 Markdown-Dateien. Hinzu kommen die drei neuen Nachweisdateien in diesem Themenverzeichnis. Änderungen beschränken sich auf Lehrprojekte/Shared-Kommentare, freigegebene Dokumentation und AGENTS.md. Keine Build-/Testskripte, Konfigurationen oder Serverdateien verändert. HEAD weiterhin `088ff8ed`; kein Commit, Merge, Push oder Branchwechsel.

## Vollständige Dateiliste

Das [Quellenmanifest](LanguageConsolidationSources.json) enthält alle untersuchten Kotlin-Dateien und die geänderten XML-Dateien mit relativen Pfaden, Kommentarzahlen und Vorher-/Nachher-Prüfsummen. Einträge mit `changedComments > 0` sind die bearbeiteten Kommentar-Dateien. Die Projektbilanz oben fasst diese Liste zusammen.
