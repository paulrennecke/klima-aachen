# Changelog

## v1.2.0-beta.2
- **Homescreen-Widget behoben:** Fehler in Release-Builds behoben, durch den das Widget nicht geladen werden konnte (R8-Schutzregeln für WorkManager/Glance, Lade-Layout sowie Update auf Jetpack Glance `1.2.0` & WorkManager `2.12.0`).
- **Formatierter Änderungsverlauf:** Markdown-Hervorhebungen (`**fett**`, `*kursiv*`, `` `Code` ``) werden im Update-Dialog und im In-App-Changelog jetzt sauber dargestellt.
- **Dokumentation & Build:** Überarbeitete README mit neuen App- und Widget-Screenshots sowie aktualisierte Build-Toolchain (AGP `9.5.3`, Gradle `9.9.4`).

## v1.2.0-beta.1
- **Material 3 Expressive Redesign:** Überarbeiteter Karten-Header mit App-Logo als Info-Button, vernetzte Auswahlleisten, direkte Status-Icons für Fest/Relativ/Verlauf, einheitliche Flächen-Karten und sanfte Screen-Übergänge.
- **Hintergrundkarten aus dem Klimanetz:** Zusätzlich zu OpenStreetMap jetzt auch *TopPlusOpen (Graustufen & Farbe)*, *Basemap.de Farbe* und *Luftbild NRW (DOP)* – inkl. sofortiger Offline-Kartenvorschau von Aachen im neuen Reiter **Karte & App**.
- **Flexible Kartendarstellung:** Schärfere Kartenkacheln, Kartenstil umschaltbar zwischen *Auto*, *Hell* und *Dunkel* sowie einstellbare Schriftfarbe auf Karten-Stationen (*Auto*, *Hell*, *Dunkel*).
- **Homescreen-Widget & Einstellungen:** Material-3-Expressive-Widget-Design mit Vektor-Icons im Footer, aktualisierter Widget-Vorschau beim Hinzufügen, Live-Größenumschalter (`4×2` / `4×3` / `4×4`), klar umrahmter Einzel-Widget-Konfiguration, optional abschaltbaren Hintergrund-Updates („Aus“) und Start-Dialog mit Vorschau & „Nicht mehr fragen“.
- **App-Symbol, Changelog & Feedback:** Neues umschaltbares *Expressiv*-App-Symbol mit dynamischen Android-Theme-Farben, direkter Änderungsverlauf (Changelog) in der App sowie Feedback-Option unter **Karte & App → App-Updates**.
- **Bedienung & Stabilität:** Zuverlässiger Einhand-Doppeltipp-Zoom, verankerter Pin beim Heranfahren, automatisches Nachscrollen beim Stationsvergleich, kurze Erklärungen bei den Warnungen und aktualisierte Anleitung.

## v1.1.0
- Multi-Stations-Vergleich im Verlauf: Mehrere Stationen gleichzeitig sowie den Ø Stadt Aachen im 24h- und 30-Tage-Graphen vergleichen (mit Suchfeld und 5-Minuten-Cache).
- Dunkler Kartenstil: Optional aktivierbar unter Einstellungen -> Karte -> Dunkler Kartenstil (standardmäßig deaktiviert).
- Windrichtungspfeile auf der Karte: Kompakte Richtungspfeile direkt auf den Stationsmarkern bei Auswahl von Wind oder Böen.
- Gefühlte Temperatur & Taupunkt: Berechnung nach Windchill/Heat-Index bzw. Magnus-Formel in den Stationsdetails.
- Auto-Refresh & Stand-Anzeige: Automatisches Aktualisieren beim Zurückkehren in die App (ab 5 Min.) plus „Stand HH:mm“-Button auf der Karte.
- Verbesserter In-App-Updater: Unterstützung für Vorabversionen (Beta-Schalter & GitHub-Repo-Link unter Informationen) sowie Hinweis auf verfügbare Beta-Updates beim Update-Check.
- Deutlich kleinere App (~2,9 MB statt ~15,4 MB) durch Entfernung ungenutzter Bibliotheken und aktivierte Code-/Ressourcen-Optimierung.

## v1.0.0
- Erstes öffentliches Release von Klima Aachen mit Live-Karte, Farbskalen, relativem Farbverlauf-Overlay, interaktiven 24h-/30-Tage-Verläufen, konfigurierbaren Homescreen-Widgets, Schwellenwert-Warnungen und In-App-Updater.
