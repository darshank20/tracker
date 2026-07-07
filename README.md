# Tracker 📋🔥

A gamified Android checklist app for managing **health** and **work** tasks — keep streaks
alive, earn badges and levels, get reminded before a streak breaks, and share checklists
with friends.

## Features

### ✅ Daily checklist
- Tasks are organised into two categories: **💪 Health** and **💼 Work**, with filter chips.
- Tasks can **repeat daily** (they reset every midnight) or be **one-time**.
- Add notes to any task; edit or delete tasks at any time.

### 🔥 Gamification
- **Streaks** — complete at least one task per day to keep your streak going. The streak
  isn't broken until midnight, and the app tracks your best-ever streak too.
- **XP & levels** — every completed task earns 10 XP; every 100 XP is a new level, shown
  with a progress bar on the checklist.
- **16 badges/medals** — from 🌱 *First Step* to 👑 *Centurion* (100-day streak), including
  🥉🥈🥇 task-count medals, ✅ *Perfect Day* (finish everything in one day), 💪 *Health
  Hero*, 💼 *Work Wizard* and 🤝 *Team Player* (share a checklist). See them all on the
  Achievements screen.

### ⏰ Streak-risk reminders
- A daily background check (WorkManager) at a **customisable time** (default 20:00)
  notifies you when your streak is at risk — i.e. you haven't completed anything today.
- Toggle it on/off and change the time in Settings.

### 🤝 Sharing
- Share any checklist (all tasks, or just Health / just Work) through the Android share
  sheet as a readable message ending with an embedded `TRACKERv1:` import code.
- Friends with the app can import it either by **sharing the message to Tracker** from any
  app, or by pasting it into the **Import** dialog.

## Tech stack

| Layer | Choice |
|---|---|
| Language / UI | Kotlin + Jetpack Compose (Material 3, dynamic color) |
| Persistence | Room (tasks, daily completions, badge awards) |
| Preferences | DataStore |
| Reminders | WorkManager daily periodic worker + notifications |
| Min / target SDK | 26 / 35 |

## Project structure

```
app/src/main/java/com/darshan/tracker/
├── MainActivity.kt          # Bottom navigation, share-intent import, permission request
├── TrackerApp.kt            # Application: DB, settings, notification channel, scheduling
├── data/                    # Room entities, DAO, database, DataStore settings
├── gamification/            # Pure-Kotlin streak/XP math + badge definitions (unit tested)
├── reminder/                # WorkManager worker, scheduler, notification helper
├── share/                   # Checklist text export / import codec
└── ui/                      # ViewModel, theme, Checklist / Achievements / Settings screens
```

## Building

Open in Android Studio (Ladybug or newer) and run, or from the command line:

```bash
./gradlew assembleDebug        # APK at app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # unit tests for streak/XP/badge logic
```

CI builds the debug APK on every push (see the **Actions** tab → *tracker-debug-apk*
artifact) so you can download and install it without a local setup.
