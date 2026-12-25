# Vereinsmelder: Verlauf, Freigabe und Startkarten

Freigegeben am 25.12.2026.

## Ziel und Warum
Vereine melden heute per Mail, Telefon oder Papier. Künftig melden sie ihre Mannschaften selbst in der App
an und ab. Niemand trägt mehr Meldungen von Hand zusammen, und bei Streitfällen gibt es einen Nachweis.
(Das Warum ist unsere Lesart, der nicht widersprochen wurde.)

## Was gebaut wird
1. **Melden:** Vereine melden und melden ab bis zur Meldefrist, danach nur noch der Admin. Abgemeldet wird
   genau die angeklickte Mannschaft.
2. **Verlauf:** je Wettbewerb, wer wann was gemeldet oder abgemeldet hat. Vereine sehen den eigenen, der
   Admin alle. Öffentlich bleibt nur die Liste der Mannschaften.
3. **Zugang:** Neue Benutzer melden erst nach Freigabe durch den Super-Manager ihres Vereins oder den Admin.
4. **Telefon und Papier:** Der Admin trägt für Vereine ein; im Verlauf steht „durch Admin“.
5. **Startkarte:** Spielerliste je Verein (Name, Passnummer). Je Mannschaft eine Auswahl daraus, freiwillig
   schon beim Melden, änderbar bis zum Wettbewerbstag. Der Admin sieht fehlende Karten und druckt alle.
   Spielernamen sehen nur der eigene Verein und der Admin.

## Nicht enthalten
E-Mail-Bestätigungen und „Passwort vergessen“ (nächster Schritt).

## Ansätze
- **Bestehende App erweitern (gewählt):** Wettbewerbe, Vereine, Benutzer und Melden sind vorhanden.
- Neu bauen: verwirft Funktionierendes ohne Gewinn.
- Verlauf nur aus Feldern an der Mannschaft: spart eine Tabelle, verliert aber Zwischenschritte. Deshalb ein
  eigenes, nur wachsendes Protokoll.

## Festlegungen beim Bauen (nicht abgefragt)
- Freigabe = Rolle Manager oder Super-Manager. Bestehende Benutzer mit Verein behalten ihren Zugang.
- Ohne Meldefrist ist Melden bis einschließlich Wettbewerbstag möglich. Uhrzeiten gelten in Europe/Berlin.
- Startkarte ist bis einschließlich Wettbewerbstag änderbar, für den Admin immer. „Fehlt“ = kein Spieler.
- Passnummer ist Pflicht und im Verein eindeutig. Auf einer Startkarte stehen höchstens 5 Spieler
  (Vorgabe vom 25.12.2026, gilt auch für den Admin); eine Mindestzahl gibt es nicht.
- Entfernte Spieler werden nur ausgeblendet, damit alte Startkarten vollständig bleiben.
- Alte Meldungen werden in den Verlauf übernommen; wer gemeldet hat, ist dort „unbekannt“.
- Auch Änderungen der Startkarte stehen im Verlauf (ohne Spielernamen).

## Nachtrag vom 25.12.2026: Passliste aus Databricks
Auf der Startkarte stehen Vorname, Name und Passnummer. Diese Daten liegen schon in Databricks
(`eisstocksportkreis200.paesse.paesse`), deshalb kommt die Spielerliste von dort:
- Der Admin startet den Abgleich per Knopf unter Stammdaten > Vereine. Die App liest nur und schreibt nie zurück.
- Übernommen werden nur Vorname, Nachname, Passnummer und Verein. Geburtsdaten bleiben in Databricks.
- Spieler aus der Passliste sind in der App nicht änderbar. Vereine können Spieler von Hand ergänzen
  (z. B. ein Pass, der noch nicht in der Liste steht); taucht die Passnummer später auf, wird daraus derselbe Spieler.
- Wer nicht mehr in der Passliste steht, wird ausgeblendet. Eine leere oder unvollständige Antwort ändert nichts.
- Vereine werden über den Namen zugeordnet (Groß-/Kleinschreibung und Satzzeichen egal), abweichende Namen über
  „Name in der Passliste“ am Verein. Nicht zuordenbare Vereine werden gemeldet, nicht automatisch angelegt.
- Zugangsdaten kommen aus Umgebungsvariablen. Ohne sie ist der Knopf deaktiviert.
