# FastSpark — Android Intermittent Fasting Tracker

A bright, playful **Material You** Android intermittent fasting tracker built with Kotlin, Jetpack Compose, and Material 3.

## Features

- **Live Circular Fasting Timer**: Animated stage-tinted progress ring with milestone markers; tap the timer to toggle between **Elapsed** and **Remaining** time (with overtime celebration once you pass your goal).
- **Flexible Fasting Schedules**: Quick presets (**14:10**, **16:8**, **18:6**, **20:4**, **24h**) plus a **Custom Duration** picker (1h–72h in 15-minute steps).
- **Retroactive Start Time & Mid-Fast Goal Editing**: Forgot to tap Start after dinner? Use **Start Earlier** (quick jumps like `30m ago`, `1h ago`, `Last night 8 PM`, or exact Date & Time pickers) and adjust your start time or goal even while a fast is running.
- **Live Fasting Stages**: Tracks your progress through **Digesting (0h)** → **Blood Sugar Drop (4h)** → **Fat Burning (12h)** → **Ketosis (16h)** → **Autophagy (24h)** with stage countdowns and encouraging messages.
- **Evolving Companion Mascot**: A custom-drawn animated companion that reacts to your fasting state and evolves as your streak grows:
  - **Tiny Spark** (Start) → **Cozy Flame** (3d) → **Sunbeam Buddy** (7d) → **Starlight Guardian** (14d) → **Cosmic Phoenix** (30d).
- **Streaks, Grace Days, XP, Badges & Confetti**:
  - **Streak Freezes / Grace Days**: Start with 1 free shield, earn +1 every 7-day streak (up to 3 stored), auto-protect a single missed day, or manually activate a Grace Day shield for rest days.
  - **XP & Levels**: Earn XP for fasting hours, goal completion, and active streaks.
  - **10 Milestone Badges** + a full-screen **confetti celebration** whenever you complete a fast.
- **History Log & Monthly Streak Calendar**: Color-coded monthly calendar (Goal Met, Grace Day, Partial Fast) with date filtering, summary stats, and chronological fast logs.
- **Local Milestone & Completion Notifications**: Reliable `WorkManager`-scheduled alerts for upcoming stage transitions and goal completion, automatically rescheduled whenever you edit your start time or goal.
- **Material You Home Screen Widget**: Live-ticking countdown widget showing time left, current fasting stage, progress bar, streak badge, and a one-tap **Start Fast / Stop Fast / Finish** button right from your home screen.
- **Bright Material You Theme**: Dynamic wallpaper colors on Android 12+ (with a toggleable sunny Coral/Mint/Lavender Material 3 palette).

## Project Structure

```text
app/src/main/kotlin/com/apdurden/fastspark/
├── MainActivity.kt
├── domain/          # FastingStage, FastingPlan, MascotEvolution, Models, GamificationEngine
├── data/            # Atomic JSON persistence & FastingRepository
├── notifications/   # WorkManager milestone planner & notification worker
└── ui/
    ├── FastSparkApp.kt
    ├── FastingViewModel.kt
    ├── components/  # MascotCompanion, FastingRingTimer, ConfettiOverlay, Modal Sheets
    ├── screens/     # TimerScreen, HistoryScreen, BadgesScreen
    ├── theme/       # Material You dynamic & Coral fallback Color/Theme/Type
    └── util/        # Time & date formatters
```

## Build & Test

```bash
# Run unit tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```

The built debug APK is output to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

To install on a connected Android device or running emulator:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
