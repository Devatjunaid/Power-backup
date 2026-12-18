# PowerBackup — Inverter/UPS, Solar Size Calculator & Power-Outage Log

Native Android app (Kotlin + Jetpack Compose, Material 3, Room, DataStore, AdMob).

## Screens (16 + splash + exit popup)

| # | Screen | What it does |
|---|--------|--------------|
| – | Animated splash | Sun rises over a solar panel, energy flows through a bolt into a charging battery, wordmark settles in |
| 1 | Setup (onboarding / My system) | Inverter VA, waveform, battery type, Ah, voltage, count, age, charger current |
| 2 | Home | Backup estimate, inverter load meter, one-tap outage logging, month stats, next scheduled cut, tools |
| 3 | Load builder | Appliances with presets (24), quantity, hours, start-up surge, "runs on backup" switch |
| 4 | Inverter / UPS sizing | VA, battery bank (lead-acid or LiFePO4), system voltage, DC current, cable mm², DC fuse, formula steps |
| 5 | Backup time | Load slider, ideal vs Peukert-adjusted runtime, runtime-by-load chart, recharge time |
| 6 | Solar size | Peak-sun hours, three goals, panel count, kWp, roof area, MPPT, system voltage, savings |
| 7 | Outage log | Live timer with backup countdown, scheduled/unscheduled, notes, filters, manual entry |
| 8 | Insights | 7-day / month / 90-day stats, daily chart, hour-of-day heatmap, backup coverage, battery advice |
| 9 | Schedule | Weekly load-shedding slots, coverage check per slot, reminders before each cut |
| 10 | Battery health | Health estimate (age + logged cycles, or a timed backup test), maintenance checklist |
| 11 | Buying guide | Tubular vs LiFePO4, inverter vs UPS, pure vs modified sine, buying checklist |
| 12 | More / Settings | Appearance (system/light/dark), notifications, calculation defaults, backup & restore, CSV export, clear log, consent, rate, privacy |
| 13 | What can I run? | Tick appliances, set the hours you need, see runtime live (uses remaining energy during an outage), overload check, "switch off X" suggestion, save as backup loads |
| 14 | Energy & bill | Monthly units and cost per appliance, share of bill, what-if hours slider, savings tips, solar offset |
| 15 | Essentials (bottom tab) | Setup checklist (auto-detect, alerts, battery optimisation, widget, Quick Settings tile, schedule), fridge & freezer food-safety timer, "before a cut" checklist, map of every feature |
| 16 | Generator & power station | Generator size from running + starting watts, fuel use, runtime per tank, running cost; power-station runtime by capacity, output check, per-appliance runtime |

Bottom tabs: Home · Calculate · Outages · Essentials · More (Solar moved under Calculate).

## Essentials

- **Automatic power-cut detection** (opt-in): a small foreground service (`specialUse`) listens for the
  charger being unplugged / plugged in. It either asks with a notification or starts/stops the outage
  timer by itself. Works when the phone charges from a socket that is not on the inverter.
- **Home-screen widget** (`PowerWidgetProvider`): grid status, live outage chronometer, backup left,
  next cut, and a one-tap Power went out / Power is back button.
- **Quick Settings tile** (`OutageTileService`): start or stop the outage timer from the shade.
- **Food-safety alert**: 4 hours into an outage (fridge limit, USDA guidance).

**Play Console:** the `specialUse` foreground service needs a short declaration in App content →
Foreground service permissions (text is in the manifest `PROPERTY_SPECIAL_USE_FGS_SUBTYPE`).

## Outage companion

Starting an outage posts an ongoing notification with a live timer and a **Power is back** button,
and schedules a high-priority alert shortly before the estimated backup runs out (default 15 min,
configurable). Both are cleared when the outage ends and re-armed after reboot, app update or a clock change.

## Backup & restore

More → Data → *Back up all data* saves appliances, outage log, schedule and settings as one JSON file
(via the system file picker, so it can go to Google Drive). *Restore from backup* replaces everything
in one transaction; a bad file changes nothing.

## Ads (AdMob)

| Format | Where |
|--------|-------|
| Adaptive banner | Bottom of every screen, above the navigation bar |
| Interstitial | Opening a tool or feature from a tile or link (60 s cooldown). Never on bottom-nav or calculator tab switches, or the outage start/stop buttons |
| Native | Free space on every screen and in the exit popup (restyled to match light/dark theme) |
| Rewarded | Outage report PDF, outage CSV export (Insights and Settings), inverter & battery plan PDF |
| Consent | Google UMP consent form (GDPR / US states) before any ad request |

All ad code is in `app/src/main/java/com/powerbackup/app/ads/`.

### Before publishing

1. `app/src/main/res/values/ads.xml` holds your **live** AdMob IDs. Register your phone as a test device in AdMob
   before running debug builds, and never click your own ads.
2. **Interstitial frequency:** `AdManager.INTERSTITIAL_COOLDOWN_SECONDS` is `60`.
3. `PRIVACY_POLICY_URL` in `ui/screens/SettingsScreen.kt` points at your hosted privacy policy.
4. In Play Console, complete the Data safety form (AdMob collects device identifiers).
5. Create a signing key and build: **Build → Generate Signed App Bundle**.

## Build

Open the folder in Android Studio (Quail 2026.1 or newer), let Gradle sync, then Run.
Requirements: JDK 17+ (21 recommended), Android SDK Platform 37 installed. Uses AGP 9.4.0 (built-in Kotlin),
Kotlin 2.3.20, KSP 2.3.6, Gradle 9.6.0. compileSdk and targetSdk are 37.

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
  service/    Boot receiver, schedule reminders, notifications
  ui/         Navigation shell, splash, exit dialog, theme, components, screens/
```
