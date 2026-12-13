# Rabenfels – Die Flut der Vergessenen (NeoForge 1.21.1)

## JAR-Datei bauen lassen (ohne etwas zu installieren)

1. Auf github.com einloggen, oben rechts **+ → New repository**. Name: `rabenfels`, **Create repository**.
2. Diese ZIP-Datei entpacken. Auf der Repository-Seite **uploading an existing file** anklicken.
3. **Alle Dateien und Ordner** aus dem entpackten Ordner ins Browserfenster ziehen (auch den Ordner `.github`) und unten **Commit changes** klicken.
   - Falls `.github` beim Hochladen fehlt: **Add file → Create new file**, als Namen `.github/workflows/build.yml` eintippen, den Inhalt aus `WORKFLOW-build.yml` einfügen und committen.
4. Oben auf den Reiter **Actions** gehen. Falls gefragt wird, Workflows aktivieren. Der Bau startet automatisch (dauert beim ersten Mal ca. 5–15 Minuten).
5. Wenn der Lauf einen grünen Haken hat: anklicken, ganz unten bei **Artifacts** `Rabenfels-Mod` herunterladen. In der ZIP liegt `rabenfels-1.0.0.jar`.
6. Bei rotem Kreuz: Lauf anklicken, auf den roten Schritt klicken und die Fehlermeldung kopieren, dann korrigieren wir den Code.

## Installieren

- NeoForge **21.1.268** für Minecraft 1.21.1 installieren.
- `rabenfels-1.0.0.jar` in den Ordner `mods` legen (bei Multiplayer auf Server UND bei allen Spielern).

## Testen (nur Operatoren)

- `/tsunami spawn small|large|mega|apocalypse` – Welle sofort starten (kommt von vorne auf dich zu)
- `/tsunami status` – aktuelle Wahrscheinlichkeiten, Trockentage, Bergbau-Zähler
- `/tsunami roll` – Ereignisrad sofort drehen
- `/tsunami clear` – alle Wellen entfernen

## Einstellungen

Datei `rabenfels-tsunami.toml` (im Ordner `config`, bzw. `serverconfig` je nach Setup): Höhen, Tempos, Wahrscheinlichkeiten, Boni, Breite, Schaden, Startentfernung, Wackel-Reichweite.

## Funktionsweise

- Die Welle ist ein animiertes 3D-Mesh (gekrümmter, überhängender Kamm, Schaum, Wellenbewegung). Es werden **nie Wasserblöcke gesetzt oder Blöcke verändert**, deshalb bleibt nichts zurück und es gibt nichts aufzuräumen, auch nicht nach einem Neustart.
- Der Server steuert die Welle, alle Spieler sehen sie an derselben Stelle.
- Ereignisrad: einmal pro Minecraft-Tag. Wahrscheinlichkeitsrad: bei jedem neuen Regenabschnitt (+5 Prozentpunkte für einen zufälligen Typ).
- Trockenheit (5 Tage ohne Regen): Megaflut +15, Apokalypse +5. Bergbau (128 Stein-/Erzblöcke): alle vier Typen +10. Boni werden von „Kein Tsunami“ abgezogen, die Summe bleibt immer 100 %.
- Nach jedem ausgelösten Tsunami werden alle Boni und der Bergbau-Zähler zurückgesetzt.
- Creative-Spieler werden mitgezogen, bekommen aber keinen Schaden.
