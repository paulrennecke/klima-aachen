# Google Play Store – Veröffentlichungs-Leitfaden (Klima Aachen)

Dieser Leitfaden enthält alle fertigen Texte, Asset-Pfade und Formular-Antworten für deinen Entwurf in der **Google Play Console**.

---

## 1. Voraussetzungen einmalig aktivieren

### A) GitHub Pages für die Datenschutzerklärung einschalten
Die Datenschutzerklärung liegt bereits unter [`docs/privacy.html`](../privacy.html). Damit sie unter der offiziellen URL erreichbar ist:
1. Auf GitHub im Repo `paulrennecke/klima-aachen` → **Settings → Pages**.
2. **Source:** *Deploy from a branch* → Branch **`main`**, Ordner **`/docs`** → **Save**.
3. Nach ca. 1 Minute prüfen, ob `https://paulrennecke.github.io/klima-aachen/privacy.html` erreichbar ist.

---

## 2. Build-Artefakt zum Hochladen (`.aab`)

- **Datei:** `app/build/outputs/bundle/playRelease/klima-aachen-play.aab` (lokal über `./gradlew :app:bundlePlayRelease` gebaut – und künftig auch bei jedem GitHub-Release automatisch mitgebaut).
- **Besonderheit der `play`-Variante:**
  - Kein `REQUEST_INSTALL_PACKAGES` und kein `FileProvider` für APK-Installationen.
  - Kein GitHub-Selbst-Updater (Updates laufen ausschließlich über den Google Play Store).
  - `targetSdk = 36`, `minSdk = 26`, `applicationId = de.paulrennecke.klimaaachen`.
  - Play App Signing: Beim ersten Upload in der Play Console **Play App Signing** aktivieren (Google verwaltet den App-Signaturschlüssel, dein lokaler Keystore ist der Upload-Key).

---

## 3. Store-Eintrag (Deutsch – `de-DE`)

- **App-Name (max. 30 Zeichen):**
  ```
  Klima Aachen
  ```
- **Kurzbeschreibung (max. 80 Zeichen):**
  ```
  Live-Klimakarte, 30-Tage-Zeitstrahl, Luftqualität & Widget für Aachen
  ```
