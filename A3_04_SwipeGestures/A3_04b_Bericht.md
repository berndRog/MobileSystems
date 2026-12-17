# A3_04b – Editor mit PersonForm

Basis ist `e4665d4e` auf `develop/simplified`. Der Arbeitsbaum war zu Beginn
sauber.

## Geänderte Dateien

| Änderung | Dateien |
| --- | --- |
| Bytegleich aus A4_01 übernommen | `create_detail/PersonForm.kt`, `create_detail/PersonInputMapping.kt`, `create_detail/PersonValidator.kt` |
| Editor auf das Formular umgestellt | `create_detail/PersonUiState.kt`, `create_detail/PersonViewModel.kt`, `create_detail/comp/PersonAdapter.kt`, `create_detail/comp/PersonScreen.kt` |
| Import angepasst | `di/appModules.kt` |
| Alte Implementierung entfernt | `ui/people/PersonFormMapping.kt`, `ui/people/PersonValidator.kt` |
| Tests angepasst | `PersonViewModelNormalizationTest.kt`, `PersonLoadCourseTest.kt`, `PersonLoadFailureTest.kt`, `PersonSaveValidationTest.kt` |
| Tests wie vereinbart ersetzt | `PersonNormalizationTest.kt` (7 Tests) durch `PersonFormMappingTest.kt` (4) und `PersonInputMappingTest.kt` (8), beide bytegleich aus A4_01 |

Der Editor hält die Eingaben als Strings. Save normalisiert und validiert
das Formular. Danach erzeugt das Mapping eine Domain-Person, deren leere
optionale Werte `null` sind. Das E-Mail-Feld verwendet
`KeyboardType.Email`. Der statische `ImageRenderer` bleibt im Editor.

## Prüfungen

Der Debug-Build ist erfolgreich. Die Testzahlen stammen aus den aktuellen
Gradle-XML-Berichten vom 17. Dezember 2026.

| Tests | Kurs | Validierung | Bestanden | Fehler | Fehlschläge | Übersprungen |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Unit-Tests mit `--rerun` | 13 | 27 | 40 | 0 | 0 | 0 |
| Android-Tests auf Pixel_10, `emulator-5554` | 3 | 7 | 10 | 0 | 0 | 0 |

Beide Restesuchen blieben ohne Treffer. `cmp` bestätigte die
Bytegleichheit der drei kopierten Produktivdateien. `git diff --check`
meldete keine Auffälligkeiten.

## UI-Prüfung auf dem Pixel_10

Die vorgegebenen Schritte wurden über die App-Oberfläche mit
ADB-Eingaben und UI-Automator geprüft. Die Android-Tests liefen separat.

- `Anna Lena Meyer Schmidt` nur mit Namen gespeichert. Der Listeneintrag
  enthält weder E-Mail noch Telefon. Nach dem Öffnen sind beide Felder leer.
- `0511 123` Zeichen für Zeichen eingegeben, gespeichert und erneut geöffnet.
  Die Nummer wird vollständig angezeigt. Nach dem Leeren und Speichern fehlt
  sie auch in der Liste.
- `abc` im E-Mail-Feld löst beim Speichern eine Fehlermeldung aus. Die
  Eingaben bleiben sichtbar. System Back schließt den Editor. Beim erneuten
  Öffnen ist das E-Mail-Feld wieder leer.
- Rechtswischen öffnet den Editor. Linkswischen zeigt die Rückfrage. Die
  Testperson blieb bis zur Bestätigung erhalten und wurde danach entfernt.

## Abweichungen und offene Punkte

Keine Abweichungen vom Auftrag.

`normalized()` lässt `imagePath` wie vereinbart unverändert. Die übrigen
A3-Projekte haben ihr eigenes Arbeitspaket. Claude übernimmt den
Kommentar in `Person.kt` sowie READMEs und Lehrmaterialien.

Der Änderungsumfang liegt in A3_04. Domain-Modell, Liste, Wischgesten,
Repository, Navigation, Effects, Shared und die übrigen Projekte wurden
für diesen Auftrag nicht bearbeitet. Der Stand ist uncommittet.

## Commit-Vorschlag nach Freigabe

```bash
git add A3_04_SwipeGestures
git commit -m "refactor(A3_04): keep editor input in PersonForm" \
  -- A3_04_SwipeGestures
```
