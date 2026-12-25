# Changelog

## v1.3.0-beta.3
- **Quellen-Auswahl überall synchron:** Die Stationsliste hat jetzt einen „Alle“-Schalter plus je einen Schalter pro Quelle (Klimanetz, NRW, RWTH, DWD, EDKA, Community) – synchron mit den Karten-Ebenen. „Mein Aachen“, Statistiken und Anzahl berücksichtigen nur die gewählten Quellen. NO₂-Passivsammler gehören wieder zu NRW, „Meteo AC“ wurde entfernt, ausklappbare Liste der verwendeten Quellen (RWTH gebündelt).
- **Stationen & Werte ignorieren:** Fehlerhafte Stationen oder einzelne Messwerte lassen sich überall ausblenden (Karte, Listen, Widgets, Warnungen), mit Quellen-Filter, „Nur ignorierte“ und der Möglichkeit, ganze Quellen aus der App zu entfernen. Direkt erreichbar über einen Knopf am Ende jeder Stationsansicht oder per langem Druck in der Stationsliste. Sensor #12935 (Feinstaub) ist standardmäßig ausgeblendet.
- **Einheitliche Stationsansichten:** Alle Quellen nutzen denselben Kopf, dieselben Karten, Icons und Rahmen; Community-Sensoren zeigen Klimakarten, der NRW-Luftqualitätsverlauf ist wie die anderen Verläufe gestaltet und bietet einen Stationsvergleich.
- **„Mein Aachen“ & Liste:** Umschalter GPS/Pin wie im Widget, Stand als Aktualisieren-Knopf, aufgeräumter Kopf, Wischen nach unten schließt die Ansichten, Trendpfeile in der Liste sauber ausgerichtet.
- **Neue Klima-Warnungen:** Optional für amtliche DWD-Warnungen, Starkregen, Luftqualität, Schwüle und starke Sonneneinstrahlung.
- **App-Updates:** Das Update-Icon springt direkt zu „App-Updates“, Hinweis auf neuere Betas und Installation anderer Versionen (ältere nur nach Deinstallation).
- **Sonstiges:** Icons für Auto/Hell/Dunkel und weitere Einstellungen, GitHub-Symbol, Feinschliff.
## v1.3.0-beta.2
- **Absturz behoben (RWTH Klimageo):** Die Live-Auswertung der Stationen Hörn & Wildenhof nutzt keine ML-Kit-Texterkennung mehr, sondern einen leichtgewichtigen eigenen Ziffernerkenner (offline, ohne externe Abhängigkeit) – die App stürzt dadurch nicht mehr ab und wird kleiner.

## v1.3.0-beta.1
- **RWTH Aachen (Physikzentrum & Klimageo mit Live-OCR):** Integration der Wetterstation am Physikzentrum (Campus Melaten inkl. Niederschlag, Luftdruck NN & 24h-/30T-Verlauf) sowie beider Klimageo-Stationen (**Aachen-Hörn** & **Woffelsbach-Wildenhof / Rursee**) mit lokaler Texterkennung (ML Kit OCR) direkt aus den 10-Minuten-Messgrafiken – als Live-Kartenmarker, in der Liste und fürs Widget anpinnbar.
- **DWD Open Data, Warnungen, Pollen/UV & Regenradar:** Neue DWD-Referenzstation **Aachen-Orsbach (ID 15000)** inkl. Verlauf, Bewölkung & Sichtweite, amtliche **DWD-Wetterwarnungen** für Aachen, **Pollenflug- & UV-Index** in *Mein Aachen* sowie animierbares **Regenradar-Overlay** (RainViewer, 512 px mit weicher Zoom-Skalierung für alle Zoomstufen).
- **Weitere regionale Datenquellen:** Automatisierte Flugplatzwetter-Daten **Flugplatz Aachen-Merzbrück (EDKA)**, bürgerwissenschaftliche Feinstaub- & Klimasensoren von **Sensor.Community** sowie regionale Frühwerte & Tagesbericht von **Meteo Aachen**.
- **10 globale Messwerte & Ausblenden/Ausgrauen:** Erweiterte, horizontal scrollbare Messwert-Auswahl um **PM10**, **PM2.5**, **NO₂**, **Regen** und **Druck** – synchronisiert mit *Mein Aachen* und der Stationsliste. Stationen ohne den gewählten Messwert werden standardmäßig ausgeblendet (unter **Einstellungen → Karte & App** auf *Ausgrauen* umstellbar).
- **Nahtlose Ansichten, kompaktere Ebenen & Quellen-Filter:** *Mein Aachen* und die *Stationsliste* öffnen direkt unterhalb des sichtbaren Karten-Headers; die Stationsliste bietet *Alle* an erster Stelle, Quellen-Filter inkl. Klimanetz-Quellenbanner und dynamisch an den Messwert angepasste Sortier-Filter. Im Schnellmenü sind die 6 Karten als kompaktes 2×3-Raster gruppiert, Ebenen klar in **Anzeige-Ebenen** (inkl. ausblendbarer **Pins**) und **Stationen** (inkl. **Klima AC**) getrennt, und Verbindungslinien zeigen nur noch zu sichtbaren Stationen.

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