- **Vollständige Beschreibung (max. 4.000 Zeichen):**
  ```
  Klima Aachen zeigt dir das lokale Mikroklima in Aachen live auf einer interaktiven Karte und direkt auf deinem Homescreen – kompakt, werbefrei und ohne Konto.

  Hinweis: Klima Aachen ist ein privates, inoffizielles Open-Source-Projekt und kein offizielles Angebot der Stadt Aachen, des LANUK NRW oder des Deutschen Wetterdienstes (DWD). Alle Messwerte stammen aus frei zugänglichen Open-Data-Schnittstellen.

  LIVE-KARTE & ZEITSTRAHL
  • Bis zu 10 Messwerte: Temperatur, Wind, Böen (inkl. Windrichtungspfeilen), Luftfeuchtigkeit, Sonneneinstrahlung und Luftdruck (Klimamessnetz Aachen) sowie je nach aktiven Quellen PM10, PM2.5, NO₂ und Niederschlag.
  • Historischer Zeitstrahl (24 h / 30 Tage): Spule Karte, Farbverlauf, Stadtschnitt und „Bei dir“-Schnellansicht über die letzten 24 Stunden oder 30 Tage zurück.
  • 6 Hintergrundkarten mit Vorschau: OpenStreetMap, Amtlicher Stadtplan Aachen, TopPlusOpen (Grau & Farbe), Basemap.de und Luftbild NRW (DOP) – jeweils im Modus Auto, Hell oder Dunkel.
  • Open-Data-Ebenen: Baumkataster Aachen und Stadtbezirke Aachen mit Live-Durchschnitten.
  • Relative Farbskala & Farbverlauf-Overlay machen Temperaturunterschiede zwischen Innenstadt und Umland sofort sichtbar.

  DATENQUELLEN
  • Standardmäßig aktiv: Klimamessnetz der Stadt Aachen, LANUK NRW (Luftqualität & Niederschlag inkl. Online-Stationen und NO₂-Passivsammlern) sowie DWD (Station Aachen-Orsbach, amtliche Wetterwarnungen, Pollenflug & UV-Index).
  • Optional in den Einstellungen zuschaltbar: RWTH Aachen (Physikzentrum & Klimageo), Flugplatz Aachen-Merzbrück (EDKA) und Sensor.Community – jeweils mit transparentem Hinweis zu Datenumfang und Kalibrierung.

  „MEIN AACHEN“ & STATIONSDETAILS
  • Live-Cockpit („Bei dir“) am Kartenrand mit lokalem Messwert und Luftqualität.
  • Dashboard mit Stadtschnitt-Abweichung, Spannweite (Kühlste/Wärmste), angepinnten Favoriten, Stadtbezirks-Ranking, DWD-Warnungen sowie Luftqualität & Niederschlag.
  • Interaktive 24h- und 30-Tage-Verläufe mit Mehrfach-Stationsvergleich (inkl. Ø Stadt Aachen), gefühlter Temperatur, Taupunkt, ausklappbaren Erklärtexten, direktem Link zu den Originaldaten und Ausblend-Funktion für einzelne Stationen oder Messwerte.

  HOMESCREEN-WIDGETS & WARNUNGEN
  • Anpassbare Widgets von 2×1 bis 4×4 mit Live-Vorschau, optionalem Mittelwert-Hub, gepinnten Stationen sowie GPS- oder manuellem Standort-Pin.
  • Optionale lokale Benachrichtigungen bei Hitze, Frost, Windböen, amtlichen DWD-Wetterwarnungen, Starkregen, schlechter Luftqualität, Schwüle oder starker Sonne.

  DATENSCHUTZ
  • Kein Nutzerkonto, keine Werbung, kein Tracking.
  • Standortdaten (Vordergrund & optional Hintergrund für Widget und Warnungen) werden ausschließlich lokal auf deinem Gerät verarbeitet und niemals an Server oder Dritte übertragen.
  ```
- **Kategorie:** `Wetter`
- **Tags:** Wetter, Klima, Open Data, Widget, Luftqualität
- **Kontakt-E-Mail:** `paul.rennecke@gmail.com`
- **Website:** `https://github.com/paulrennecke/klima-aachen`

### Grafik-Assets (alle fertig im Ordner `docs/play-store/`)
- **App-Symbol (512×512 PNG):** `docs/play-store/icon_512.png`
- **Funktionsgrafik (1024×500 PNG):** `docs/play-store/feature_graphic_1024x500.png`
- **Smartphone-Screenshots (Play-konformes 2:1-Format, `docs/play-store/screenshots/`):**
  1. `01_map_live.png`
  2. `02_overview_mein_aachen.png`
  3. `03_map_layers.png`
  4. `04_station_details_nrw.png`
  5. `05_station_chart.png`
  6. `06_settings_alerts.png`
  7. `07_widget_homescreen.png`

---

## 4. App-Inhalte (Play Console → „App-Inhalte“)

### 4.1 Datenschutzerklärung
- **URL:** `https://paulrennecke.github.io/klima-aachen/privacy.html`

### 4.2 App-Zugriff
- **Alle Funktionen sind ohne besondere Zugriffsbeschränkungen verfügbar** (kein Login erforderlich).

### 4.3 Werbung
- **Nein**, meine App enthält keine Werbung.

### 4.4 Inhaltsbewertung (IARC / USK)
- Kategorie: **Dienstprogramme / Wetter / Informationen**
- Alle Fragen zu Gewalt, Sexualität, Sprache, Drogen, Glücksspiel, nutzergenerierten Inhalten, In-App-Käufen und Standort-Weitergabe an andere Nutzer mit **Nein** beantworten → ergibt USK 0 / PEGI 3 / Everyone.

