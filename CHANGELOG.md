# Changelog

## v1.3.2
- **Widget & Live-Vorschau:** Mitlaufende (sticky) Live-Vorschau beim Scrollen, kompaktere Widget-Einstellungen ohne doppelte GPS/Manuell-Knöpfe, interaktive Vorschau (inkl. funktionierendem Aktualisieren-Knopf & Hinweis-Meldungen) sowie korrigierter Aktualisieren-Button im Homescreen-Widget (gesamter *Stand*-Button aktualisiert direkt, ohne die App zu öffnen).
- **Amtliche Wetterwarnungen (DWD):** Warnungen werden jetzt im „Mein Aachen“-Bereich statt über der Karte gelistet, mit dreieckigem Warnsymbol im „Bei dir“-Knopf. Einzelne Warnungen lassen sich direkt in der App oder an der Benachrichtigung ignorieren/ausblenden, und In-App-Warnungen sind unter *Einstellungen → Warnungen* abschaltbar.
- **Datenschutz & Build-Varianten:** Target SDK 36, transparenter In-App-Hinweis vor dem optionalen Hintergrund-Standort, verlinkte Datenschutzerklärung sowie getrennte Build-Varianten (`github` mit In-App-Updater & `play` für Google Play).

## v1.3.1
- **Historischer Zeitstrahl (24h / 30 Tage):** Regenradar entfernt; stattdessen lässt sich die Karte inkl. Farbverlauf, Durchschnitt und „Bei dir“-Schnellansicht über einen Zeitstrahl bis zu 24 Stunden bzw. 30 Tage zurückspulen.
- **Datenquellen & Initial-Standards:** Kompakter, aufklappbarer Quellen-Bereich unter *Karte & App* mit Erklärungen zu Datenumfang und Kalibrierung sowie Hinweis-Dialog beim Aktivieren unkalibrierter Quellen (RWTH, EDKA, Sensor.Community). Initial sind Klimanetz, NRW und DWD aktiv (auf der Karte Klimanetz vorausgewählt), die Farbskala auf **Relativ** mit aktiviertem **Verlauf**, und ein Knopf stellt jederzeit die Initial-Einstellungen wieder her. Beim Update auf v1.3.1 werden Karte & Stil, Stations-Quellen, Skala/Verlauf und aktive Datenquellen einmalig auf diese Standards zurückgesetzt.
- **Karten-Auswahl & Standort:** Kompaktere, visuelle Hintergrundkarten-Vorschau im Schnellmenü (inkl. Bäume & Bezirke in der Zeile *Karte & Stil*). Der eigene GPS-Standort ist immer sichtbar, der globale Pin nur im manuellen Modus – beim Verschieben werden alle berücksichtigten Stationen eingeblendet.
- **Stationsdetails & Transparenz:** Ausklappbare Erklärtexte mit Quellen-Links für Messwerte und Luftqualität (inkl. X-Achsen-Beschriftung), direkter Link zu den Originaldaten an jeder Station, synchronisierte Messwert-Reihenfolge im Verlauf mit Vorauswahl des aktiven Karten-Messwerts sowie Entfernung der Vordeaktivierung von Sensor #12935 (PM10/PM2.5).
- **Schnellansicht & Feinschliff:** „Bei dir“ zeigt den aktuell gewählten Karten-Messwert (Regen bleibt in „Mein Aachen“), Header-Menüs schließen offene Listen/Übersichten automatisch, bereinigte Quellen-Attribution auf der Karte und verbesserte Darstellung ausgeblendeter Stationen.

