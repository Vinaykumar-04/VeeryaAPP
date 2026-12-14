# Veerya Charya

**Offline-first 3-in-1 Android Discipline, Fitness & Nutrition System — Train · Fuel · Charya**

`applicationId`: `com.aistudio.veeryacharya.kvnrqt` · `versionName`: `1.0.0` (`versionCode = 1`) · `minSdk = 24` · `targetSdk = 36`

Veerya Charya unifies resistance training, nutrition & macro intelligence, daily habit discipline, wellness biometrics, and customizable sharing into one high-craft native Android application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, and **Firebase**.

---

## Core Modules & Capabilities

### 1. Home Command Deck
- **1:1 Square Profile Cropper & 16:9 Scroll-Expandable Header:** Zero-permission Android Photo Picker (`PickVisualMedia`) with pinch/pan square cropper and smooth scroll-driven header transition.
- **Pro Pass Gold Ring & Crest:** Verified Pro/Trial accounts display a metallic gold ring and crest around the profile avatar across Home, Profile Hub, and Settings.
- **4-Pillar Daily Rings:** Live circular rings tracking **Charya**, **Train**, **Fuel**, and **Steps**.
- **3-in-1 Unified Discipline Heatmap:** 4-month unified contribution grid aggregating daily Train, Fuel, and Charya execution plus active discipline streak calculation.
- **Daily Priorities & Warrior Rank XP:** Task checklist with XP progression (`Seeker → Sadhaka → Yoddha → Maharathi → Arjuna → Veera`).

### 2. Charya (Strict Habit & Blueprint Discipline)
- **Strict 1-Day-Per-Calendar-Day Timeline:** Completing Day `N` today locks Day `N+1` for execution until local midnight passes (`Habit.effectiveUnlockedDay`, `canCompleteDay`, `isDayLockedUntilTomorrow`), preventing accidental multi-day completion bursts while letting users preview and plan tomorrow's checklist tasks.
- **Per-Habit Contribution Heatmaps:** Configurable 1-, 2-, or 4-month habit grids, custom daily/weekly schedules, and optional scheduled reminders.

### 3. Train (Strength, Hypertrophy, Calisthenics & HIIT)
- **11-Question Session Builder Wizard:** Generates personalized training splits based on goal, split preference, weekly frequency, equipment, duration, experience, priority muscles, joint guardrails, warm-up/rest style, and activity profile.
- **36-Movement Curated Exercise Atlas (`TrainCatalog36`):** Full library with variation-matched motion animations (`ExerciseAnimationPlayer`) and 1-tap quick-start sessions.
- **Minimal Dead-Center Active Session Runner:**
  - Enforces **3–6 working sets** per exercise with Set 1 **`W` warm-up** toggle (excluded from 1RM Personal Records).
  - Isolated in-session variation swaps without mutating the saved program blueprint.
  - **Lively 3D Card-Deck Swipe Physics:** Horizontal swipe-to-advance with perspective `rotationY`, depth scaling, and spring transitions, plus floating live rest timer and HIIT interval timer.
  - Crash-safe Room persistence (`TrainDatabase` `version = 1`) allowing instant **Resume / Discard** across app restarts or process death.
- **Red-to-Green 3D Muscle Readiness Heatmap:**
  - Interactive Front & Back 3D anatomy canvas (`AnatomyFigureCanvas`) with 3D horizontal flip animation.
  - Trained muscles glow **Red**, recovered/available muscles for tomorrow glow **Green**, and secondary/recovering muscles interpolate smoothly across a **Red → Amber → Green** physiological gradient based on involvement and 72-hour recovery.
  - Tap any muscle to inspect freshness and launch a targeted session.
- **AI-First Workout Calorie Burn Estimation:**
  - Automatically estimates realistic active calories burned on workout completion via **Firebase AI Logic (Gemini)** (`VeeryaAiService.estimateWorkoutCalories`), with instant MET baseline responsiveness, transparent offline fallback, **Retry AI**, and **Manual Override** editing.
  - Refined calories automatically update Room (`train_sessions`), `WorkoutLog`, today's **Fuel** burn ledger, and the **Share to Story** card.
