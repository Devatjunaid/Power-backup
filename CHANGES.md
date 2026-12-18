# PowerBackup 1.3.0 — changes since 1.2.0

- **New Essentials tab** (replaces the Solar tab; Solar is now under Calculate): one place that shows
  what to set up, what to do during a cut, and every feature in the app grouped with one-line descriptions.
  Home shows a "Finish setup (x of 6)" banner until setup is complete.
- **Automatic power-cut detection** (opt-in): notices when the phone stops charging from the wall and
  asks to start the outage timer, or starts and stops it on its own.
- **Home-screen widget**: grid status, live outage timer, backup left, next cut and a one-tap button.
- **Quick Settings tile**: start or stop the outage timer from the notification shade.
- **Reliable alerts step**: opens the app's battery settings so alerts are not delayed (Xiaomi, Oppo, Vivo, Infinix).
- **Fridge & freezer food-safety timer** during outages, with an alert after 4 hours; also shown on the live outage screen.
- **"Before a cut" checklist**: phones, water, torch, ice, surge, generator.
- **Generator & power station calculator**: generator size from running + starting watts, fuel use,
  hours per tank, cost per hour and for the last 30 days of outages; power-station runtime, output check
  and per-appliance runtime; carbon-monoxide safety warning.
- Lint fixes: locale-aware day names on the Schedule screen; ad unit IDs read in a configuration-aware way.

# PowerBackup 1.2.0 — changes since 1.1.0

- **Bolder redesign**: every screen opens with a deep gradient header section that runs under the status bar
  (no blank top area), glowing indigo→violet hero cards, gradient pill buttons with press animation,
  tonal secondary buttons, a floating pill bottom bar where the selected tab expands with its label,
  big gradient "Plan smarter" feature cards on Home, and a one-piece stats strip.
- **Banner ad**: fixed standard 320 × 50 size (smallest AdMob banner), centred above the bottom bar.
  It takes no space until an ad has loaded.
- **AdMob native ad validator fix**: the compact native ad now shows the main image/video in a
  120 × 120 dp `MediaView` instead of leaving it out ("MediaView not used for main image or video asset").
- Setup screen intro moved into a card.

# PowerBackup 1.1.0 — changes

## Bug fixes
- **Number fields could not be typed into** (Backup time → usable depth / inverter efficiency): typing "85" became "99".
  `NumberField` no longer overwrites the text while it has focus; the clamped value shows when you leave the field.
- **Reminders stopped after an app update or clock change.** Alarms are now re-armed on boot, app update,
  time / time-zone change and every app start.
- **Notification permission was never asked for** on Android 13+, so reminders were silently dropped.
  It's now requested at the end of onboarding and when you turn on any notification option.
- **Native ads leaked** when you left a screen before the ad loaded. Late ads are now destroyed.
- **PDF report**: long notes now wrap instead of running off the page; the period end uses the latest outage end.
- **Sizing**: warns when the load needs more than the largest listed inverter (10 kVA) instead of silently undersizing.
- **Ad policy**: interstitials removed from the outage start/stop buttons and from bottom-nav and calculator tab switches.
  They still show when opening tools from tiles/links (60 s cooldown).
- Outdated comments fixed (ads.xml said "test IDs", cooldown said 0, targetSdk said 36).

## Redesign
- New design system: deep-blue gradient hero cards, amber energy accent, softer elevated cards, rounded 22 dp shapes,
  tabular figures for numbers, ring gauges, animated meters, restyled segmented controls, pills, fields, banners, dialogs.
- **Dark mode** (System / Light / Dark in More → Appearance). Status bar icons follow the theme.
- New Home: greeting + grid status, backup ring gauge, big outage button, 8-tool grid.
- New live outage card with a "backup left" ring and elapsed timer.
- Bottom bar with filled icons for the selected tab; native ads restyled to match the theme.

## New features
1. **Outage companion** — ongoing notification with a live timer and a *Power is back* button, plus a
   high-priority alert before the estimated backup runs out (timing configurable).
2. **What can I run?** — pick appliances and target hours, see runtime live (uses the energy left during an outage),
   inverter overload / surge check, one-tap "switch off X" suggestion, save as your backup loads.
3. **Energy & bill** — monthly units and cost per appliance, share of bill, what-if hours slider, savings tips, solar offset.
4. **Backup & restore** — save all data (appliances, outage log, schedule, settings) to a JSON file / Google Drive and restore it.

Version bumped to 1.1.0 (versionCode 4). No database schema change, so existing users keep their data.
