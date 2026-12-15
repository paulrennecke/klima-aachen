# Klima Aachen

Inoffizielle Android-App und Homescreen-Widget für das offene Klimamessnetz der Stadt Aachen.

> **Hinweis:** Dies ist ein privates Open-Source-Projekt und **kein offizielles Angebot der Stadt Aachen**. Alle Messwerte stammen aus den öffentlich zugänglichen Open-Data-Schnittstellen der Stadt Aachen – vielen Dank an die Stadt Aachen für die Bereitstellung dieser offenen Daten!

## Download & Installation

Die jeweils **neueste Version (Android-APK)** kannst du direkt hier herunterladen:

👉 **[klima-aachen.apk direkt herunterladen (neueste Version)](https://github.com/paulrennecke/klima-aachen/releases/latest/download/klima-aachen.apk)**  
*(Alternativ: [Alle Releases & Changelog ansehen](https://github.com/paulrennecke/klima-aachen/releases/latest))*

1. Die heruntergeladene `klima-aachen.apk` auf dem Android-Smartphone öffnen.
2. Falls Android nachfragt, einmalig „Aus dieser Quelle installieren“ erlauben.
3. Künftige Updates erkennt die App automatisch beim Start (oder über den Update-Button oben rechts in den Einstellungen) und installiert sie direkt aus der App.

## Funktionen

- **Interaktive Live-Karte (OpenStreetMap / osmdroid)**
  - Anzeige aller aktiven Klimastationen im Stadtgebiet Aachen mit vollen Nachkommastellen für **Temperatur**, **Wind**, **Böen**, **Luftfeuchtigkeit** und **Sonneneinstrahlung** – inkl. **Windrichtungs-Pfeilen** im Wind-/Böen-Modus.
  - **Heller und dunkler Kartenstil** passend zum Systemdesign. Eine manuelle Auswahl in den Einstellungen hat Vorrang.
  - **Feste & relative Farbskala** inkl. kompakter Skala-Legende (ein- und ausklappbar über den Ebenen-Button rechts auf der Karte).
  - **Relatives Farbverlauf-Overlay:** Lokal per IDW interpolierte Heatmap der aktuellen Abweichungen vom Aachener Stadtschnitt (angelehnt an den Umweltzwilling Aachen) für alle fünf Metriken.
  - **Standorte & Verbindungen:** Blauer GPS-Punkt (blaue Linien), roter manueller Standard-Pin (rote Linien) und lila nummerierte Einzel-Pins für individuelle Widgets (lila Linien) – alle direkt auf der Karte antipp- und verschiebbar.
  - **Auto-Refresh & Stand-Anzeige** direkt auf der Karte sowie **Einhand-Zoom** wie in Google Maps (Doppeltippen, gedrückt halten und hoch-/runterziehen).
- **Stationsdetails & Verlaufsdiagramme**
  - Alle aktuellen Sensorwerte inkl. **gefühlter Temperatur** (Windchill / Hitzeindex), **Taupunkt**, Stadtschnitt-Vergleich, Windrichtung, 3s-Böen, Luftdruck und Solarstrahlung.
  - Interaktive **24-Stunden-** und **30-Tage-Verläufe** mit **Mehrfach-Stationsvergleich** (Suchfeld, **Ø Stadt Aachen**, Kühlste/Wärmste Schnellwahl) sowie Favoriten-Pin für das Widget.
- **Konfigurierbare Homescreen-Widgets (Jetpack Glance)**
  - Mehrere Widgets unabhängig konfigurierbar (eigener Standort-Pin, Stationsanzahl 1–5, Mittelwert, Trendpfeile, Messwerte, Schriftgröße, Transparenz und Überlauf-Verhalten).
  - Live-Vorschau direkt in den Einstellungen (Tab **Widgets**).
- **Schwellenwert-Warnungen**
  - Optionale Benachrichtigungen bei Hitze, Frost oder starken Windböen (Tab **Warnungen**).
- **In-App-Updater über GitHub Releases**
  - Prüft beim App-Start still im Hintergrund auf neue GitHub Releases (und manuell über den Update-Button in den Einstellungen) und lädt/installiert die neue APK direkt aus der App.

## Datenquellen & Danksagung

- **Klimadaten:** [Offene Daten Aachen](https://offenedaten.aachen.de/) / [Klimamessnetz der Stadt Aachen](https://www.aachen.de/in-aachen-leben/klima-umwelt/klimaanpassung/klimamessnetz/) (WFS-Geodienst über `geoportal.aachen.udp.regioit.de`)
- **Weitere Portale der Stadt Aachen:** [Umweltzwilling Aachen](https://umweltzwilling.aachen.udp.regioit.de/portal/) · [Öffentliches Grafana-Dashboard](https://grafana.aachen.udp.regioit.de/public-dashboards/81d1ec92d3514238a9fe24069b462c96)
- **Kartendaten:** © [OpenStreetMap-Mitwirkende](https://www.openstreetmap.org/copyright) (ODbL)

## Entwicklung & Build

- **Min SDK:** Android 8.0 (API 26) · **Target SDK:** API 34 · **Compile SDK:** API 37
- **Stack:** Kotlin, Jetpack Compose (Material 3 Expressive), Jetpack Glance, WorkManager, osmdroid
- **Package / Application ID:** `de.paulrennecke.klimaaachen`

```bash
# Debug-APK bauen
./gradlew :app:assembleDebug

# Signierte Release-APK bauen (erfordert lokale keystore.properties)
./gradlew :app:assembleRelease
```

Die gebauten APKs liegen anschließend unter `app/build/outputs/apk/debug/` bzw. `app/build/outputs/apk/release/`.

## Lizenz

Dieses Projekt steht unter der **Creative Commons Attribution-NonCommercial 4.0 International (CC BY-NC 4.0)** Lizenz – siehe [LICENSE](LICENSE).

Der Quellcode darf unter Angabe der Quelle (`Paul Rennecke` / Link zu diesem Repository) genutzt, verändert und weitergegeben werden, **sofern keine kommerzielle Nutzung erfolgt**.