- **Customizable 9:16 Share to Story Studio (`TrainShareCardOverlay`):**
  - Accessible from the small **Share** icon in the Train top header, directly below the **"Done for today"** card, on `SessionCompleteScreen`, and from `WorkoutHistoryScreen`.
  - Dynamic active theme accent atmospheric spotlight backdrop or custom gallery photo via zero-permission `PickVisualMedia`.
  - **Selective Inputs:** Toggle `Calories Burnt`, `Workout Time`, `Steps`, `Fuel / Protein`, and `Streak` badges, plus inline `AI Kcal` / `Edit Kcal` controls.
  - **Switchable Visual Imagery:** Choose between the 2-row glowing **Heatmap** strip (default), 4-pillar **Daily Rings**, **3D Muscle Map**, or **Minimal** mode.
  - Pure `GraphicsLayer` bitmap export (zero UI chrome in saved image) to **Instagram Stories**, **Android System Share Sheet**, or **Gallery PNG** (`Pictures/VeeryaCharya`, zero storage permissions).

### 4. Fuel (Nutrition & Macro Intelligence)
- **Katch-McArdle & Activity-Calibrated Targets:** Automatic TDEE and macro goals synced with global body metrics (`KG` or `LBS`, stored normalized in `kg`).
- **Gemini AI Meal & Macro Estimator:** Live natural-language meal calorie and protein/carb/fat calculation (`VeeryaAiService.estimateFoodNutrition`) via Firebase AI Logic with structured JSON output.
- **Supplement Stack & Train Burn Sync:** Daily supplement checklist and automatic ingestion of Train active calories burned.

### 5. Wellness, Steps & Biometrics
- **Health Connect & Hardware Step Counter:** Live daily step tracking, sleep duration, resting heart rate, HRV, hydration quick-pours, and daily readiness scoring.

### 6. Quotes & Persona Studio (`Settings → Workspace & Layout`)
- Time-of-day and schedule-aware witty commentary across Home, Train, Fuel, Charya, Wellness, and Profile.
- **7 Voice Personas:** `Guru Wisdom` (ancient wisdom & orders), `Professional`, `Polite`, `Friendly`, `Witty`, `Personal`, and `Roast Mode`.
- **3 Humor / Intensity Levels:** `Basic`, `Balanced`, and `Advanced`, plus an **Occasional Roasts** toggle and interactive live preview.

### 7. Liquid-Glass Visual Engine, Widgets & Support
- **LumaBentoCard Glass System:** High-gloss translucent cards, OLED Dark & Light themes, custom HSV accent studio, adaptive app icon selector, and high-gloss 5-tab bottom navigation bar (`Home · Charya · Train · Fuel · Wellness`) hardened against accidental long-press exits.
- **Home Screen Widgets & Smart Rhythm Notifications:** Hydration, Steps, Fuel, Priority, and Checklist widgets plus quiet-hours-aware 3h/4h rhythm check-ins.
- **Legal, Support & Feedback (`Settings → Health & Data → Legal & Support` & `Profile`):**
  - **Feedback & Improvements:** `https://forms.gle/eA3EPi9m7nYz1gbm8`
  - **Privacy Policy:** `https://vinaykumar-04.github.io/VeeryaAPP/privacy`
  - **Terms of Service:** `https://vinaykumar-04.github.io/VeeryaAPP/terms`
  - **Contact Support:** `mailto:vinayvadla2580@gmail.com`

---

## Architecture & Tech Stack