### 4.5 Zielgruppe und Inhalte
- **Zielgruppe:** ab 13 / 16 / 18 Jahren (nicht speziell für Kinder gestaltet, um COPPA/Familien-Richtlinien-Aufwand zu vermeiden).

### 4.6 Behörden-Apps (WICHTIG!)
- Frage *„Ist deine App eine Behörden-App?“*: **Nein**.
- Die App enthält bereits in der Beschreibung, im Info-Dialog und in der Datenschutzerklärung den deutlichen Hinweis, dass es sich um ein privates, inoffizielles Open-Source-Projekt ohne Verbindung zu Stadt Aachen, LANUK NRW oder DWD handelt.

### 4.7 Datensicherheit (Data Safety)
- **Erhebt oder teilt deine App die erforderlichen Nutzerdatentypen?** → **Nein** (Begründung: Standortdaten verlassen das Gerät niemals – Google Play definiert „Erheben/Collect“ als Übertragung vom Gerät weg. Auch IP-Adressen bei reinen Open-Data-HTTP-Abrufen ohne Nutzerbindung müssen laut Play-Dokumentation nicht als Datenerhebung deklariert werden, solange keine eigenen Server Daten protokollieren/verknüpfen).
- **Wird der gesamte Datenverkehr verschlüsselt übertragen?** → **Ja** (HTTPS).
- **Keine Kontoerstellung / keine Datenweitergabe.**

### 4.8 Vertrauliche Berechtigungen → Standortzugriff im Hintergrund (`ACCESS_BACKGROUND_LOCATION`)
Google Play fragt nach einer Begründung und einem kurzen Demo-Video (~20–30 Sek., z. B. Bildschirmaufnahme vom Smartphone, auf YouTube als *Nicht gelistet* hochgeladen):

- **Zweck der App (Kopiervorlage – EN/DE):**
  ```
  Klima Aachen displays hyper-local live weather and microclimate measurements across ~100 open-data weather stations in Aachen, Germany, via an interactive map, customizable homescreen widgets, and local weather threshold alerts.
  ```
- **Warum ist Standortzugriff im Hintergrund erforderlich? (Kopiervorlage):**
  ```
  Users can place a homescreen widget and enable local weather threshold alerts (e.g., heat, frost, strong gusts) that automatically track the nearest weather stations to their current location while moving around the city. Background location (ACCESS_BACKGROUND_LOCATION) is used strictly on-device by WorkManager periodic updates to compute the distance to local stations and refresh the homescreen widget and local alerts even when the app is closed or not in use. Location coordinates are never transmitted off the device. Users can also opt out and use a manual map pin instead.
  ```
- **Was im kurzen Demo-Video (20–30 Sek.) gezeigt werden muss:**
  1. App öffnen → Vordergrund-Standort erlauben → der neue **In-App-Hinweis „Standortzugriff im Hintergrund“** erscheint (Prominent Disclosure deutlich lesbar!).
  2. Auf **„Weiter“** tippen → Android-Berechtigungsdialog → **„Immer zulassen“** wählen.
  3. Kurz das Homescreen-Widget (oder *Einstellungen → Widgets* / *Warnungen*) zeigen, wie es automatisch die nächstgelegenen GPS-Stationen anzeigt.

---

## 5. Geschlossener Test (12 Tester / 14 Tage)
1. In der Play Console unter **Testen → Geschlossener Test** einen Track erstellen (z. B. *Closed Beta*).
2. `klima-aachen-play.aab` als Release **1.3.1 (13)** hochladen und Release-Notes aus `CHANGELOG.md` einfügen.
3. Länder/Regionen auswählen (z. B. Deutschland oder alle Länder).
4. E-Mail-Liste mit mind. **12 Testern** (besser 14–15 als Puffer) hinterlegen und den Opt-in-Link teilen.
5. Sobald Google den geschlossenen Test freigibt und **mind. 12 Tester 14 Tage durchgehend angemeldet** waren, wird unter **Dashboard** der Button **Produktionszugriff beantragen** freigeschaltet.
