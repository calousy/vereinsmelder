# Passwort vergessen und E-Mail-Bestätigungen

Freigegeben am 25.12.2026.

**Ziel:** Benutzer setzen ein vergessenes Passwort selbst zurück. Vereine bekommen jede Meldung und Abmeldung
bestätigt, auch wenn der Admin sie einträgt.

## Verhalten
- **Passwort vergessen:** Benutzername oder E-Mail eingeben, Link per Mail. Eine Stunde gültig, nur einmal nutzbar.
  Immer dieselbe Antwort, egal ob es das Konto gibt. Höchstens alle 5 Minuten eine Mail je Konto.
- **Bestätigung:** nach Melden und Abmelden an alle freigegebenen Manager und Super-Manager des Vereins, mit
  Mannschaft, Wettbewerb, Datum, Meldefrist, wer und wann, Link. Keine Spielernamen. Startkarten lösen keine Mail aus.
- **Ausfall:** Eine nicht zustellbare Mail ändert nichts an der Meldung. Verbindlich ist der Verlauf.
- **Einrichtung:** über Umgebungsvariablen. Ohne sie gehen keine Mails raus, „Passwort vergessen“ verweist an den Admin.

## Ansätze
- **Mailserver über SMTP (gewählt):** geht mit jedem Anbieter. Versand im Hintergrund, erst wenn gespeichert ist.
- Versanddienst mit eigener Schnittstelle: bindet an einen Anbieter, ohne Vorteil bei dieser Menge.
- Versand mitten im Melden: einfacher, aber ein langsamer Mailserver würde das Melden aufhalten.

## Festlegungen beim Bauen (nicht abgefragt)
- Jeder Empfänger bekommt eine eigene Mail und sieht die Adressen der anderen nicht.
- Vom Link wird nur eine Prüfsumme gespeichert. Seine Adresse kommt aus der Einstellung, nie aus der Anfrage.
- Ein neues Passwort oder eine geänderte E-Mail macht offene Links ungültig.
- Eine E-Mail-Adresse, die schon ein anderes Konto hat, lässt sich in den Einstellungen nicht eintragen.
- Die Verbindung zum Mailserver muss verschlüsselt sein.
