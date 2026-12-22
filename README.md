# Klima Aachen

Inoffizielle Android-App und Homescreen-Widget im **Material 3 Expressive**-Design für das offene Klimamessnetz der Stadt Aachen.

> **Hinweis:** Dies ist ein privates Open-Source-Projekt und **kein offizielles Angebot der Stadt Aachen**. Alle Messwerte stammen aus den öffentlich zugänglichen Open-Data-Schnittstellen der Stadt Aachen – vielen Dank an die Stadt Aachen für die Bereitstellung dieser offenen Daten!

## Download & Installation

Die jeweils **neueste Version (Android-APK)** kannst du direkt hier herunterladen:

👉 **[klima-aachen.apk direkt herunterladen (neueste Version)](https://github.com/paulrennecke/klima-aachen/releases/latest/download/klima-aachen.apk)**  
*(Alternativ: [Alle Releases & Beta-Versionen ansehen](https://github.com/paulrennecke/klima-aachen/releases) · [Changelog](CHANGELOG.md))*

1. Die heruntergeladene `klima-aachen.apk` auf dem Android-Smartphone öffnen.
2. Falls Android nachfragt, einmalig „Aus dieser Quelle installieren“ erlauben.
3. Künftige Updates erkennt die App automatisch beim Start (oder manuell in den Einstellungen unter **Karte & App**) – auf Wunsch lassen sich dort auch **Beta-Versionen** aktivieren.

## Screenshots

### Homescreen-Widget

<p align="center">
  <img src="docs/screenshots/widget_homescreen.png" alt="Klima Aachen Homescreen-Widget" width="460" />
</p>

### App-Ansichten

| Live-Karte & Heatmap | Stationsdetails & Vergleich | Widget-Konfiguration | Kartenstile & App |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/map.png" alt="Interaktive Live-Karte mit relativem Farbverlauf-Overlay" width="210" /> | <img src="docs/screenshots/station_details.png" alt="Stationsdetails mit 24h-Verlauf und Mehrfach-Stationsvergleich" width="210" /> | <img src="docs/screenshots/settings_widgets.png" alt="Widget-Einstellungen mit Live-Vorschau" width="210" /> | <img src="docs/screenshots/settings_map_app.png" alt="Kartenstile, Hintergrundkarten und App-Einstellungen" width="210" /> |

## Funktionen

- **Interaktive Live-Karte (Material 3 Expressive)**
  - Anzeige aller aktiven Klimastationen im Stadtgebiet Aachen mit vollen Nachkommastellen für **Temperatur**, **Wind**, **Böen**, **Luftfeuchtigkeit** und **Sonneneinstrahlung** – inkl. **Windrichtungs-Pfeilen** im Wind-/Böen-Modus.
  - **5 Hintergrundkarten wählbar:** OpenStreetMap sowie alle offiziellen Karten des Aachener Klimanetz-Portals (**TopPlusOpen Graustufen**, **TopPlusOpen Farbe**, **Basemap.de Farbe**, **Luftbild NRW DOP**) inkl. Offline-Vorschau von Aachen in den Einstellungen.
  - **Kartenstil & Kontrast:** Kartenstil wahlweise auf **Auto**, **Hell** oder **Dunkel** (farbtonerhaltender Dark-Mode inkl. abgedunkelter Stationen) sowie konfigurierbare Schriftfarbe (**Auto**, **Hell**, **Dunkel**) auf den Stations-Markern.
  - **Feste & relative Farbskala + Heatmap-Overlay:** Kompakte Skala-Legende im Ebenen-Menü sowie lokal per IDW interpoliertes **relatives Farbverlauf-Overlay** (angelehnt an den Umweltzwilling Aachen) für alle fünf Metriken.
  - **Standorte & Verbindungen:** Blauer GPS-Punkt, manueller Standard-Pin (über die Einstellungen platzierbar) und lila nummerierte Einzel-Pins für individuelle Widgets – plus **Einhand-Zoom** wie in Google Maps (Doppeltippen, gedrückt halten und ziehen) und automatische Aktualisierung.
- **Stationsliste, Details & Mehrfach-Vergleich**
  - Übersichtliche Stationsliste mit Suche, Extremwert-Karten (**Kühlste**, **Wärmste**, **Windigste**) und Sortier-Chips.
  - Alle aktuellen Sensorwerte inkl. **gefühlter Temperatur** (Windchill / Hitzeindex), **Taupunkt**, Stadtschnitt-Abweichung, Windrichtung, 3s-Böen, Luftdruck und Solarstrahlung.
  - Interaktive **24-Stunden-** und **30-Tage-Verläufe** mit **Mehrfach-Stationsvergleich** (**Ø Stadt Aachen**, Kühlste/Wärmste Schnellwahl, Suchfeld) sowie Favoriten-Pin für das Widget.
- **Konfigurierbare Homescreen-Widgets (Jetpack Glance)**
  - Modernes **Material 3 Expressive**-Design mit zentralem Mittelwert-Hub und farbcodierten Stationskarten.
  - Mehrere Widgets unabhängig konfigurierbar (eigener Standort-Pin oder GPS, Stationsanzahl 1–5, Mittelwert, Trendpfeile, Messwerte, Schriftgröße, Transparenz, Überlauf-Verhalten sowie Hintergrund-Intervall inkl. **Aus** zum Akkusparen).
  - **Live-Vorschau** (`4×2`, `4×3`, `4×4`) und direktes Hinzufügen zum Startbildschirm im Tab **Widgets**.
- **Schwellenwert-Warnungen**
  - Optionale Benachrichtigungen bei Hitze, Frost oder starken Windböen mit klarer Bezugs-Erklärung im Tab **Warnungen**.
- **App-Design, Changelog, Updates & Feedback**
  - **Wechselbares App-Symbol:** Wahl zwischen klassischem Symbol und **Expressiv**-Symbol (passt sich ab Android 12 automatisch an die dynamischen Systemfarben an).
  - **In-App-Updater & Changelog:** Automatische Hintergrund-Prüfung auf neue GitHub Releases (optional inkl. Beta-Versionen), direkte APK-Installation, vollständiger In-App-Changelog ([CHANGELOG.md](CHANGELOG.md)) sowie eine direkte Feedback-Option im Tab **Karte & App**.

## Datenquellen & Danksagung

- **Klimadaten:** [Offene Daten Aachen](https://offenedaten.aachen.de/) / [Klimamessnetz der Stadt Aachen](https://www.aachen.de/in-aachen-leben/klima-umwelt/klimaanpassung/klimamessnetz/) (WFS-Geodienst über `geoportal.aachen.udp.regioit.de`)
- **Weitere Portale der Stadt Aachen:** [Umweltzwilling Aachen](https://umweltzwilling.aachen.udp.regioit.de/portal/) · [Öffentliches Grafana-Dashboard](https://grafana.aachen.udp.regioit.de/public-dashboards/81d1ec92d3514238a9fe24069b462c96)
- **Hintergrundkarten:**
  - © [OpenStreetMap-Mitwirkende](https://www.openstreetmap.org/copyright) (ODbL)
  - TopPlusOpen & Basemap.de: © Bundesamt für Kartographie und Geodäsie (BKG), [Datenquellen](https://sgx.geodatenzentrum.de/web_public/gdz/datenquellen/Datenquellen_TopPlusOpen.html) (`dl-de/by-2-0`)
  - Luftbild NRW (DOP): © Land NRW / Geobasis NRW (`dl-de/zero-2-0`)

## Entwicklung & Build

- **Min SDK:** Android 8.0 (API 26) · **Target SDK:** API 34 · **Compile SDK:** API 37
- **Stack:** Kotlin, Jetpack Compose (Material 3 Expressive), Jetpack Glance 1.2, WorkManager 2.12, osmdroid
- **Package / Application ID:** `de.paulrennecke.klimaaachen`

```bash
# Debug-APK bauen
./gradlew :app:assembleDebug

# Signierte Release-APK bauen (erfordert lokale keystore.properties)
./gradlew :app:assembleRelease
```

Die gebauten APKs liegen anschließend unter `app/build/outputs/apk/debug/` bzw. `app/build/outputs/apk/release/`. Releases (inkl. Beta-Tags wie `v1.2.0-beta.1`) werden automatisch über GitHub Actions gebaut und veröffentlicht.

## Lizenz

Dieses Projekt steht unter der **Creative Commons Attribution-NonCommercial 4.0 International (CC BY-NC 4.0)** Lizenz – siehe [LICENSE](LICENSE).

Der Quellcode darf unter Angabe der Quelle (`Paul Rennecke` / Link zu diesem Repository) genutzt, verändert und weitergegeben werden, **sofern keine kommerzielle Nutzung erfolgt**.
