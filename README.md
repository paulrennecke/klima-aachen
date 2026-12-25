# Klima Aachen

Inoffizielle Android-App und Homescreen-Widget für das offene Klimamessnetz der Stadt Aachen – ergänzt um Open-Data-Kartenebenen, Luftqualitäts- und Niederschlagsdaten des LANUK NRW, DWD-Wetterdaten sowie optional zuschaltbare Zusatzquellen.

> **Hinweis:** Privates Open-Source-Projekt, **kein offizielles Angebot der Stadt Aachen, des LANUK NRW oder des DWD**. Alle Messwerte stammen aus frei zugänglichen Open-Data-Schnittstellen.

## Download & Installation

👉 **[klima-aachen.apk herunterladen (neueste Version)](https://github.com/paulrennecke/klima-aachen/releases/latest/download/klima-aachen.apk)**  
[Alle Releases & Beta-Versionen](https://github.com/paulrennecke/klima-aachen/releases) · [Changelog](CHANGELOG.md) · [Datenschutzerklärung](https://paulrennecke.github.io/klima-aachen/privacy.html)

1. `klima-aachen.apk` auf dem Android-Smartphone öffnen.
2. Einmalig „Aus dieser Quelle installieren“ erlauben.
3. Künftige Updates prüft die App automatisch beim Start (inkl. optionaler Beta-Versionen und Installation älterer Versionen unter **Einstellungen → Karte & App**).

## Screenshots

### Homescreen-Widget

<p align="center">
  <img src="docs/screenshots/widget_homescreen.jpg" alt="Klima Aachen Homescreen-Widget" width="420" />
</p>

### App-Ansichten

| Karte (Relativ & Verlauf) | Mein Aachen |
| :---: | :---: |
| <img src="docs/screenshots/map_live.jpg" alt="Interaktive Live-Karte über Aachen mit relativer Farbskala, Farbverlauf-Overlay und NRW-Stationen" width="240" /> | <img src="docs/screenshots/overview_mein_aachen.jpg" alt="Mein Aachen Live-Überblick mit lokalem Wert, Spannweite, Favoriten und Stadtbezirken" width="240" /> |

| Karten & Ebenen | Stationsdetails (inkl. NRW) |
| :---: | :---: |
| <img src="docs/screenshots/map_layers.jpg" alt="Schnellmenü mit visueller Kartenauswahl, Hell/Dunkel-Stil, Bäumen, Bezirken und Stations-Quellen" width="240" /> | <img src="docs/screenshots/station_details_nrw.jpg" alt="Stationsdetails mit Klimawerten, Erklär-Icons, LANUK NRW, Pin-Button und Verlauf" width="240" /> |

| Verlauf & Vergleich | Warnungen |
| :---: | :---: |
| <img src="docs/screenshots/station_chart.jpg" alt="Interaktiver 24h- und 30-Tage-Verlauf mit Mehrfach-Stationsvergleich, Originaldaten-Link und Ausblenden" width="240" /> | <img src="docs/screenshots/settings_alerts.jpg" alt="Schwellenwert-Warnungen für Hitze, Frost, Windböen sowie optionale Zusatz-Warnungen (DWD, Starkregen, Luftqualität, Schwüle, Sonne)" width="240" /> |

## Funktionen

### Live-Karte, Zeitstrahl & Open-Data-Ebenen
- **Bis zu 10 Messwerte live:** Temperatur, Wind, Böen (inkl. Windrichtungspfeilen), Luftfeuchtigkeit, Sonneneinstrahlung und Luftdruck (Klimanetz) – sowie je nach aktiven Quellen zusätzlich **PM10**, **PM2.5**, **NO₂** und **Niederschlag (Regen)**. Die Messwert-Leiste passt sich dynamisch an die gewählten Quellen an.
- **Historischer Zeitstrahl (24h / 30 Tage):** Über das Zeitstrahl-Symbol im Header lassen sich Karte, Farbverlauf, Stadtschnitt und „Bei dir“-Schnellansicht per Schieberegler oder Play/Pause über die letzten 24 Stunden bzw. 30 Tage zurückspulen.
- **6 Hintergrundkarten mit visueller Vorschau:** OpenStreetMap, **Stadtplan Aachen**, TopPlusOpen (Grau & Farbe), Basemap.de Farbe und Luftbild NRW (DOP) – jeweils mit Kartenstil **Auto / Hell / Dunkel**, einstellbarer Marker-Schriftfarbe sowie kompakt zuschaltbaren Ebenen für **Baumkataster Aachen** und **Stadtbezirke Aachen** (mit Live-Schnitt).
- **Flexible Stations-Quellen:** Standardmäßig sind **Klimanetz Aachen**, **LANUK NRW** (Online-Stationen *Burtscheid* & *Wilhelmstraße* sowie NO₂-Passivsammler) und **DWD** (*Aachen-Orsbach*, amtliche Wetterwarnungen, Pollenflug & UV-Index) verfügbar. Optional lassen sich in den Einstellungen (mit Kalibrierungshinweis) auch **RWTH** (*Physikzentrum* & *Klimageo*), **Flugplatz EDKA** und **Sensor.Community** aktivieren.
- **Farbskala & Heatmap:** Standardmäßig mit **relativer Farbskala** und interpoliertem **Farbverlauf-Overlay** (jederzeit im Header auf feste Skala umschaltbar).
- **Komfort:** Einhand-Zoom wie in Google Maps (Doppeltippen, halten & ziehen), dauerhaft sichtbarer GPS-Punkt sowie globaler Standort-Pin im manuellen Modus (beim Verschieben werden automatisch alle berücksichtigten Stationen angezeigt).

### „Mein Aachen“ & Stationsdetails
- **Live-Cockpit (*Bei dir*):** Zeigt direkt am Kartenrand deinen lokalen Wert für den aktuell gewählten Karten-Messwert (nächste Station oder Mittelwert aus 1–5 Stationen) plus Luftqualität und öffnet das **„Mein Aachen“**-Dashboard.
- **Dashboard:** Schneller Wechsel zwischen GPS und manuellem Pin, Direkt-Aktualisierung, Schließen per Wischen, Stadtschnitt-Abweichung, Spannweite (Kühlste/Wärmste etc.), angepinnte Favoriten, Stadtbezirks-Ranking, DWD-Wetterwarnungen/Pollen/UV sowie Luftqualität & Niederschlag (LANUK NRW).
- **Stationsliste & Details:** Einheitliche Stationsliste mit synchroner Quellen-Auswahl, Suche und Sortierung (*Nähe / Kühlste / Wärmste*). Jede Station bietet einheitliche Klimakarten (inkl. gefühlter Temperatur und Taupunkt), ausklappbare Erklärtexte mit Quellen-Links, direkten Link zu den **Originaldaten**, interaktive **24h- / 30-Tage-Verläufe** mit **Mehrfach-Vergleich** (inkl. Ø Stadt Aachen, NRW & DWD), Langzeitdaten seit 2010 bei LANUK-Stationen sowie die Möglichkeit, fehlerhafte Stationen oder einzelne Messwerte überall auszublenden.

### Homescreen-Widgets, Warnungen & Einstellungen
- **Kompakt bis ausführlich (`2×1` bis `4×4`):** Skaliert von der kompakten 1-Station-Kachel bis zur mehrspaltigen Übersicht mit optionalem Mittelwert-Hub.
- **Flexibel pro Widget:** Mehrere Widgets unabhängig konfigurierbar (GPS oder eigener Pin, 1–5 Stationen, gepinnte Stationen direkt in den Einstellungen verwaltbar, Messwerte, Trendpfeile, Schriftgröße, Transparenz, Update-Intervall inkl. **Aus**).
- **Warnungen:** Schwellenwert-Warnungen für **Hitze**, **Frost** und **Windböen** sowie optional **amtliche DWD-Wetterwarnungen**, **Starkregen (24 h)**, **schlechte Luftqualität**, **Schwüle (Taupunkt)** und **starke Sonne**.
- **Kontrolle & Extras:** Kompakte Datenquellen-Verwaltung mit Kalibrierungs-Einordnung, Ignorier-Verwaltung für Stationen & Einzelwerte, Knopf zum Wiederherstellen der Initial-Einstellungen, wechselbares App-Symbol (*Klassisch* / *Expressiv* mit Systemfarben), In-App-Changelog, automatischer Updater und Feedback-Option.

<details>
<summary><strong>Datenquellen & Danksagung</strong></summary>

- **Klimadaten:** [Offene Daten Aachen](https://offenedaten.aachen.de/) / [Klimamessnetz der Stadt Aachen](https://www.aachen.de/in-aachen-leben/klima-umwelt/klimaanpassung/klimamessnetz/) (WFS-Geodienst über `geoportal.aachen.udp.regioit.de`)
- **Open-Data-Layer Aachen:** Stadtplan Aachen, Baumkataster Aachen & Stadtbezirke Aachen ([Offene Daten Aachen](https://offenedaten.aachen.de/), `dl-de/by-2-0`)
- **Luftqualität & Niederschlag:** [LANUK NRW – LuftQualität.NRW](https://luftqualitaet.nrw.de/) (Online-Stationen *Aachen-Burtscheid*, *Aachen Wilhelmstraße* & Passivsammler *Adalbertsteinweg*, *Haaren*)
- **Wetter, Warnungen, Pollen & UV:** [Deutscher Wetterdienst (DWD Open Data)](https://opendata.dwd.de/) (Station *Aachen-Orsbach*, amtliche Wetterwarnungen, Pollenflug & UV-Index)
- **Optionale Zusatzquellen (in den Einstellungen aktivierbar):**
  - **RWTH Aachen:** [Physikzentrum](https://www.rwth-aachen.de/) & [Klimageo](https://www.klima.rwth-aachen.de/)
  - **Flugplatz Aachen-Merzbrück (EDKA):** METAR-Wetterdaten
  - **Sensor.Community:** [sensor.community](https://sensor.community/) (bürgerwissenschaftliche Feinstaub- & Klimasensoren im Raum Aachen)
- **Weitere Portale:** [Umweltzwilling Aachen](https://umweltzwilling.aachen.udp.regioit.de/portal/) · [Grafana-Dashboard](https://grafana.aachen.udp.regioit.de/public-dashboards/81d1ec92d3514238a9fe24069b462c96)
- **Hintergrundkarten:**
  - © [OpenStreetMap-Mitwirkende](https://www.openstreetmap.org/copyright) (ODbL)
  - TopPlusOpen & Basemap.de: © BKG, [Datenquellen](https://sgx.geodatenzentrum.de/web_public/gdz/datenquellen/Datenquellen_TopPlusOpen.html) (`dl-de/by-2-0`)
  - Luftbild NRW (DOP): © Land NRW / Geobasis NRW (`dl-de/zero-2-0`)

</details>

<details>
<summary><strong>Entwicklung & Build</strong></summary>

- **Android:** Min SDK 26 (Android 8.0) · Target SDK 36 · Compile SDK 37.1
- **Build-Flavors:** `github` (mit In-App-Updater & `REQUEST_INSTALL_PACKAGES`) und `play` (Google-Play-Variante ohne Selbst-Updater)
- **Stack:** Kotlin, Jetpack Compose (Material 3 Expressive), Jetpack Glance 1.2, WorkManager 2.12, osmdroid
- **Application ID:** `de.paulrennecke.klimaaachen`

```bash
# Debug-APK bauen (GitHub- oder Play-Variante)
./gradlew :app:assembleGithubDebug
./gradlew :app:assemblePlayDebug

# Signierte GitHub-Release-APK bauen (mit In-App-Updater)
./gradlew :app:assembleGithubRelease

# Signiertes Google-Play-App-Bundle (.aab, ohne In-App-Updater) bauen
./gradlew :app:bundlePlayRelease
```

Artefakte landen unter `app/build/outputs/apk/github/release/klima-aachen.apk` bzw. `app/build/outputs/bundle/playRelease/klima-aachen-play.aab`. Releases (inkl. Beta-Tags wie `v1.3.0-beta.3`) werden automatisch über GitHub Actions gebaut und veröffentlicht.

</details>

## Lizenz

**Creative Commons Attribution-NonCommercial 4.0 International (CC BY-NC 4.0)** – siehe [LICENSE](LICENSE).

Der Quellcode darf unter Angabe der Quelle (`Paul Rennecke` / Link zu diesem Repository) genutzt, verändert und weitergegeben werden, **sofern keine kommerzielle Nutzung erfolgt**.