| Layer | Technology |
|---|---|
| UI & Navigation | Jetpack Compose, Material 3, Adaptive Window Size Classes, HorizontalPager + type-safe state routing |
| State Management | `ViewModel` (`VeeryaViewModel`, `TrainViewModel`), `StateFlow`, `collectAsStateWithLifecycle` |
| Local Persistence | **Room** (`TrainDatabase` `version = 1` — `train_programs`, `train_sessions`, `train_sets`) + offline-first local JSON backup/export |
| Cloud Auth & Sync | **Firebase Auth** (Google Sign-In via Jetpack `CredentialManager` + offline guest fallback) & **Cloud Firestore** |
| Cloud AI | **Firebase AI Logic** (`Firebase.ai`) with `gemini-4-hydrogen` (`ThinkingLevel.LOW`) primary + `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`) transient failover, structured `Schema.obj(...)` JSON streaming, and **Firebase App Check** |
| Health & Background | Android Health Connect, Hardware Step Sensor, WorkManager (`SmartRhythmWorker`) |

---

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # Edge-to-edge host, App Check init, deep links
├── ai/
│   ├── AppCheckHelper.kt            # Firebase App Check (Debug / reCAPTCHA Enterprise)
│   └── VeeryaAiService.kt           # Gemini AI: workout plans, weekly splits, meal & workout calorie estimation
├── data/
│   ├── Models.kt                    # Core models, strict Charya timeline, AppCustomization
│   ├── ScheduleWittyQuotes.kt       # 7-persona × 3-tier schedule-aware quote engine
│   ├── TrainCatalog36.kt            # 36 curated exercises & anatomical muscle mappings
│   └── train/TrainRoomDatabase.kt   # Room v1 database, DAO & repository
├── domain/
│   ├── ProgressionEngine.kt         # 1RM, PRs, 72h fatigue & red-to-green muscle readiness
│   ├── SessionProgramBuilder.kt     # 11-question wizard split generator
│   └── UnifiedHeatmapAggregator.kt  # 3-in-1 Discipline Heatmap & streak calculator
├── ui/
│   ├── VeeryaApp.kt                 # Root 5-tab pager, overlays & navigation guard
│   ├── components/                  # LumaBentoCard, Daily Rings, Heatmap, Profile Cropper, Nav Bar
│   ├── screens/                     # Home, Charya, Fuel, Wellness, ProfileHub, Settings & Submenus
│   ├── share/                       # SocialStorySharer (Instagram Stories, Gallery, System Share)
│   └── train/                       # TrainHome, ActiveSession, SessionBuilder, AnatomyHeatmap, SessionComplete, TrainShareCardOverlay
└── viewmodel/
    ├── VeeryaViewModel.kt           # App-wide state, Firestore/local sync, Fuel AI, Wellness
    └── TrainViewModel.kt            # Room-backed Train session runner & AI calorie refinement
```

---

## Build, Distribution & Testing

### Universal APK & Distribution Channels
`app/build.gradle.kts` disables ABI, density, and language splits (`enableSplit = false`) so a single **Universal APK** installs cleanly across all Android devices, with R8 minification and resource shrinking enabled on release builds (`isMinifyEnabled = true`, `isShrinkResources = true`).

- **Direct / Indus Appstore / GitHub Releases (default):**
  ```bash
  ./gradlew :app:assembleRelease
  ```
- **Google Play Store channel:**
  ```bash
  ./gradlew :app:assembleRelease -Pdistribution=playStore
  ```
- **Debug APK:**
  ```bash
  ./gradlew :app:assembleDebug
  ```

### Running Tests & Lint
```bash
./gradlew :app:testDebugUnitTest --max-workers=2
./gradlew :app:lintDebug --max-workers=2
```

### Release Signing Checklist
Before uploading `app/build/outputs/apk/release/app-release.apk` to Indus Appstore or GitHub Releases:
1. Sign locally with your production upload keystore (`apksigner` or Android Studio Generate Signed Bundle/APK).
2. Ensure your production keystore's **SHA-1** and **SHA-256** fingerprints are registered in Firebase Console for Google Sign-In (`CredentialManager`) and App Check.
