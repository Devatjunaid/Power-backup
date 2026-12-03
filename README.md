# PowerBackup

Android app for planning and running home backup power: inverter and battery, portable power station, home battery
or generator. It sizes a system for your appliances, estimates how long it lasts, logs outages and helps you get
through them. Everything works offline and the data stays on the phone.

Kotlin, Jetpack Compose with Material 3, Room, DataStore, AdMob.

## What's new in 1.2.0

- **Four kinds of backup.** Setup, Home, the calculators, Care and the outage alerts now handle an inverter with
  batteries, a portable power station (Wh), a home battery (usable kWh) or a generator (running and starting watts,
  tank size, fuel type). Sizing recommends a station or home battery size, or a generator with fuel use per hour.
- **Regions.** 20 regions set grid voltage, currency, metric or US units (litres or gallons, °C or °F, mm² or AWG),
  a starter appliance list and sun hours. Appliance presets are filtered by region (sump pump and furnace blower in
  North America, kettle in the UK, air cooler in South Asia and so on).
- **Languages.** English, Spanish, Portuguese, French, Hindi and Indonesian. On Android 13+ the language can be
  changed in More, separately from the phone language.
- **Generator calculator.** Load and surge check, runtime per tank, fuel per hour and fuel cost, using a part-load
  fuel model so small generators at light load are not over-estimated.
- **Running costs** (new tab under Calculate). Monthly cost per appliance, generator vs grid-charged battery vs solar
  for a month of outages, break-even on purchase price, and peak/off-peak tariffs with a battery reserve for
  load shifting.
- **Solar.** City sun-hour presets per region, system price and payback years, notes for each kind of system.
- **Medical device backup.** CPAP, BiPAP, oxygen concentrator, insulin fridge and more, with editable watts, a
  safety margin, how long the current system covers them and what size is needed. Includes a "test before you rely
  on it" checklist and a disclaimer.
- **Outage checklist.** Before, during and after, adjusted to the system you have (generator safety only for
  generators, medical items only when medical devices are in your loads). The live outage notification has a
  Checklist button.
- **Design clean-up.** Removed the forced animated splash (now the system splash), the "Leaving already?" exit
  dialog with a rating prompt, check-mark and bullet characters in labels, all-caps headings, stacked tip banners at
  the end of screens and tool tiles that duplicated the tabs. "Load-shedding" is now "planned outages" so the wording
  works outside South Asia. Dates, times and numbers follow the phone's locale.

## Screens

| Screen | What it does |
|--------|--------------|
| Setup | Region and units, kind of backup system and its ratings |
| Home | Backup or fuel left, load against rated output, one-tap outage logging, month stats, next planned outage, tools |
| Calculate: Loads | Appliances with regional presets, quantity, hours, start-up surge, "runs on backup" switch |
| Calculate: Size | Inverter and battery bank (wiring, cable, fuse), power station or home battery size, or generator size |
| Calculate: Runtime | Runtime for each kind of system, runtime by load, recharge time, fuel per hour |
| Calculate: Costs | Bill per appliance, cost of backup power, break-even, peak/off-peak shifting |
| Solar | Sun hours by city, three goals, panels, kWp, roof area, controller, savings and payback |
| Outage log | Live timer with backup countdown, planned or unplanned, notes, filters, past entries |
| Insights | 7-day, month and 90-day stats, daily chart, hour-of-day heatmap, coverage, PDF and CSV reports |
| Planned outages | Weekly cuts (including past midnight), coverage per cut, reminders |
| Stretch my backup | Target time, battery or fuel level, time gained per appliance, Auto-plan |
| Medical device backup | Devices, margin, coverage, size needed, tips |
| Outage checklist | Before, during and after, saved ticks |
| Battery or generator care | Health estimate and timed test (batteries), maintenance schedule for each system kind |
| Buying guide | Systems compared, lead-acid vs LiFePO4, inverter topics, generator type, transfer switch, checklist |
| More | Region, units, language, theme, alerts, widget, calculation defaults, data, privacy |

A home-screen widget shows grid status and the backup estimate, with a one-tap Power went out / Power is back button.

## Ads (AdMob)

| Format | Where |
|--------|-------|
| Adaptive banner | Bottom of every screen, above the navigation bar |
| Interstitial | When opening a tool from Home or More. Never on tab switches or while logging an outage |
| Native | Free space on Home, Insights, Solar, Planned outages, Care, Guide and More |
| Rewarded | Outage report PDF, CSV export, sizing plan PDF |
| Consent | Google UMP consent form before any ad request |

Interstitial limits are in `AdManager`: `INTERSTITIAL_COOLDOWN_SECONDS = 90` and
`FIRST_INTERSTITIAL_DELAY_SECONDS = 60`.

### Before publishing

1. `res/values/ads.xml` holds the AdMob IDs. Register your phone as a test device before running debug builds.
2. Complete the Play Console Data safety form (AdMob collects device identifiers).
3. Build with Build → Generate Signed App Bundle (version 1.2.0, versionCode 5).
4. Translations were written without a native-speaker review. Have each language checked before a store launch in
   that market, especially the medical and safety text.

## Build

Open the folder in Android Studio, let Gradle sync, then Run. Requires JDK 17+ and Android SDK Platform 37.
AGP 9.4.0, Kotlin 2.3.20, KSP, Gradle 9.6.0; compileSdk and targetSdk 37, minSdk 26.

```
./gradlew assembleDebug
./gradlew bundleRelease
```

## Structure

```
app/src/main/java/com/powerbackup/app/
  ads/        AdManager (consent, interstitial, rewarded), banner, native ads
  data/       Room entities, DAOs and database; DataStore settings
  domain/     PowerCalc (formulas), Costs, Region and units, Presets, Prep checklist, OutageAnalytics, formatting
  export/     PDF and CSV reports and the share sheet
  service/    OutageController (live notification, run-out alarm), reminders, boot receiver
  widget/     Home-screen outage widget
  ui/         Navigation, theme, components, screens/
app/src/main/res/
  values/strings*.xml          English
  values-es, -pt, -fr, -hi, -in  Translations
```