## v1.3.0
- **Neue Datenquellen:** RWTH (Physikzentrum & Klimageo mit Live-OCR), DWD inkl. Wetterwarnungen, Pollen/UV & Regenradar, Flugplatz EDKA und Sensor.Community – mit 10 Messwerten (u. a. PM10, PM2.5, NO₂, Regen, Druck).
- **Quellen-Auswahl:** Karte, Stationsliste und „Mein Aachen“ nutzen dieselbe Quellen-Auswahl; Quellen lassen sich komplett aus der App entfernen.
- **Stationen & Werte ignorieren:** Fehlerhafte Stationen oder einzelne Messwerte lassen sich überall ausblenden – auch direkt aus jeder Stationsansicht.
- **Einheitliche Stationsansichten** mit Icons und Stationsvergleich auch für Luftqualität (NRW).
- **„Mein Aachen“:** Umschalter GPS/Pin, Aktualisieren-Knopf, Schließen per Wischen.
- **Neue Warnungen** (optional): DWD, Starkregen, Luftqualität, Schwüle, starke Sonne.
- **App-Updates:** Direktsprung zu den Update-Einstellungen, Hinweis auf Betas und Installation anderer Versionen.

## v1.2.0
- **Material 3 Expressive Redesign & Schnellmenü:** Überarbeiteter Karten-Header mit App-Logo als Info-Button, vernetzte Auswahlleisten, kompaktes Schnellmenü direkt im Header für Hintergrundkarte, Kartenstil (*Auto/Hell/Dunkel*), Farbskala (*Fest/Relativ/Verlauf*) und alle Karten-Ebenen sowie sanfte Screen-Übergänge.
- **„Mein Aachen“ Live-Überblick & Cockpit:** Neues Live-Cockpit am unteren Kartenrand (*Bei dir*) mit Schnell-Aktualisierung und aufklappbarem Dashboard für alle 5 Messwerte (*Temp, Wind, Böen, Feuchte, Sonne*), 1–5 nächste Stationen (Einzelstation oder Mittelwert), Spannweite, angepinnte Favoriten, Stadtbezirks-Ranking sowie Luftqualität & Niederschlag.
- **6 Hintergrundkarten & Offene Daten Aachen:** Zusätzlich zu OpenStreetMap jetzt auch **Stadtplan Aachen**, **TopPlusOpen** (*Grau & Farbe*), **Basemap.de Farbe** und **Luftbild NRW (DOP)** sowie zuschaltbare Ebenen für das **Baumkataster Aachen** und die **Stadtbezirke Aachen** (mit Live-Durchschnitten), schärfere Kartenkacheln und einstellbare Schriftfarbe auf Karten-Stationen (*Auto/Hell/Dunkel*).
- **Luftqualität & Niederschlag (LANUK NRW):** Integration der Aachener LANUK-NRW-Stationen – getrennt steuerbar als **NRW Live** (*Burtscheid* & *Wilhelmstraße* mit einheitlicher Klimadarstellung, 24h-/30T-Verlaufsvergleich, Langzeitdaten seit 2010 & Pin-Funktion), optional zuschaltbare kompakte **NO₂ Passiv**-Marker mit Monatsstand sowie eigener Tab **Luft NRW** in der Stationsliste. Dank lokalem Cache sofort beim App-Start sichtbar.
- **Homescreen-Widgets (`2×1` bis `4×4`) & gepinnte Stationen:** Überarbeitetes Widget-Design (Jetpack Glance `1.2.0` & WorkManager `2.12.0`), jetzt bis auf **`2×1`** verkleinerbar (Live-Vorschau `2×1`–`4×4`, gegen Abschneiden optimiert), kein Mittelwert bei nur einer Station, klar umrahmte Einzel-Widget-Konfiguration, Schalter & Verwaltungs-Dialog für **gepinnte Stationen** (inkl. Live-NRW), optional abschaltbare Hintergrund-Updates (*Aus*) und Start-Dialog mit Vorschau.
- **App-Symbol, Changelog, Feedback & Feinschliff:** Neues umschaltbares **Expressiv**-App-Symbol mit dynamischen Android-Theme-Farben, formatierter In-App-Changelog (inkl. Markdown-Darstellung im Update-Dialog), Feedback-Option unter **Karte & App**, zuverlässiger Einhand-Doppeltipp-Zoom, verankerter Pin beim Heranfahren, Warnungs-Erklärungen sowie aktualisierte Anleitung & mobil-optimierte README.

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
