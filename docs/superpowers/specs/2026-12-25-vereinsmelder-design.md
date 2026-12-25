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
- Passnummer ist freiwillig, im Verein aber eindeutig. Es gibt keine Mindest- oder Höchstzahl an Spielern.
- Entfernte Spieler werden nur ausgeblendet, damit alte Startkarten vollständig bleiben.
- Alte Meldungen werden in den Verlauf übernommen; wer gemeldet hat, ist dort „unbekannt“.
- Auch Änderungen der Startkarte stehen im Verlauf (ohne Spielernamen).
