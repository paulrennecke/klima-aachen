# Klima Aachen

Inoffizielle Android-App und Homescreen-Widget für das offene Klimamessnetz der Stadt Aachen – ergänzt um Open-Data-Kartenebenen und Luftqualitätsdaten des LANUK NRW.

> **Hinweis:** Privates Open-Source-Projekt, **kein offizielles Angebot der Stadt Aachen oder des LANUK NRW**. Alle Messwerte stammen aus frei zugänglichen Open-Data-Schnittstellen.

## Download & Installation

👉 **[klima-aachen.apk herunterladen (neueste Version)](https://github.com/paulrennecke/klima-aachen/releases/latest/download/klima-aachen.apk)**  
[Alle Releases & Beta-Versionen](https://github.com/paulrennecke/klima-aachen/releases) · [Changelog](CHANGELOG.md)

1. `klima-aachen.apk` auf dem Android-Smartphone öffnen.
2. Einmalig „Aus dieser Quelle installieren“ erlauben.
3. Künftige Updates prüft die App automatisch beim Start (Beta-Versionen optional unter **Einstellungen → Karte & App** aktivierbar).

## Screenshots

### Homescreen-Widget

<p align="center">
  <img src="docs/screenshots/widget_homescreen.jpg" alt="Klima Aachen Homescreen-Widget" width="420" />
</p>

### App-Ansichten

| Karte (Relativ & Verlauf) | Mein Aachen |
| :---: | :---: |
| <img src="docs/screenshots/map_live.jpg" alt="Interaktive Live-Karte über Aachen mit relativer Skala, Farbverlauf-Overlay und NRW Live" width="240" /> | <img src="docs/screenshots/overview_mein_aachen.jpg" alt="Mein Aachen Live-Überblick mit 5 Messwerten, Spannweite, Favoriten und Stadtbezirken" width="240" /> |

| Karten & Ebenen | Stationsdetails (inkl. NRW) |
| :---: | :---: |
| <img src="docs/screenshots/map_layers.jpg" alt="Schnellmenü für 6 Hintergrundkarten, Hell/Dunkel-Stil und Open-Data-Ebenen" width="240" /> | <img src="docs/screenshots/station_details_nrw.jpg" alt="Stationsdetails mit Klimawerten, LANUK NRW, Pin-Button und Verlauf" width="240" /> |

| Verlauf & Vergleich | Warnungen |
| :---: | :---: |
| <img src="docs/screenshots/station_chart.jpg" alt="Interaktiver 24h- und 30-Tage-Verlauf mit Mehrfach-Stationsvergleich" width="240" /> | <img src="docs/screenshots/settings_alerts.jpg" alt="Schwellenwert-Warnungen für Hitze, Frost und Windböen" width="240" /> |

## Funktionen

### Live-Karte & Open-Data-Ebenen
- **5 Messwerte live:** Temperatur, Wind, Böen (inkl. Windrichtungspfeilen), Luftfeuchtigkeit und Sonneneinstrahlung für alle Klimastationen in Aachen.
- **6 Hintergrundkarten direkt im Header:** OpenStreetMap, **Stadtplan Aachen**, TopPlusOpen (Grau & Farbe), Basemap.de Farbe und Luftbild NRW (DOP) – jeweils mit Kartenstil **Auto / Hell / Dunkel** und einstellbarer Marker-Schriftfarbe.
- **Zuschaltbare Ebenen:** **Baumkataster Aachen**, **Stadtbezirke Aachen** (mit Live-Schnitt), **NRW Live** (Burtscheid & Wilhelmstraße) und **NO₂ Passiv** (Adalbertsteinweg & Haaren mit Monatsstand).
- **Farbskala & Heatmap:** Feste oder relative Farbskala sowie interpoliertes Farbverlauf-Overlay.
- **Komfort:** Einhand-Zoom wie in Google Maps (Doppeltippen, halten & ziehen), GPS-Punkt sowie globaler & Widget-eigener Standort-Pin.

### „Mein Aachen“ & Stationsdetails
- **Live-Cockpit (*Bei dir*):** Zeigt direkt am Kartenrand deinen lokalen Wert (nächste Station oder Mittelwert aus 1–5 Stationen), Luftqualität bzw. Regen und öffnet das **„Mein Aachen“**-Dashboard.
- **Dashboard:** Schneller Wechsel zwischen allen 5 Messwerten, Stadtschnitt-Abweichung, Spannweite (Kühlste/Wärmste etc.), angepinnte Favoriten, Stadtbezirks-Ranking sowie Luftqualität & Niederschlag (LANUK NRW).
- **Stationsliste & Details:** Getrennte Tabs für **Klimanetz** und **Luft NRW**, Suche, Extremwert-Karten, gefühlte Temperatur, Taupunkt, interaktive **24h- / 30-Tage-Verläufe** mit **Mehrfach-Vergleich** (inkl. Ø Stadt Aachen & Live-NRW-Stationen) sowie Langzeitdaten seit 2010 bei LANUK-Stationen.

### Homescreen-Widgets & Warnungen
- **Kompakt bis ausführlich (`2×1` bis `4×4`):** Skaliert von der kompakten 1-Station-Kachel bis zur mehrspaltigen Übersicht mit optionalem Mittelwert-Hub.
- **Flexibel pro Widget:** Mehrere Widgets unabhängig konfigurierbar (GPS oder eigener Pin, 1–5 Stationen, gepinnte Stationen inkl. Live-NRW direkt in den Einstellungen verwaltbar, Messwerte, Trendpfeile, Schriftgröße, Transparenz, Update-Intervall inkl. **Aus**).
- **Warnungen & Extras:** Optionale Schwellenwert-Warnungen (Hitze, Frost, Windböen), wechselbares App-Symbol (*Klassisch* / *Expressiv* mit Systemfarben), In-App-Changelog, automatischer Updater und Feedback-Option.

<details>
<summary><strong>Datenquellen & Danksagung</strong></summary>

- **Klimadaten:** [Offene Daten Aachen](https://offenedaten.aachen.de/) / [Klimamessnetz der Stadt Aachen](https://www.aachen.de/in-aachen-leben/klima-umwelt/klimaanpassung/klimamessnetz/) (WFS-Geodienst über `geoportal.aachen.udp.regioit.de`)
- **Open-Data-Layer Aachen:** Stadtplan Aachen, Baumkataster Aachen & Stadtbezirke Aachen ([Offene Daten Aachen](https://offenedaten.aachen.de/), `dl-de/by-2-0`)
- **Luftqualität & Niederschlag:** [LANUK NRW – LuftQualität.NRW](https://luftqualitaet.nrw.de/) (Online-Stationen *Aachen-Burtscheid*, *Aachen Wilhelmstraße* & Passivsammler *Adalbertsteinweg*, *Haaren*)
- **Weitere Portale:** [Umweltzwilling Aachen](https://umweltzwilling.aachen.udp.regioit.de/portal/) · [Grafana-Dashboard](https://grafana.aachen.udp.regioit.de/public-dashboards/81d1ec92d3514238a9fe24069b462c96)
- **Hintergrundkarten:**
  - © [OpenStreetMap-Mitwirkende](https://www.openstreetmap.org/copyright) (ODbL)
  - TopPlusOpen & Basemap.de: © BKG, [Datenquellen](https://sgx.geodatenzentrum.de/web_public/gdz/datenquellen/Datenquellen_TopPlusOpen.html) (`dl-de/by-2-0`)
  - Luftbild NRW (DOP): © Land NRW / Geobasis NRW (`dl-de/zero-2-0`)

</details>

<details>
<summary><strong>Entwicklung & Build</strong></summary>

- **Android:** Min SDK 26 (Android 8.0) · Target SDK 34 · Compile SDK 37
- **Stack:** Kotlin, Jetpack Compose (Material 3 Expressive), Jetpack Glance 1.2, WorkManager 2.12, osmdroid
- **Application ID:** `de.paulrennecke.klimaaachen`

```bash
# Debug-APK bauen
./gradlew :app:assembleDebug

# Signierte Release-APK bauen (erfordert lokale keystore.properties)
./gradlew :app:assembleRelease
```

APKs landen unter `app/build/outputs/apk/debug/` bzw. `release/`. Releases (inkl. Beta-Tags wie `v1.2.0-beta.3`) werden automatisch über GitHub Actions gebaut und veröffentlicht.

</details>

## Lizenz

**Creative Commons Attribution-NonCommercial 4.0 International (CC BY-NC 4.0)** – siehe [LICENSE](LICENSE).

Der Quellcode darf unter Angabe der Quelle (`Paul Rennecke` / Link zu diesem Repository) genutzt, verändert und weitergegeben werden, **sofern keine kommerzielle Nutzung erfolgt**.
