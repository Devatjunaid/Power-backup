# PowerBackup — Inverter/UPS, Solar Size Calculator & Power-Outage Log

Native Android app (Kotlin + Jetpack Compose, Material 3, Room, DataStore, AdMob).

## What's new in 1.1.0

- **Material 3 redesign**: light and dark themes (follow system, or pick one in More → Appearance), optional
  Material You wallpaper colours on Android 12+, collapsing large top app bars, M3 segmented buttons, filter chips,
  list items, cards and motion between screens.
- **Live outage notification**: while an outage is logged, an ongoing notification shows a running timer and when the
  backup should last until, with a **Power is back** button. A heads-up alert fires 10, 15 or 30 minutes (configurable)
  before the battery is estimated to run out.
- **Home-screen widget**: grid status, estimated backup and one-tap **Power went out / Power is back**. During an outage
  it shows a live timer. Add it from the launcher or More → Outage alerts → Add home-screen widget.
- **Stretch my backup planner**: pick how long you need power (or "until the current cut ends"), see how many minutes
  switching off each appliance buys, pin must-haves and let **Auto-plan** switch off the heaviest loads first. During an
  outage it starts from the charge already used.
- Fixes: DC cable and fuse sizes no longer cap out for big systems (parallel runs and a warning instead); series/parallel
  wiring is shown for large banks; the hour-of-day heatmap counts every clock hour an outage touches; reminders use the
  realistic (Peukert) runtime; reminders survive app updates and time/time-zone changes; CSV export is safe from
  spreadsheet formula injection; a running outage with no loads on backup no longer shows "Ran out".

<p>
<img src="docs/screenshots/light_01_home.png" width="200"> <img src="docs/screenshots/dark_01_home.png" width="200">
<img src="docs/screenshots/light_08_planner.png" width="200"> <img src="docs/screenshots/dark_05_outages.png" width="200">
</p>

## Screens (13 + splash + exit popup)

| # | Screen | What it does |
|---|--------|--------------|
| – | Animated splash | Sun rises over a solar panel, energy flows through a bolt into a charging battery, wordmark settles in |
| 1 | Setup (onboarding / My system) | Inverter VA, waveform, battery type, Ah, voltage, count, age, charger current |
| 2 | Home | Backup estimate (or backup left during an outage), inverter load meter, one-tap outage logging, month stats, next cut, tools |
| 3 | Load builder | Appliances with presets (24), quantity, hours, start-up surge, "runs on backup" switch |
| 4 | Inverter / UPS sizing | VA, battery bank and wiring, system voltage, DC current, cable mm² (parallel runs when needed), DC fuse, formula steps |
| 5 | Backup time | Load slider, ideal vs Peukert-adjusted runtime, runtime-by-load chart, recharge time |
| 6 | Solar size | Peak-sun hours, three goals, panel count, kWp, roof area, MPPT, system voltage, savings |
| 7 | Outage log | Live timer with backup countdown, scheduled/unscheduled, notes, filters, manual entry |
| 8 | Insights | 7-day / month / 90-day stats, daily chart, hour-of-day heatmap, backup coverage, battery advice |
| 9 | Schedule | Weekly load-shedding slots (including past midnight), coverage check per slot, reminders before each cut |
| 10 | Stretch my backup | Target runtime, battery charge, per-appliance minutes gained, pin and Auto-plan, save as backup loads |
| 11 | Battery health | Health estimate (age + logged cycles, or a timed backup test), maintenance checklist |
| 12 | Buying guide | Tubular vs LiFePO4, inverter vs UPS, pure vs modified sine, buying checklist |
| 13 | More / Settings | Theme, wallpaper colours, outage alerts, widget, reminders, calculation defaults, CSV export, consent, privacy |

## Ads (AdMob)

| Format | Where |
|--------|-------|
| Adaptive banner | Bottom of every screen, above the navigation bar |
| Interstitial | When opening a feature (tool tiles, links). Never on tab or calculator-tab switches, never while logging an outage |
| Native | Free space on Home, Insights, Solar, Schedule, Battery, Guide and More. Not next to the outage button, not in onboarding or the exit dialog |
| Rewarded | Outage report PDF, outage CSV export (Insights and Settings), inverter & battery plan PDF |
| Consent | Google UMP consent form (GDPR / US states) before any ad request |

Interstitial limits live in `AdManager`: `INTERSTITIAL_COOLDOWN_SECONDS = 90` between two interstitials and
`FIRST_INTERSTITIAL_DELAY_SECONDS = 60` after the app starts. All ad code is in `app/src/main/java/com/powerbackup/app/ads/`.

### Before publishing

1. `res/values/ads.xml` holds the live AdMob IDs. Register your phone as a test device in AdMob before running debug builds.
2. In Play Console, complete the Data safety form (AdMob collects device identifiers).
3. Build with **Build → Generate Signed App Bundle** (version 1.1.0, versionCode 4).

## Build

Open the folder in Android Studio (Quail 2026.1 or newer), let Gradle sync, then Run.
Requirements: JDK 17+ (21 recommended), Android SDK Platform 37 installed. Uses AGP 9.4.0 (built-in Kotlin),
Kotlin 2.3.20, KSP 2.3.6, Gradle 9.6.0. Targets API 36 as Google Play requires.

```
./gradlew assembleDebug        # debug APK
./gradlew bundleRelease        # Play Store AAB (R8 + resource shrinking enabled)
```

Expected size: roughly 8–12 MB universal release APK; Play delivers less per device from the AAB.

## Structure

```
app/src/main/java/com/powerbackup/app/
  ads/        AdManager (consent, interstitial, rewarded), BannerAd, NativeAdCard
  data/       Room entities/DAOs/database, DataStore settings
  domain/     PowerCalc (all formulas), OutageAnalytics, presets, formatting
  export/     PDF and CSV reports + share sheet
  service/    OutageController (start/stop, live notification, run-out alarm), boot receiver, reminders
  widget/     Home-screen outage widget
  ui/         Navigation shell, splash, exit dialog, Material 3 theme, components, screens/
```
